package com.servibrief;

import tools.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

import static com.servibrief.TenantEntities.*;

@Service
public class ResourceService {
    private final Map<Class<?>, TenantRepository<?>> repositories = new HashMap<>();
    private final CustomerRepository customers;
    private final CurrentTenant tenant;
    private final ObjectMapper mapper;
    private final Validator validator;
    private final QuotationRepository quotations;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final JobRepository jobs;
    private final SubscriptionRepository subscriptions;
    private final ReminderRepository reminders;
    private final BusinessSettingsRepository settings;
    private final ActivityEventRepository activity;
    private final Entitlements entitlements;
    private final UserRepository users;

    public ResourceService(CustomerRepository customers, ServiceTemplateRepository templates,
                           QuotationRepository quotations, JobRepository jobs, ServiceReportRepository reports,
                           InvoiceRepository invoices, PaymentRepository payments, EquipmentRepository equipment,
                           ReminderRepository reminders, RecurringPlanRepository recurringPlans,
                           TeamMemberRepository teamMembers, SubscriptionPlanRepository plans,
                           SubscriptionRepository subscriptions, BusinessSettingsRepository settings,
                           ActivityEventRepository activity,
                           Entitlements entitlements,
                           UserRepository users,
                           CurrentTenant tenant,
                           ObjectMapper mapper, Validator validator) {
        this.customers = customers;
        this.tenant = tenant;
        this.mapper = mapper;
        this.validator = validator;
        this.quotations = quotations;
        this.invoices = invoices;
        this.payments = payments;
        this.jobs = jobs;
        this.subscriptions = subscriptions;
        this.reminders = reminders;
        this.settings = settings;
        this.activity = activity;
        this.entitlements = entitlements;
        this.users = users;
        repositories.put(Customer.class, customers);
        repositories.put(ServiceTemplate.class, templates);
        repositories.put(Quotation.class, quotations);
        repositories.put(Job.class, jobs);
        repositories.put(ServiceReport.class, reports);
        repositories.put(Invoice.class, invoices);
        repositories.put(Payment.class, payments);
        repositories.put(Equipment.class, equipment);
        repositories.put(Reminder.class, reminders);
        repositories.put(RecurringPlan.class, recurringPlans);
        repositories.put(TeamMember.class, teamMembers);
        repositories.put(SubscriptionPlan.class, plans);
        repositories.put(Subscription.class, subscriptions);
        repositories.put(BusinessSettings.class, settings);
        repositories.put(ActivityEvent.class, activity);
    }

    public List<?> list(Class<? extends BaseEntity> type) {
        entitlements.requireResource(type);
        List<? extends BaseEntity> values = repo(type).findAllByBusinessIdOrderByIdDesc(tenant.business().getId())
                .stream().filter(value -> canRead(type, value)).toList();
        enrichCreators(values);
        if (type == Reminder.class) values.forEach(value -> enrichReminder((Reminder) value));
        return values;
    }

    @Transactional
    public List<Invoice> listInvoices() {
        List<Invoice> values = invoices.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                .filter(value -> canRead(Invoice.class, value)).toList();
        enrichCreators(values);
        return normalizedInvoices(values);
    }

    @SuppressWarnings("unchecked")
    public <T extends BaseEntity> T get(Class<T> type, Long id) {
        entitlements.requireResource(type);
        T value = (T) repo(type).findByIdAndBusinessId(id, tenant.business().getId())
                .orElseThrow(() -> notFound(type.getSimpleName(), id));
        requireReadable(type, value);
        enrichCreator(value);
        if (value instanceof Reminder reminder) enrichReminder(reminder);
        return value;
    }

    @Transactional
    public Invoice getInvoice(Long id) {
        Invoice invoice = lockedInvoice(id);
        BigDecimal paid = paidForInvoice(id);
        updateInvoiceFromPayment(invoice, invoice.getTotal().subtract(paid).max(BigDecimal.ZERO), paid);
        if (invoice.getReServiceDate() == null) {
            invoice.setReServiceDate(get(Customer.class, invoice.getCustomerId()).getReServiceDate());
        }
        enrichCreator(invoice);
        return invoice;
    }

    @Transactional
    public Object create(Class<? extends BaseEntity> type, Map<String, Object> body) {
        entitlements.requireResource(type);
        if (type == Invoice.class) {
            Long customerId = customerIdFromInvoiceBody(body);
            normalizeInvoiceAliases(body);
            if (customerId != null) body.put("customerId", customerId);
        }
        if (type == Reminder.class) {
            body.remove("autoGenerated");
            body.remove("sourceCustomerId");
        }
        BaseEntity entity = mapper.convertValue(body, type);
        if (entity instanceof Invoice invoice) invoice.setCurrency(currentSettings().getCurrency());
        prepareAndValidate(type, entity, true);
        Object saved = save(type, entity);
        if (entity instanceof Invoice invoice && invoice.getReServiceDate() != null) {
            syncCustomerReServiceDate(invoice.getCustomerId(), invoice.getReServiceDate());
        }
        if (entity instanceof Customer customer) syncCustomerReminder(customer);
        if (type != ActivityEvent.class) audit("Created", entity);
        enrichCreator(entity);
        return saved;
    }

    @Transactional
    public Quotation createQuotation(Map<String, Object> body) {
        normalizeQuotationAliases(body);
        Quotation quotation = mapper.convertValue(body, Quotation.class);
        quotation.setCurrency(currentSettings().getCurrency());
        Long customerId = quotation.getCustomerId();
        if (customerId == null) {
            customerId = createOrFindCustomerFromQuotation(body);
            quotation.setCustomerId(customerId);
        } else {
            ensureCustomer(customerId);
        }
        if (!org.springframework.util.StringUtils.hasText(quotation.getTitle())) {
            Customer customer = get(Customer.class, customerId);
            quotation.setTitle("Quotation for " + customer.getName());
        }
        prepareAndValidate(Quotation.class, quotation, true);
        Quotation saved = quotations.save(quotation);
        enrichQuotation(saved);
        audit("Created", saved);
        enrichCreator(saved);
        return saved;
    }

