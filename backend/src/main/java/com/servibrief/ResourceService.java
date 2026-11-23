package com.servibrief;

import com.fasterxml.jackson.databind.ObjectMapper;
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
    private final BusinessSettingsRepository settings;
    private final ActivityEventRepository activity;
    private final Entitlements entitlements;

    public ResourceService(CustomerRepository customers, ServiceTemplateRepository templates,
                           QuotationRepository quotations, JobRepository jobs, ServiceReportRepository reports,
                           InvoiceRepository invoices, PaymentRepository payments, EquipmentRepository equipment,
                           ReminderRepository reminders, RecurringPlanRepository recurringPlans,
                           TeamMemberRepository teamMembers, SubscriptionPlanRepository plans,
                           SubscriptionRepository subscriptions, BusinessSettingsRepository settings,
                           BrandingTemplateRepository branding, ActivityEventRepository activity,
                           Entitlements entitlements,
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
        this.settings = settings;
        this.activity = activity;
        this.entitlements = entitlements;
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
        repositories.put(BrandingTemplate.class, branding);
        repositories.put(ActivityEvent.class, activity);
    }

    public List<?> list(Class<? extends BaseEntity> type) {
        entitlements.requireResource(type);
        return repo(type).findAllByBusinessIdOrderByIdDesc(tenant.business().getId());
    }

    @Transactional
    public List<Invoice> listInvoices() {
        List<Invoice> values = invoices.findAllByBusinessIdOrderByIdDesc(tenant.business().getId());
        List<Payment> paymentRows = payments.findAllByBusinessIdOrderByIdDesc(tenant.business().getId());
        values.forEach(invoice -> {
            BigDecimal paid = paymentRows.stream()
                    .filter(payment -> Objects.equals(payment.getInvoiceId(), invoice.getId()))
                    .map(Payment::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal expectedBalance = invoice.getTotal().subtract(paid);
            if (invoice.getBalance() == null || invoice.getBalance().compareTo(expectedBalance) != 0) {
                invoice.setBalance(expectedBalance.max(BigDecimal.ZERO));
                invoice.setStatus(expectedBalance.signum() == 0 ? "PAID"
                        : paid.signum() > 0 ? "PARTIALLY_PAID" : "DUE");
                invoice.setUpdatedBy(tenant.email());
                invoices.save(invoice);
            }
        });
        return values;
    }

    @SuppressWarnings("unchecked")
    public <T extends BaseEntity> T get(Class<T> type, Long id) {
        entitlements.requireResource(type);
        return (T) repo(type).findByIdAndBusinessId(id, tenant.business().getId())
                .orElseThrow(() -> notFound(type.getSimpleName(), id));
    }

    @Transactional
    public Object create(Class<? extends BaseEntity> type, Map<String, Object> body) {
        entitlements.requireResource(type);
        if (type == Invoice.class) normalizeInvoiceAliases(body);
        BaseEntity entity = mapper.convertValue(body, type);
        if (entity instanceof Invoice invoice) invoice.setCurrency(currentSettings().getCurrency());
        prepareAndValidate(type, entity, true);
        Object saved = save(type, entity);
        if (type != ActivityEvent.class) audit("Created", entity);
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
        return saved;
    }

    @Transactional
    public Quotation updateQuotation(Long id, Map<String, Object> body) {
        normalizeQuotationAliases(body);
        Quotation quotation = get(Quotation.class, id);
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
        }
        body.remove("customerDetails");
        body.remove("customerName");
        body.remove("customerId");
        body.remove("id");
        body.remove("business");
        body.remove("number");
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
        return saved;
    }

    public List<Quotation> listQuotations() {
        List<Quotation> values = quotations.findAllByBusinessIdOrderByIdDesc(tenant.business().getId());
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
        if (body.containsKey("dueDate") && !body.containsKey("validUntil")) body.put("validUntil", body.get("dueDate"));
        if (body.containsKey("notes")) body.put("description", body.get("notes"));
        body.remove("date");
        body.remove("dueDate");
        body.remove("notes");
    }

    private static void normalizeInvoiceAliases(Map<String, Object> body) {
        if (body.containsKey("date") && !body.containsKey("issueDate")) body.put("issueDate", body.get("date"));
        if (body.containsKey("notes")) body.put("description", body.get("notes"));
        body.remove("date");
        body.remove("notes");
        body.remove("number");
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

        List<Customer> existing = customers.findAllByBusinessIdOrderByIdDesc(tenant.business().getId());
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
        return customers.save(customer).getId();
    }

    private static String text(Object value) { return value == null ? "" : value.toString().trim(); }
    private static String normalizePhone(String value) {
        return value == null ? "" : value.replaceAll("[^0-9+]", "");
    }

    @Transactional
    public Object update(Class<? extends BaseEntity> type, Long id, Map<String, Object> body) {
        entitlements.requireResource(type);
        if (type == Invoice.class) return updateInvoice(id, body);
        BaseEntity current = get(type, id);
        body.remove("id"); body.remove("business"); body.remove("createdAt"); body.remove("createdBy");
        BeanWrapperImpl wrapper = new BeanWrapperImpl(current);
        body.forEach((key, value) -> {
            if (wrapper.isWritableProperty(key)) wrapper.setPropertyValue(key, value);
        });
        prepareAndValidate(type, current, false);
        Object saved = save(type, current);
        if (type != ActivityEvent.class) audit("Updated", current);
        return saved;
    }

    @Transactional
    public void delete(Class<? extends BaseEntity> type, Long id) {
        entitlements.requireResource(type);
        if (type == Payment.class) {
            deletePayment(id);
            return;
        }
        if (type == Invoice.class && payments.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                .anyMatch(payment -> Objects.equals(payment.getInvoiceId(), id))) {
            throw bad("INVOICE_HAS_PAYMENTS", "An invoice with recorded payments cannot be deleted");
        }
        BaseEntity entity = get(type, id);
        if (type != ActivityEvent.class) audit("Deleted", entity);
        repo(type).delete(entity);
    }

    @Transactional
    public Invoice updateInvoice(Long id, Map<String, Object> body) {
        Invoice invoice = get(Invoice.class, id);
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
        return invoices.save(invoice);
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
        Invoice invoice = get(Invoice.class, payment.getInvoiceId());
        repairInvoiceBalance(invoice);
        prepareAndValidate(Payment.class, payment, true);
        BigDecimal amount = payment.getAmount();
        if (amount.compareTo(invoice.getBalance()) > 0)
            throw bad("PAYMENT_EXCEEDS_BALANCE", "Payment cannot exceed the invoice balance");
        payment.setBusiness(tenant.business());
        payment.setCreatedBy(tenant.email());
        payments.save(payment);
        invoice.setBalance(invoice.getBalance().subtract(amount));
        invoice.setStatus(invoice.getBalance().compareTo(BigDecimal.ZERO) == 0
                ? "PAID" : "PARTIALLY_PAID");
        invoice.setUpdatedBy(tenant.email());
        invoices.save(invoice);
        return payment;
    }

    private void repairInvoiceBalance(Invoice invoice) {
        BigDecimal paid = payments.findAllByBusinessIdOrderByIdDesc(tenant.business().getId()).stream()
                .filter(payment -> Objects.equals(payment.getInvoiceId(), invoice.getId()))
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        invoice.setBalance(invoice.getTotal().subtract(paid).max(BigDecimal.ZERO));
    }

    @Transactional
    public Payment updatePayment(Long id, Map<String, Object> body) {
        Payment existing = get(Payment.class, id);
        Invoice invoice = get(Invoice.class, existing.getInvoiceId());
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
        BeanWrapperImpl wrapper = new BeanWrapperImpl(existing);
        body.forEach((key, value) -> {
            if (wrapper.isWritableProperty(key)) wrapper.setPropertyValue(key, value);
        });
        existing.setAmount(requestedAmount);
        existing.setUpdatedBy(tenant.email());
        var violations = validator.validate(existing);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
        payments.save(existing);
        updateInvoiceFromPayment(invoice, available.subtract(requestedAmount));
        return existing;
    }

    @Transactional
    public void deletePayment(Long id) {
        Payment payment = get(Payment.class, id);
        Invoice invoice = get(Invoice.class, payment.getInvoiceId());
        payments.delete(payment);
        updateInvoiceFromPayment(invoice, invoice.getBalance().add(payment.getAmount()));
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
        invoice.setDueDate(LocalDate.now().plusDays(30));
        invoice.setLineItems(copyLineItems(quote.getLineItems()));
        invoice.setCreatedBy(tenant.email());
        invoice.setUpdatedBy(tenant.email());
        invoices.save(invoice);
        quote.setStatus("CONVERTED");
        quote.setConvertedInvoiceNumber(invoice.getNumber());
        quote.setConvertedInvoiceId(invoice.getId());
        quote.setUpdatedBy(tenant.email());
        quotations.save(quote);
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

    public Map<String, Object> customerDetail(Long id) {
        Customer customer = get(Customer.class, id);
        Long bid = tenant.business().getId();
        List<Map<String, Object>> timeline = new ArrayList<>();
        quotations.findAllByBusinessIdOrderByIdDesc(bid).stream()
                .filter(x -> Objects.equals(x.getCustomerId(), id))
                .forEach(x -> timeline.add(activity("quotation", x.getId(), x.getNumber(), x.getStatus(), x.getCreatedAt())));
        invoices.findAllByBusinessIdOrderByIdDesc(bid).stream()
                .filter(x -> Objects.equals(x.getCustomerId(), id))
                .forEach(x -> timeline.add(activity("invoice", x.getId(), x.getNumber(), x.getStatus(), x.getCreatedAt())));
        return Map.of("customer", customer, "timeline", timeline);
    }

    public Map<String, Object> dashboard() {
        Long bid = tenant.business().getId();
        var invoiceRows = invoices.findAllByBusinessIdOrderByIdDesc(bid);
        long overdue = invoiceRows.stream()
                .filter(i -> !"PAID".equals(i.getStatus()) && i.getDueDate() != null && i.getDueDate().isBefore(LocalDate.now())).count();
        return Map.ofEntries(
                Map.entry("customerCount", customers.findAllByBusinessIdOrderByIdDesc(bid).size()),
                Map.entry("quotationCount", quotations.findAllByBusinessIdOrderByIdDesc(bid).size()),
                Map.entry("invoiceCount", invoiceRows.size()),
                Map.entry("overdueInvoiceCount", overdue),
                Map.entry("totalInvoiced", invoiceRows.stream().map(Invoice::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add)),
                Map.entry("outstandingBalance", invoiceRows.stream().map(Invoice::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add)),
                Map.entry("totalPayments", payments.findAllByBusinessIdOrderByIdDesc(bid).stream()
                        .map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add)),
                Map.entry("recentInvoices", invoiceRows.stream().limit(5).toList())
        );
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

    private void updateInvoiceFromPayment(Invoice invoice, BigDecimal balance) {
        invoice.setBalance(balance);
        invoice.setStatus(balance.signum() == 0 ? "PAID"
                : balance.compareTo(invoice.getTotal()) < 0 ? "PARTIALLY_PAID" : "DUE");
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
        if (entity instanceof Invoice invoice && (creating || invoice.getBalance() == null)) invoice.setBalance(invoice.getTotal());
        var violations = validator.validate(entity);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
    }

    private void recalculateDocumentTotals(BaseEntity entity) {
        List<QuotationLineItem> items = entity instanceof Quotation quotation
                ? quotation.getLineItems()
                : entity instanceof Invoice invoice ? invoice.getLineItems() : List.of();
        if (items.isEmpty()) return;
        BigDecimal subtotal = items.stream()
                .map(item -> item.getQuantity().multiply(item.getUnitPrice()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (entity instanceof Quotation quotation) {
            quotation.setSubtotal(subtotal);
            quotation.setTotal(subtotal.add(Optional.ofNullable(quotation.getTax()).orElse(BigDecimal.ZERO)));
        } else if (entity instanceof Invoice invoice) {
            invoice.setSubtotal(subtotal);
            invoice.setTotal(subtotal.add(Optional.ofNullable(invoice.getTax()).orElse(BigDecimal.ZERO)));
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
