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

    public ResourceService(CustomerRepository customers, ServiceTemplateRepository templates,
                           QuotationRepository quotations, JobRepository jobs, ServiceReportRepository reports,
                           InvoiceRepository invoices, PaymentRepository payments, EquipmentRepository equipment,
                           ReminderRepository reminders, RecurringPlanRepository recurringPlans,
                           TeamMemberRepository teamMembers, SubscriptionPlanRepository plans,
                           SubscriptionRepository subscriptions, BusinessSettingsRepository settings,
                           BrandingTemplateRepository branding, ActivityEventRepository activity,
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
        return repo(type).findAllByBusinessIdOrderByIdDesc(tenant.business().getId());
    }

    @SuppressWarnings("unchecked")
    public <T extends BaseEntity> T get(Class<T> type, Long id) {
        return (T) repo(type).findByIdAndBusinessId(id, tenant.business().getId())
                .orElseThrow(() -> notFound(type.getSimpleName(), id));
    }

    @Transactional
    public Object create(Class<? extends BaseEntity> type, Map<String, Object> body) {
        BaseEntity entity = mapper.convertValue(body, type);
        prepareAndValidate(type, entity, true);
        Object saved = save(type, entity);
        if (type != ActivityEvent.class) audit("Created", entity);
        return saved;
    }

    @Transactional
    public Object update(Class<? extends BaseEntity> type, Long id, Map<String, Object> body) {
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
        if (body.containsKey("customerId") || body.containsKey("quotationId") || body.containsKey("jobId"))
            throw bad("IMMUTABLE_INVOICE_RELATION", "Invoice customer and source references cannot be changed");
        body.remove("id"); body.remove("balance"); body.remove("business");
        BeanWrapperImpl wrapper = new BeanWrapperImpl(invoice);
        body.forEach((key, value) -> {
            if (wrapper.isWritableProperty(key)) wrapper.setPropertyValue(key, value);
        });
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

    @Transactional
    public Payment recordPayment(Map<String, Object> body) {
        Payment payment = mapper.convertValue(body, Payment.class);
        if (payment.getInvoiceId() == null) throw bad("VALIDATION_ERROR", "invoiceId is required");
        Invoice invoice = get(Invoice.class, payment.getInvoiceId());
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
        if (quote.getConvertedInvoiceNumber() != null)
            throw bad("ALREADY_CONVERTED", "Quotation has already been converted");
        ensureCustomer(quote.getCustomerId());
        Invoice invoice = new Invoice();
        invoice.setBusiness(tenant.business());
        invoice.setNumber("INV-" + System.currentTimeMillis());
        invoice.setCustomerId(quote.getCustomerId());
        invoice.setQuotationId(quote.getId());
        invoice.setDescription(quote.getTitle() + " — " + Optional.ofNullable(quote.getDescription()).orElse(""));
        invoice.setSubtotal(quote.getSubtotal());
        invoice.setTax(quote.getTax());
        invoice.setTotal(quote.getTotal());
        invoice.setBalance(quote.getTotal());
        invoice.setCurrency(quote.getCurrency());
        invoice.setDueDate(LocalDate.now().plusDays(30));
        invoice.setCreatedBy(tenant.email());
        invoices.save(invoice);
        quote.setStatus("CONVERTED");
        quote.setConvertedInvoiceNumber(invoice.getNumber());
        quote.setUpdatedBy(tenant.email());
        quotations.save(quote);
        return invoice;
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
        assignDocumentNumbers(type, entity);
        if (entity instanceof Invoice invoice && invoice.getBalance() == null) invoice.setBalance(invoice.getTotal());
        var violations = validator.validate(entity);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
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

    private void assignDocumentNumbers(Class<? extends BaseEntity> type, BaseEntity entity) {
        long sequence = System.currentTimeMillis();
        if (entity instanceof Quotation e && e.getNumber() == null) e.setNumber("QT-" + sequence);
        if (entity instanceof Job e && e.getNumber() == null) e.setNumber("JOB-" + sequence);
        if (entity instanceof ServiceReport e && e.getNumber() == null) e.setNumber("SR-" + sequence);
        if (entity instanceof Invoice e && e.getNumber() == null) e.setNumber("INV-" + sequence);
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