    @Transactional
    public Quotation updateQuotation(Long id, Map<String, Object> body) {
        normalizeQuotationAliases(body);
        Quotation quotation = get(Quotation.class, id);
        rejectEmployeeReferenceChange(body, "customerId", quotation.getCustomerId());
        if (body.get("customerDetails") instanceof Map<?, ?> details) {
            Customer customer = get(Customer.class, quotation.getCustomerId());
            String name = text(details.get("customerName"));
            if (name.isBlank()) name = text(details.get("name"));
            if (!name.isBlank()) customer.setName(name);
            if (details.containsKey("companyName")) customer.setCompanyName(text(details.get("companyName")));
            if (details.containsKey("email")) customer.setEmail(text(details.get("email")));
            if (details.containsKey("mobile")) customer.setPhone(text(details.get("mobile")));
            String address = text(details.get("serviceAddress"));
            if (address.isBlank()) address = text(details.get("billingAddress"));
            if (details.containsKey("serviceAddress")) customer.setServiceAddress(text(details.get("serviceAddress")));
            if (details.containsKey("billingAddress")) customer.setBillingAddress(text(details.get("billingAddress")));
            if (details.containsKey("serviceAddress") || details.containsKey("billingAddress"))
                customer.setAddress(address);
            if (details.containsKey("notes")) customer.setNotes(text(details.get("notes")));
            customer.setUpdatedBy(tenant.email());
            customers.save(customer);
            audit("Updated", customer);
        }
        body.remove("customerDetails");
        body.remove("customerName");
        body.remove("customerId");
        body.remove("id");
        body.remove("business");
        body.remove("number");
        stripServerFields(body);
        applyLineItems(body, quotation::setLineItems);
        applyDocumentDates(body, quotation::setIssueDate, quotation::setValidUntil);
        BeanWrapperImpl wrapper = new BeanWrapperImpl(quotation);
        body.forEach((key, value) -> {
            if (wrapper.isWritableProperty(key)) wrapper.setPropertyValue(key, value);
        });
        prepareAndValidate(Quotation.class, quotation, false);
        audit("Updated", quotation);
        Quotation saved = quotations.save(quotation);
        enrichQuotation(saved);
        enrichCreator(saved);
        return saved;
    }

    public List<Quotation> listQuotations() {
        List<Quotation> values = quotations.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                .filter(value -> canRead(Quotation.class, value)).toList();
        enrichCreators(values);
        values.forEach(this::enrichQuotation);
        return values;
    }

    public Quotation getQuotation(Long id) {
        Quotation quotation = get(Quotation.class, id);
        enrichQuotation(quotation);
        return quotation;
    }

    private void enrichQuotation(Quotation quotation) {
        customers.findByIdAndBusinessId(quotation.getCustomerId(), tenant.business().getId())
                .ifPresent(customer -> quotation.setCustomerName(customer.getName()));
    }

    private static void normalizeQuotationAliases(Map<String, Object> body) {
        if (body.containsKey("date") && !body.containsKey("issueDate")) body.put("issueDate", body.get("date"));
        if (body.containsKey("notes")) body.put("description", body.get("notes"));
        body.remove("date");
        body.remove("dueDate");
        body.remove("validUntil");
        body.remove("reServiceDate");
        body.remove("notes");
    }

    private static void normalizeInvoiceAliases(Map<String, Object> body) {
        if (body.containsKey("date") && !body.containsKey("issueDate")) body.put("issueDate", body.get("date"));
        if (body.containsKey("notes")) body.put("description", body.get("notes"));
        body.remove("customerDetails");
        body.remove("date");
        body.remove("dueDate");
        body.remove("notes");
        body.remove("number");
        body.remove("status");
        body.remove("balance");
    }

    private Long createOrFindCustomerFromQuotation(Map<String, Object> body) {
        Map<?, ?> details = body.get("customerDetails") instanceof Map<?, ?> value
                ? value : body;
        String name = text(details.get("customerName"));
        if (name.isBlank()) name = text(details.get("name"));
        if (name.isBlank()) throw bad("VALIDATION_ERROR", "Customer name is required");
        String email = text(details.get("email"));
        String mobile = text(details.get("mobile"));
        final String phone = mobile.isBlank() ? text(details.get("phone")) : mobile;
        final String normalizedPhone = normalizePhone(phone);

        List<Customer> existing = customers.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                .filter(customer -> canRead(Customer.class, customer)).toList();
        Optional<Customer> match = existing.stream().filter(customer ->
                (!email.isBlank() && email.equalsIgnoreCase(Optional.ofNullable(customer.getEmail()).orElse(""))) ||
                (!normalizedPhone.isBlank() && normalizedPhone.equals(normalizePhone(Optional.ofNullable(customer.getPhone()).orElse(""))))
        ).findFirst();
        if (match.isPresent()) return match.get().getId();

        Customer customer = new Customer();
        customer.setName(name);
        customer.setCompanyName(text(details.get("companyName")));
        customer.setBusiness(tenant.business());
        customer.setEmail(email.isBlank() ? null : email);
        customer.setPhone(phone.isBlank() ? null : phone);
        customer.setBillingAddress(text(details.get("billingAddress")));
        customer.setServiceAddress(text(details.get("serviceAddress")));
        customer.setAddress(customer.getServiceAddress().isBlank() ? customer.getBillingAddress() : customer.getServiceAddress());
        customer.setNotes(text(details.get("notes")));
        customer.setCreatedBy(tenant.email());
        customer.setUpdatedBy(tenant.email());
        var violations = validator.validate(customer);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
        Customer saved = customers.save(customer);
        audit("Created", saved);
        return saved.getId();
    }

    private Long customerIdFromInvoiceBody(Map<String, Object> body) {
        Object rawCustomerId = body.get("customerId");
        if (rawCustomerId != null && !rawCustomerId.toString().isBlank()
                && !"other".equalsIgnoreCase(rawCustomerId.toString())) {
            return mapper.convertValue(rawCustomerId, Long.class);
        }
        return createOrFindCustomerFromQuotation(body);
    }

    private static String text(Object value) { return value == null ? "" : value.toString().trim(); }
    private static String normalizePhone(String value) {
        return value == null ? "" : value.replaceAll("[^0-9+]", "");
    }

    @Transactional
    public Object update(Class<? extends BaseEntity> type, Long id, Map<String, Object> body) {
        entitlements.requireResource(type);
        if (type == Invoice.class) return updateInvoice(id, body);
        if (type == Reminder.class) {
            body.remove("autoGenerated");
            body.remove("sourceCustomerId");
        }
        BaseEntity current = get(type, id);
        requireMutable(type, current);
        if (entitlements.isEmployee()) rejectEmployeeReferenceChanges(current, body);
        applyNullableDate(body, "reServiceDate", value -> {
            if (current instanceof Customer customer) customer.setReServiceDate(value);
        });
        applyNullableDate(body, "dueDate", value -> {
            if (current instanceof Reminder reminder) reminder.setDueDate(value);
        });
        stripServerFields(body);
        BeanWrapperImpl wrapper = new BeanWrapperImpl(current);
        body.forEach((key, value) -> {
            if (wrapper.isWritableProperty(key)) wrapper.setPropertyValue(key, value);
        });
        prepareAndValidate(type, current, false);
        Object saved = save(type, current);
        if (current instanceof Customer customer) syncCustomerReminder(customer);
        if (type != ActivityEvent.class) audit("Updated", current);
        enrichCreator(current);
        return saved;
    }

    @Transactional
    public void delete(Class<? extends BaseEntity> type, Long id) {
        entitlements.requireResource(type);
        if (type == Payment.class) {
            deletePayment(id);
            return;
        }
        if (type == Invoice.class) {
            Invoice invoice = lockedInvoice(id);
            if (payments.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                    .anyMatch(payment -> Objects.equals(payment.getInvoiceId(), id))) {
                throw bad("INVOICE_HAS_PAYMENTS", "An invoice with recorded payments cannot be deleted");
            }
            audit("Deleted", invoice);
            invoices.delete(invoice);
            return;
        }
        BaseEntity entity = get(type, id);
        requireMutable(type, entity);
        if (type != ActivityEvent.class) audit("Deleted", entity);
        repo(type).delete(entity);
    }

    @Transactional
    public Invoice updateInvoice(Long id, Map<String, Object> body) {
        Invoice invoice = lockedInvoice(id);
        boolean hasReServiceDate = body.containsKey("reServiceDate");
        LocalDate reServiceDate = hasReServiceDate && body.get("reServiceDate") != null
                && !body.get("reServiceDate").toString().isBlank()
                ? LocalDate.parse(body.get("reServiceDate").toString().substring(0, 10)) : null;
        rejectChangedReference(body, "customerId", invoice.getCustomerId());
        rejectChangedReference(body, "quotationId", invoice.getQuotationId());
        rejectChangedReference(body, "jobId", invoice.getJobId());
        body.remove("id"); body.remove("balance"); body.remove("business");
        body.remove("customerId"); body.remove("quotationId"); body.remove("jobId");
        body.remove("createdAt"); body.remove("createdBy"); body.remove("updatedAt"); body.remove("updatedBy");
        body.remove("number");
        normalizeInvoiceAliases(body);
        applyLineItems(body, invoice::setLineItems);
        applyDocumentDates(body, invoice::setIssueDate, invoice::setDueDate);
        applyNullableDate(body, "reServiceDate", invoice::setReServiceDate);
        BeanWrapperImpl wrapper = new BeanWrapperImpl(invoice);
        body.forEach((key, value) -> {
            if (wrapper.isWritableProperty(key)) wrapper.setPropertyValue(key, value);
        });
        recalculateDocumentTotals(invoice);
        BigDecimal paid = payments.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                .filter(payment -> Objects.equals(payment.getInvoiceId(), id))
                .map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (invoice.getTotal().compareTo(paid) < 0)
            throw bad("INVOICE_BELOW_PAYMENTS", "Invoice total cannot be less than recorded payments");
        invoice.setBalance(invoice.getTotal().subtract(paid));
        invoice.setStatus(invoice.getBalance().signum() == 0 ? "PAID"
                : paid.signum() > 0 ? "PARTIALLY_PAID" : "DUE");
        invoice.setUpdatedBy(tenant.email());
        var violations = validator.validate(invoice);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
        Invoice saved = invoices.save(invoice);
        audit("Updated", saved);
        enrichCreator(saved);
        if (hasReServiceDate) {
            syncCustomerReServiceDate(saved.getCustomerId(), reServiceDate);
            saved.setReServiceDate(reServiceDate);
        }
        return saved;
    }

    private void rejectChangedReference(Map<String, Object> body, String key, Long existing) {
        if (!body.containsKey(key)) return;
        Object supplied = body.get(key);
        Long requested = supplied == null || supplied.toString().isBlank()
                ? null : mapper.convertValue(supplied, Long.class);
        if (!Objects.equals(requested, existing))
            throw bad("IMMUTABLE_INVOICE_RELATION", "Invoice customer and source references cannot be changed");
    }

    private void applyLineItems(Map<String, Object> body, java.util.function.Consumer<List<QuotationLineItem>> setter) {
        Object raw = body.remove("lineItems");
        if (raw == null) return;
        if (!(raw instanceof List<?> values))
            throw bad("VALIDATION_ERROR", "lineItems must be an array");
        List<QuotationLineItem> items = values.stream()
                .map(value -> mapper.convertValue(value, QuotationLineItem.class))
                .toList();
        setter.accept(new ArrayList<>(items));
    }

    private void applyDocumentDates(Map<String, Object> body,
                                    java.util.function.Consumer<LocalDate> issueDate,
                                    java.util.function.Consumer<LocalDate> dueDate) {
        Object rawIssueDate = body.remove("issueDate");
        Object rawDueDate = body.remove("dueDate");
        Object rawValidUntil = body.remove("validUntil");
        if (rawIssueDate != null && !rawIssueDate.toString().isBlank())
            issueDate.accept(LocalDate.parse(rawIssueDate.toString().substring(0, 10)));
        Object effectiveDueDate = rawDueDate != null ? rawDueDate : rawValidUntil;
        if (effectiveDueDate != null && !effectiveDueDate.toString().isBlank())
            dueDate.accept(LocalDate.parse(effectiveDueDate.toString().substring(0, 10)));
    }

    @Transactional
    public Payment recordPayment(Map<String, Object> body) {
        Payment payment = mapper.convertValue(body, Payment.class);
        if (payment.getInvoiceId() == null) throw bad("VALIDATION_ERROR", "invoiceId is required");
        Invoice invoice = lockedInvoice(payment.getInvoiceId());
        repairInvoiceBalance(invoice);
        prepareAndValidate(Payment.class, payment, true);
        BigDecimal amount = payment.getAmount();
        if (amount.compareTo(invoice.getBalance()) > 0)
            throw bad("PAYMENT_EXCEEDS_BALANCE", "Payment cannot exceed the invoice balance");
        payment.setBusiness(tenant.business());
        payment.setCreatedBy(tenant.email());
        payments.saveAndFlush(payment);
        reconcileInvoice(invoice);
        audit("Created", payment);
        enrichCreator(payment);
        return payment;
    }

    private void repairInvoiceBalance(Invoice invoice) {
        BigDecimal paid = paidForInvoice(invoice.getId());
        updateInvoiceFromPayment(invoice, invoice.getTotal().subtract(paid).max(BigDecimal.ZERO), paid);
    }

    @Transactional
    public Payment updatePayment(Long id, Map<String, Object> body) {
        Payment existing = get(Payment.class, id);
        Invoice invoice = lockedInvoice(existing.getInvoiceId());
        existing = lockedPayment(id);
        repairInvoiceBalance(invoice);
        BigDecimal available = invoice.getBalance().add(existing.getAmount());
        BigDecimal requestedAmount = body.containsKey("amount")
                ? mapper.convertValue(body.get("amount"), BigDecimal.class) : existing.getAmount();
        if (requestedAmount == null || requestedAmount.signum() <= 0)
            throw bad("VALIDATION_ERROR", "Payment amount must be greater than zero");
        if (body.containsKey("invoiceId") && !Objects.equals(
                mapper.convertValue(body.get("invoiceId"), Long.class), existing.getInvoiceId()))
            throw bad("PAYMENT_REALLOCATION_UNSUPPORTED", "Create a new payment to allocate funds to another invoice");
        if (requestedAmount.compareTo(available) > 0)
            throw bad("PAYMENT_EXCEEDS_BALANCE", "Payment cannot exceed the invoice balance");
        body.remove("id"); body.remove("invoiceId"); body.remove("business");
        stripServerFields(body);
        BeanWrapperImpl wrapper = new BeanWrapperImpl(existing);
        body.forEach((key, value) -> {
            if (wrapper.isWritableProperty(key)) wrapper.setPropertyValue(key, value);
        });
        existing.setAmount(requestedAmount);
        existing.setUpdatedBy(tenant.email());
        var violations = validator.validate(existing);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
        payments.saveAndFlush(existing);
        reconcileInvoice(invoice);
        audit("Updated", existing);
        enrichCreator(existing);
        return existing;
    }

    @Transactional
    public void deletePayment(Long id) {
        Payment payment = get(Payment.class, id);
        Invoice invoice = lockedInvoice(payment.getInvoiceId());
        payment = lockedPayment(id);
        payments.delete(payment);
        payments.flush();
        reconcileInvoice(invoice);
        audit("Deleted", payment);
    }

    @Transactional
    public Invoice convertQuotation(Long id) {
        Quotation quote = get(Quotation.class, id);
        if (quote.getTotal() == null || quote.getTotal().signum() <= 0)
            throw bad("INVALID_DOCUMENT_AMOUNT", "Quotation total must be greater than zero before invoicing");
        if (quote.getConvertedInvoiceNumber() != null)
            throw bad("ALREADY_CONVERTED", "Quotation has already been converted");
        ensureCustomer(quote.getCustomerId());
        Invoice invoice = new Invoice();
        invoice.setBusiness(tenant.business());
        invoice.setNumber(allocateDocumentNumber(Invoice.class));
        invoice.setCustomerId(quote.getCustomerId());
        invoice.setQuotationId(quote.getId());
        invoice.setDescription(quote.getTitle() + " — " + Optional.ofNullable(quote.getDescription()).orElse(""));
        invoice.setIssueDate(LocalDate.now());
        invoice.setSubtotal(quote.getSubtotal());
        invoice.setTax(quote.getTax());
        invoice.setTotal(quote.getTotal());
        invoice.setBalance(quote.getTotal());
        invoice.setCurrency(quote.getCurrency());
        invoice.setLineItems(copyLineItems(quote.getLineItems()));
        invoice.setCreatedBy(tenant.email());
        invoice.setUpdatedBy(tenant.email());
        invoices.save(invoice);
        quote.setStatus("CONVERTED");
        quote.setConvertedInvoiceNumber(invoice.getNumber());
        quote.setConvertedInvoiceId(invoice.getId());
        quote.setUpdatedBy(tenant.email());
        quotations.save(quote);
        audit("Created", invoice);
        audit("Updated", quote);
        enrichCreator(invoice);
        return invoice;
    }

    private static List<QuotationLineItem> copyLineItems(List<QuotationLineItem> source) {
        if (source == null || source.isEmpty()) return new ArrayList<>();
        return source.stream().map(item -> {
            QuotationLineItem copy = new QuotationLineItem();
            copy.setName(item.getName());
            copy.setDescription(item.getDescription());
            copy.setQuantity(item.getQuantity());
            copy.setUnitPrice(item.getUnitPrice());
            return copy;
        }).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    @Transactional
    public Map<String, Object> customerDetail(Long id) {
        Customer customer = get(Customer.class, id);
        Long bid = tenant.business().getId();
        List<Map<String, Object>> timeline = new ArrayList<>();
        quotations.findAllByBusinessIdOrderByIdDesc(bid).stream()
                .filter(value -> canRead(Quotation.class, value))
                .filter(x -> Objects.equals(x.getCustomerId(), id))
                .forEach(x -> timeline.add(activity("quotation", x.getId(), x.getNumber(), x.getStatus(), x.getCreatedAt())));
        normalizedInvoices(invoices.findAllByBusinessIdOrderByIdDesc(bid).stream()
                .filter(value -> canRead(Invoice.class, value)).toList()).stream()
                .filter(x -> Objects.equals(x.getCustomerId(), id))
                .forEach(x -> timeline.add(activity("invoice", x.getId(), x.getNumber(), x.getStatus(), x.getCreatedAt())));
        return Map.of("customer", customer, "timeline", timeline);
    }

    @Transactional
    public Map<String, Object> dashboard() {
        Long bid = tenant.business().getId();
        var invoiceRows = normalizedInvoices(invoices.findAllByBusinessIdOrderByIdDesc(bid));
        long overdue = invoiceRows.stream()
                .filter(i -> !"PAID".equals(i.getStatus()) && i.getDueDate() != null && i.getDueDate().isBefore(LocalDate.now())).count();
        int customerCount = customers.findAllByBusinessIdOrderByIdDesc(bid).size();
        int quotationCount = quotations.findAllByBusinessIdOrderByIdDesc(bid).size();
        long activeJobs = jobs.findAllByBusinessIdOrderByIdDesc(bid).stream()
                .filter(job -> !"COMPLETED".equalsIgnoreCase(job.getStatus()) && !"CANCELLED".equalsIgnoreCase(job.getStatus()))
                .count();
        BigDecimal totalInvoiced = invoiceRows.stream().map(Invoice::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = invoiceRows.stream().map(Invoice::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
        var paymentRows = payments.findAllByBusinessIdOrderByIdDesc(bid);
        BigDecimal totalPayments = paymentRows.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Map<String, Object>> series = new ArrayList<>();
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = YearMonth.now().minusMonths(offset);
            BigDecimal value = paymentRows.stream()
                    .filter(payment -> payment.getPaidOn() != null && YearMonth.from(payment.getPaidOn()).equals(month))
                    .map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            series.add(Map.of("label", month.getMonth().toString().substring(0, 3) + " " + month.getYear(),
                    "revenue", value, "value", value));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("customerCount", customerCount);
        result.put("quotationCount", quotationCount);
        result.put("invoiceCount", invoiceRows.size());
        result.put("overdueInvoiceCount", overdue);
        result.put("totalInvoiced", totalInvoiced);
        result.put("outstandingBalance", outstanding);
        result.put("totalPayments", totalPayments);
        result.put("currency", currentSettings().getCurrency());
        result.put("metrics", Map.of(
                "revenue", totalPayments,
                "outstanding", outstanding,
                "activeJobs", activeJobs,
                "customers", customerCount));
        result.put("revenueSeries", series);
        result.put("recentInvoices", invoiceRows.stream().limit(5).toList());
        result.put("upcomingJobs", jobs.findAllByBusinessIdOrderByIdDesc(bid).stream().limit(5).toList());
        result.put("recentActivity", activity.findAllByBusinessIdOrderByIdDesc(bid).stream().limit(5).toList());
        return result;
    }

    public BusinessSettings currentSettings() {
        return settings.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream().findFirst()
                .orElseGet(() -> {
                    Business business = tenant.business();
                    BusinessSettings value = new BusinessSettings();
                    value.setBusiness(business);
                    value.setBusinessName(business.getName());
                    value.setOwnerName(tenant.user().getFullName());
                    value.setEmail(business.getEmail());
                    value.setMobile(business.getPhone());
                    value.setAddress(business.getAddress());
                    value.setCurrency(business.getCurrency());
                    value.setCreatedBy(tenant.email());
                    value.setUpdatedBy(tenant.email());
                    return settings.save(value);
                });
    }

    @Transactional
    public BusinessSettings updateSettings(Map<String, Object> body) {
        BusinessSettings value = currentSettings();
        body.remove("id"); body.remove("business"); body.remove("createdAt"); body.remove("updatedAt");
        body.remove("nextQuotationNumber"); body.remove("nextInvoiceNumber");
        body.remove("emailNotifications");
        BeanWrapperImpl wrapper = new BeanWrapperImpl(value);
        body.forEach((key, update) -> {
            if (wrapper.isWritableProperty(key)) wrapper.setPropertyValue(key, update);
        });
        value.setUpdatedBy(tenant.email());
        var violations = validator.validate(value);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
        return settings.save(value);
    }

    public Subscription currentSubscription() {
        return subscriptions.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream().findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SUBSCRIPTION_NOT_FOUND",
                        "No subscription is configured for this business"));
    }

    public Map<String, Object> reports() {
        Long bid = tenant.business().getId();
        var quoteRows = quotations.findAllByBusinessIdOrderByIdDesc(bid);
        var jobRows = jobs.findAllByBusinessIdOrderByIdDesc(bid);
        var paymentRows = payments.findAllByBusinessIdOrderByIdDesc(bid);
        var customerRows = customers.findAllByBusinessIdOrderByIdDesc(bid);
        BigDecimal revenue = paymentRows.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        long approved = quoteRows.stream().filter(q -> matches(q.getStatus(), "APPROVED", "CONVERTED")).count();
        long completed = jobRows.stream().filter(j -> matches(j.getStatus(), "COMPLETED")).count();
        long repeatCustomers = jobRows.stream().map(Job::getCustomerId).filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.groupingBy(id -> id, java.util.stream.Collectors.counting()))
                .values().stream().filter(count -> count > 1).count();
        BigDecimal retention = customerRows.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(repeatCustomers * 100.0 / customerRows.size()).setScale(1, RoundingMode.HALF_UP);
        List<Map<String, Object>> series = new ArrayList<>();
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = YearMonth.now().minusMonths(offset);
            BigDecimal value = paymentRows.stream()
                    .filter(p -> p.getPaidOn() != null && YearMonth.from(p.getPaidOn()).equals(month))
                    .map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            series.add(Map.of("label", month.getMonth().toString().substring(0, 3) + " " + month.getYear(),
                    "value", value, "revenue", value));
        }
        return Map.of("revenue", revenue, "approvedQuotations", approved, "completedJobs", completed,
                "retention", retention, "series", series);
    }

    private boolean matches(String value, String... allowed) {
        if (value == null) return false;
        return Arrays.stream(allowed).anyMatch(item -> item.equalsIgnoreCase(value.replace('_', ' ')));
    }

    private void audit(String action, BaseEntity entity) {
        ActivityEvent event = new ActivityEvent();
        event.setBusiness(tenant.business());
        event.setEmployeeName(tenant.user().getFullName());
        event.setAction(action);
        event.setEntityType(entity.getClass().getSimpleName());
        event.setEntityId(entity.getId());
        event.setDescription(action + " " + entity.getClass().getSimpleName() + " #" + entity.getId());
        event.setCreatedBy(tenant.email());
        event.setUpdatedBy(tenant.email());
        activity.save(event);
    }

    private Map<String, Object> activity(String type, Long id, String number, String status, java.time.Instant when) {
        Map<String, Object> map = new HashMap<>();
        map.put("type", type); map.put("id", id); map.put("reference", number);
        map.put("status", status); map.put("at", when);
        return map;
    }

    private Invoice lockedInvoice(Long id) {
        entitlements.requireResource(Invoice.class);
        Invoice invoice = invoices.findByIdAndBusinessIdForUpdate(id, tenant.business().getId())
                .orElseThrow(() -> notFound("Invoice", id));
        requireReadable(Invoice.class, invoice);
        return invoice;
    }

    private Payment lockedPayment(Long id) {
        entitlements.requireResource(Payment.class);
        Payment payment = payments.findOneByIdAndBusinessId(id, tenant.business().getId())
                .orElseThrow(() -> notFound("Payment", id));
        requireReadable(Payment.class, payment);
        return payment;
    }

    private BigDecimal paidForInvoice(Long invoiceId) {
        return payments.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                .filter(payment -> Objects.equals(payment.getInvoiceId(), invoiceId))
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<Invoice> normalizedInvoices(List<Invoice> candidates) {
        return candidates.stream().map(candidate -> {
            Invoice invoice = lockedInvoice(candidate.getId());
            BigDecimal paid = paidForInvoice(invoice.getId());
            BigDecimal expectedBalance = invoice.getTotal().subtract(paid).max(BigDecimal.ZERO)
                    .setScale(2, RoundingMode.HALF_UP);
            String expectedStatus = invoiceStatus(expectedBalance, paid);
            if (invoice.getBalance() == null
                    || invoice.getBalance().compareTo(expectedBalance) != 0
                    || !Objects.equals(invoice.getStatus(), expectedStatus)) {
                invoice.setBalance(expectedBalance);
                invoice.setStatus(expectedStatus);
                invoice.setUpdatedBy(tenant.email());
                invoices.save(invoice);
            }
            if (invoice.getReServiceDate() == null) {
                invoice.setReServiceDate(get(Customer.class, invoice.getCustomerId()).getReServiceDate());
            }
            return invoice;
        }).toList();
    }

    private void reconcileInvoice(Invoice invoice) {
        BigDecimal paid = paidForInvoice(invoice.getId());
        updateInvoiceFromPayment(invoice, invoice.getTotal().subtract(paid).max(BigDecimal.ZERO), paid);
    }

    private static String invoiceStatus(BigDecimal balance, BigDecimal paid) {
        if (balance.signum() <= 0) return "PAID";
        return paid.signum() > 0 ? "PARTIALLY_PAID" : "DUE";
    }

    private void updateInvoiceFromPayment(Invoice invoice, BigDecimal balance, BigDecimal paid) {
        invoice.setBalance(balance.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
        invoice.setStatus(invoiceStatus(invoice.getBalance(), paid));
        invoice.setUpdatedBy(tenant.email());
        invoices.save(invoice);
    }

    private void prepareAndValidate(Class<? extends BaseEntity> type, BaseEntity entity, boolean creating) {
        if (creating) {
            entity.setBusiness(tenant.business());
            entity.setCreatedBy(tenant.email());
        } else {
            entity.setBusiness(tenant.business());
        }
        entity.setUpdatedBy(tenant.email());
        ensureRelations(type, entity);
        recalculateDocumentTotals(entity);
        assignDocumentNumbers(type, entity, creating);
        if (entity instanceof Invoice invoice) {
            BigDecimal balance = creating ? invoice.getTotal() : paidSafeBalance(invoice);
            invoice.setBalance(balance.max(BigDecimal.ZERO));
            invoice.setStatus(invoiceStatus(invoice.getBalance(),
                    creating ? BigDecimal.ZERO : invoice.getTotal().subtract(balance)));
        }
        var violations = validator.validate(entity);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
    }

    private BigDecimal paidSafeBalance(Invoice invoice) {
        return invoice.getTotal().subtract(paidForInvoice(invoice.getId())).max(BigDecimal.ZERO);
    }

    private void recalculateDocumentTotals(BaseEntity entity) {
        List<QuotationLineItem> items = entity instanceof Quotation quotation
                ? quotation.getLineItems()
                : entity instanceof Invoice invoice ? invoice.getLineItems() : List.of();
        if (items.isEmpty()) return;
        BigDecimal subtotal = items.stream()
                .map(item -> item.getQuantity().multiply(item.getUnitPrice())
                        .setScale(2, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        if (entity instanceof Quotation quotation) {
            quotation.setSubtotal(subtotal);
            quotation.setTotal(subtotal.add(Optional.ofNullable(quotation.getTax()).orElse(BigDecimal.ZERO))
                    .setScale(2, RoundingMode.HALF_UP));
        } else if (entity instanceof Invoice invoice) {
            invoice.setSubtotal(subtotal);
            invoice.setTotal(subtotal.add(Optional.ofNullable(invoice.getTax()).orElse(BigDecimal.ZERO))
                    .setScale(2, RoundingMode.HALF_UP));
        }
    }

    private void ensureRelations(Class<? extends BaseEntity> type, BaseEntity entity) {
        if (entity instanceof Quotation e) ensureCustomer(e.getCustomerId());
        if (entity instanceof Job e) {
            ensureCustomer(e.getCustomerId());
            if (e.getQuotationId() != null) get(Quotation.class, e.getQuotationId());
        }
        if (entity instanceof ServiceReport e) {
            ensureCustomer(e.getCustomerId());
            if (e.getJobId() != null) get(Job.class, e.getJobId());
        }
        if (entity instanceof Invoice e) {
            ensureCustomer(e.getCustomerId());
            if (e.getQuotationId() != null) get(Quotation.class, e.getQuotationId());
            if (e.getJobId() != null) get(Job.class, e.getJobId());
            if (e.getTotal() == null) throw bad("VALIDATION_ERROR", "total is required");
        }
        if (entity instanceof Payment e && e.getInvoiceId() != null) get(Invoice.class, e.getInvoiceId());
        if (entity instanceof Equipment e) ensureCustomer(e.getCustomerId());
        if (entity instanceof Reminder e) {
            ensureCustomer(e.getCustomerId());
            if (e.getEquipmentId() != null) get(Equipment.class, e.getEquipmentId());
        }
        if (entity instanceof RecurringPlan e) ensureCustomer(e.getCustomerId());
    }

    private boolean canRead(Class<? extends BaseEntity> type, BaseEntity value) {
        if (!entitlements.isEmployee()) return true;
        if (type == ServiceTemplate.class) return true;
        if (type == Reminder.class && value instanceof Reminder reminder)
            return isCreatedByCurrentUser(reminder) || isOwnCustomer(reminder.getCustomerId());
        if (type == Payment.class && value instanceof Payment payment)
            return isCreatedByCurrentUser(payment) || isOwnInvoice(payment.getInvoiceId());
        if (type == ActivityEvent.class || type == TeamMember.class
                || type == SubscriptionPlan.class || type == Subscription.class
                || type == BusinessSettings.class) return false;
        return isCreatedByCurrentUser(value);
    }

    private void requireReadable(Class<? extends BaseEntity> type, BaseEntity value) {
        if (!canRead(type, value)) throw notFound(type.getSimpleName(), value.getId());
    }

    private void requireMutable(Class<? extends BaseEntity> type, BaseEntity value) {
        if (!entitlements.isEmployee()) return;
        boolean allowed = type == ServiceTemplate.class ? isCreatedByCurrentUser(value)
                : value instanceof Reminder reminder ? isCreatedByCurrentUser(reminder)
                        || isOwnCustomer(reminder.getCustomerId())
                : value instanceof Payment payment ? isCreatedByCurrentUser(payment)
                        || isOwnInvoice(payment.getInvoiceId())
                : isCreatedByCurrentUser(value);
        if (!allowed) throw notFound(type.getSimpleName(), value.getId());
    }

    private boolean isCreatedByCurrentUser(BaseEntity value) {
        return value.getCreatedBy() != null && value.getCreatedBy().equalsIgnoreCase(tenant.email());
    }

    private boolean isOwnCustomer(Long customerId) {
        if (customerId == null) return false;
        return customers.findByIdAndBusinessId(customerId, tenant.business().getId())
                .filter(this::isCreatedByCurrentUser).isPresent();
    }

    private boolean isOwnInvoice(Long invoiceId) {
        if (invoiceId == null) return false;
        return invoices.findByIdAndBusinessId(invoiceId, tenant.business().getId())
                .filter(this::isCreatedByCurrentUser).isPresent();
    }

    private void rejectEmployeeReferenceChanges(BaseEntity current, Map<String, Object> body) {
        BeanWrapperImpl wrapper = new BeanWrapperImpl(current);
        for (String key : List.of("customerId", "invoiceId", "quotationId", "jobId",
                "equipmentId", "sourceCustomerId")) {
            if (!body.containsKey(key) || !wrapper.isReadableProperty(key)) continue;
            Object supplied = body.get(key);
            Long requested = supplied == null || supplied.toString().isBlank()
                    ? null : mapper.convertValue(supplied, Long.class);
            Object existing = wrapper.getPropertyValue(key);
            if (!Objects.equals(requested, existing))
                throw bad("IMMUTABLE_RECORD_RELATION", "Record references cannot be changed");
        }
    }

    private void rejectEmployeeReferenceChange(Map<String, Object> body, String key, Long existing) {
        if (entitlements.isEmployee() && body.containsKey(key)) rejectChangedReference(body, key, existing);
    }

    private static void stripServerFields(Map<String, Object> body) {
        body.remove("id");
        body.remove("business");
        body.remove("createdAt");
        body.remove("createdBy");
        body.remove("updatedAt");
        body.remove("updatedBy");
        body.remove("employeeId");
        body.remove("employeeName");
        body.remove("employeeEmail");
        body.remove("creatorName");
    }

    private void enrichCreators(List<? extends BaseEntity> values) {
        Map<String, AppUser> names = users.findAllByBusinessId(tenant.business().getId()).stream()
                .collect(java.util.stream.Collectors.toMap(
                        user -> user.getEmail().toLowerCase(Locale.ROOT), user -> user, (left, right) -> left));
        values.forEach(value -> enrichCreator(value, names));
    }

    private void enrichCreator(BaseEntity value) {
        Map<String, AppUser> names = users.findAllByBusinessId(tenant.business().getId()).stream()
                .collect(java.util.stream.Collectors.toMap(
                        user -> user.getEmail().toLowerCase(Locale.ROOT), user -> user, (left, right) -> left));
        enrichCreator(value, names);
    }

    private static void enrichCreator(BaseEntity value, Map<String, AppUser> names) {
        if (value.getCreatedBy() == null) return;
        AppUser creator = names.get(value.getCreatedBy().toLowerCase(Locale.ROOT));
        if (creator != null) {
            value.setCreatorName(creator.getFullName());
            value.setEmployeeId(creator.getId());
        }
    }

    private void syncCustomerReminder(Customer customer) {
        Reminder existing = reminders.findOneForUpdateByBusinessIdAndSourceCustomerId(
                tenant.business().getId(), customer.getId()).orElse(null);
        if (customer.getReServiceDate() == null) {
            if (existing != null) reminders.delete(existing);
            return;
        }
        Reminder reminder = existing == null ? new Reminder() : existing;
        reminder.setBusiness(tenant.business());
        reminder.setCustomerId(customer.getId());
        reminder.setSourceCustomerId(customer.getId());
        reminder.setAutoGenerated(true);
        reminder.setTitle("Re-service " + customer.getName());
        reminder.setDueDate(customer.getReServiceDate());
        reminder.setStatus("PENDING");
        reminder.setChannel("IN_APP");
        reminder.setNotes(customerReminderNotes(customer));
        reminder.setCreatedBy(existing == null ? tenant.email() : reminder.getCreatedBy());
        reminder.setUpdatedBy(tenant.email());
        boolean created = existing == null;
        reminders.save(reminder);
        audit(created ? "Created" : "Updated", reminder);
    }

    private void syncCustomerReServiceDate(Long customerId, LocalDate reServiceDate) {
        Customer customer = get(Customer.class, customerId);
        customer.setReServiceDate(reServiceDate);
        customer.setUpdatedBy(tenant.email());
        customers.save(customer);
        syncCustomerReminder(customer);
    }

    private static String customerReminderNotes(Customer customer) {
        return "Customer: " + customer.getName()
                + " | Phone: " + (customer.getPhone() == null || customer.getPhone().isBlank() ? "not provided" : customer.getPhone())
                + " | Email: " + (customer.getEmail() == null || customer.getEmail().isBlank() ? "not provided" : customer.getEmail())
                + " | Re-service due: " + customer.getReServiceDate();
    }

    private void enrichReminder(Reminder reminder) {
        customers.findByIdAndBusinessId(reminder.getCustomerId(), tenant.business().getId())
                .ifPresent(customer -> {
                    reminder.setCustomerName(customer.getName());
                    reminder.setCustomerEmail(customer.getEmail());
                    reminder.setCustomerPhone(customer.getPhone());
                });
    }

    private void assignDocumentNumbers(Class<? extends BaseEntity> type, BaseEntity entity, boolean creating) {
        long sequence = System.currentTimeMillis();
        if (!creating) return;
        if (entity instanceof Quotation e) e.setNumber(allocateDocumentNumber(Quotation.class));
        if (entity instanceof Job e && e.getNumber() == null) e.setNumber("JOB-" + sequence);
        if (entity instanceof ServiceReport e && e.getNumber() == null) e.setNumber("SR-" + sequence);
        if (entity instanceof Invoice e) e.setNumber(allocateDocumentNumber(Invoice.class));
    }

    private String allocateDocumentNumber(Class<? extends BaseEntity> type) {
        BusinessSettings value = settings.findForNumberingUpdateByBusinessId(tenant.business().getId())
                .orElseGet(() -> {
                    BusinessSettings created = new BusinessSettings();
                    created.setBusiness(tenant.business());
                    created.setBusinessName(tenant.business().getName());
                    created.setEmail(tenant.business().getEmail());
                    created.setCreatedBy(tenant.email());
                    created.setUpdatedBy(tenant.email());
                    return settings.saveAndFlush(created);
                });
        if (type == Quotation.class) {
            long sequence = Math.max(1, value.getNextQuotationNumber());
            value.setNextQuotationNumber(sequence + 1);
            settings.save(value);
            return normalizePrefix(value.getQuotationPrefix(), "QT-") + String.format("%06d", sequence);
        }
        if (type == Invoice.class) {
            long sequence = Math.max(1, value.getNextInvoiceNumber());
            value.setNextInvoiceNumber(sequence + 1);
            settings.save(value);
            return normalizePrefix(value.getInvoicePrefix(), "INV-") + String.format("%06d", sequence);
        }
        throw bad("RESOURCE_UNSUPPORTED", "Unsupported document numbering type");
    }

    private static String normalizePrefix(String prefix, String fallback) {
        return prefix == null || prefix.isBlank() ? fallback : prefix.trim();
    }

    private static void applyNullableDate(Map<String, Object> body, String key,
                                          java.util.function.Consumer<LocalDate> setter) {
        if (!body.containsKey(key)) return;
        Object value = body.remove(key);
        setter.accept(value == null || value.toString().isBlank()
                ? null : LocalDate.parse(value.toString().substring(0, 10)));
    }

    private void ensureCustomer(Long id) { if (id == null) throw bad("VALIDATION_ERROR", "customerId is required"); get(Customer.class, id); }
    @SuppressWarnings("unchecked")
    private TenantRepository<BaseEntity> repo(Class<? extends BaseEntity> type) {
        var repository = (TenantRepository<BaseEntity>) repositories.get(type);
        if (repository == null) throw bad("RESOURCE_UNSUPPORTED", "Unsupported resource");
        return repository;
    }
    @SuppressWarnings("unchecked")
    private Object save(Class<? extends BaseEntity> type, BaseEntity entity) {
        return repo(type).save(entity);
    }
    private ApiException notFound(String resource, Long id) {
        return new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", resource + " " + id + " was not found");
    }
    private ApiException bad(String code, String message) {
        return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, code, message);
    }
}
