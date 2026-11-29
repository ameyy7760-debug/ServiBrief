package com.servibrief;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class TenantEntities {
    private TenantEntities() {}

    public interface TenantOwned { Long getId(); void setBusiness(Business b); Business getBusiness(); }

    @MappedSuperclass
    public abstract static class BaseEntity implements TenantOwned {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @JsonIgnore @ManyToOne(optional = false, fetch = FetchType.LAZY)
        @JoinColumn(name = "business_id")
        private Business business;
        @JsonProperty(access = JsonProperty.Access.READ_ONLY)
        @Column(updatable = false)
        private String createdBy;
        @JsonProperty(access = JsonProperty.Access.READ_ONLY)
        private String updatedBy;
        private Instant createdAt;
        private Instant updatedAt;
        @Transient private Long employeeId;
        @Transient private String creatorName;
        @PrePersist void created() { var now = Instant.now(); createdAt = now; updatedAt = now; }
        @PreUpdate void updated() { updatedAt = Instant.now(); }
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Business getBusiness() { return business; }
        public void setBusiness(Business business) { this.business = business; }
        public String getCreatedBy() { return createdBy; }
        public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
        public String getUpdatedBy() { return updatedBy; }
        public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
        public Instant getCreatedAt() { return createdAt; }
        public Instant getUpdatedAt() { return updatedAt; }
        public Long getEmployeeId() { return employeeId; }
        public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
        public String getEmployeeEmail() { return createdBy; }
        public String getCreatorName() { return creatorName; }
        public void setCreatorName(String creatorName) { this.creatorName = creatorName; }
    }

    @Entity @Table(name = "businesses")
    public static class Business {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        @NotBlank private String name;
        @Email @NotBlank private String email;
        private String phone;
        private String address;
        private String country = "IN";
        private String currency = "INR";
        private String timezone = "Asia/Kolkata";
        public Long getId() { return id; } public void setId(Long id) { this.id = id; }
        public String getName() { return name; } public void setName(String v) { name = v; }
        public String getEmail() { return email; } public void setEmail(String v) { email = v; }
        public String getPhone() { return phone; } public void setPhone(String v) { phone = v; }
        public String getMobile() { return phone; } public void setMobile(String v) { phone = v; }
        public String getAddress() { return address; } public void setAddress(String v) { address = v; }
        public String getCountry() { return country; } public void setCountry(String v) { country = v; }
        public String getCurrency() { return currency; } public void setCurrency(String v) { currency = v; }
        public String getTimezone() { return timezone; } public void setTimezone(String v) { timezone = v; }
    }

    @Entity @Table(name = "app_users")
    public static class AppUser {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
        @NotBlank private String fullName;
        @Email @NotBlank @Column(unique = true) private String email;
        @JsonIgnore @NotBlank private String passwordHash;
        private String role = "OWNER";
        private boolean active = true;
        @JsonIgnore @ManyToOne(optional = false, fetch = FetchType.LAZY)
        @JoinColumn(name = "business_id") private Business business;
        public Long getId() { return id; } public void setId(Long v) { id = v; }
        public String getFullName() { return fullName; } public void setFullName(String v) { fullName = v; }
        public String getEmail() { return email; } public void setEmail(String v) { email = v; }
        public String getPasswordHash() { return passwordHash; } public void setPasswordHash(String v) { passwordHash = v; }
        public String getRole() { return role; } public void setRole(String v) { role = v; }
        public boolean isActive() { return active; } public void setActive(boolean v) { active = v; }
        public Business getBusiness() { return business; } public void setBusiness(Business v) { business = v; }
    }

    @Entity @Table(name = "customers")
    public static class Customer extends BaseEntity {
        @NotBlank private String name;
        private String companyName;
        @Email private String email;
        private String phone;
        private String address;
        private String billingAddress;
        private String serviceAddress;
        private String status = "ACTIVE";
        private String notes;
        private String assignedTo;
        private LocalDate reServiceDate;
        public String getName() { return name; } public void setName(String v) { name = v; }
        public String getCompanyName() { return companyName; } public void setCompanyName(String v) { companyName = v; }
        public String getEmail() { return email; } public void setEmail(String v) { email = v; }
        public String getPhone() { return phone; } public void setPhone(String v) { phone = v; }
        public String getMobile() { return phone; } public void setMobile(String v) { phone = v; }
        public String getAddress() { return address; } public void setAddress(String v) { address = v; }
        public String getBillingAddress() { return billingAddress; } public void setBillingAddress(String v) { billingAddress = v; }
        public String getServiceAddress() { return serviceAddress; } public void setServiceAddress(String v) { serviceAddress = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; }
        public String getNotes() { return notes; } public void setNotes(String v) { notes = v; }
        public String getAssignedTo() { return assignedTo; } public void setAssignedTo(String v) { assignedTo = v; }
        public LocalDate getReServiceDate() { return reServiceDate; } public void setReServiceDate(LocalDate v) { reServiceDate = v; }
    }

    @Entity @Table(name = "service_templates")
    public static class ServiceTemplate extends BaseEntity {
        @NotBlank private String name;
        private String industry;
        private String category;
        @Column(length = 3000) private String description;
        @NotNull @DecimalMin("0") @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal unitPrice = BigDecimal.ZERO;
        private String unit = "service";
        private String estimatedDuration;
        private String nextServiceInterval;
        private boolean active = true;
        private String status = "ACTIVE";
        public String getName() { return name; } public void setName(String v) { name = v; }
        public String getIndustry() { return industry; } public void setIndustry(String v) { industry = v; }
        public String getCategory() { return category; } public void setCategory(String v) { category = v; }
        public String getDescription() { return description; } public void setDescription(String v) { description = v; }
        public BigDecimal getUnitPrice() { return unitPrice; } public void setUnitPrice(BigDecimal v) { unitPrice = v; }
        public BigDecimal getPrice() { return unitPrice; }
        public void setPrice(BigDecimal v) { unitPrice = v == null ? BigDecimal.ZERO : v; }
        public String getUnit() { return unit; } public void setUnit(String v) { unit = v; }
        public String getEstimatedDuration() { return estimatedDuration; } public void setEstimatedDuration(String v) { estimatedDuration = v; }
        public String getNextServiceInterval() { return nextServiceInterval; } public void setNextServiceInterval(String v) { nextServiceInterval = v; }
        public boolean isActive() { return active; } public void setActive(boolean v) { active = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; active = !"INACTIVE".equalsIgnoreCase(v); }
    }

    @Entity @Table(name = "quotations", uniqueConstraints = @UniqueConstraint(columnNames = {"business_id", "number"}))
    public static class Quotation extends BaseEntity {
        private String number;
        @NotNull private Long customerId;
        @NotBlank private String title;
        @Column(length = 5000) private String description;
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal subtotal = BigDecimal.ZERO;
        @DecimalMin("0") @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal tax = BigDecimal.ZERO;
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal total = BigDecimal.ZERO;
        private String currency = "INR";
        private String status = "DRAFT";
        private LocalDate issueDate;
        private LocalDate validUntil;
        private String convertedInvoiceNumber;
        private Long convertedInvoiceId;
        @ElementCollection(fetch = FetchType.EAGER)
        @CollectionTable(name = "quotation_items", joinColumns = @JoinColumn(name = "quotation_id"))
        @Valid private List<QuotationLineItem> lineItems = new ArrayList<>();
        @Transient private String customerName;
        public String getNumber() { return number; } public void setNumber(String v) { number = v; }
        public Long getCustomerId() { return customerId; } public void setCustomerId(Long v) { customerId = v; }
        public String getTitle() { return title; } public void setTitle(String v) { title = v; }
        public String getDescription() { return description; } public void setDescription(String v) { description = v; }
        public BigDecimal getSubtotal() { return subtotal; } public void setSubtotal(BigDecimal v) { subtotal = v; }
        public BigDecimal getTax() { return tax; } public void setTax(BigDecimal v) { tax = v; }
        public BigDecimal getTotal() { return total; } public void setTotal(BigDecimal v) { total = v; }
        public String getCurrency() { return currency; } public void setCurrency(String v) { currency = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; }
        public LocalDate getIssueDate() { return issueDate; } public void setIssueDate(LocalDate v) { issueDate = v; }
        public LocalDate getValidUntil() { return validUntil; } public void setValidUntil(LocalDate v) { validUntil = v; }
        public String getConvertedInvoiceNumber() { return convertedInvoiceNumber; } public void setConvertedInvoiceNumber(String v) { convertedInvoiceNumber = v; }
        public Long getConvertedInvoiceId() { return convertedInvoiceId; } public void setConvertedInvoiceId(Long v) { convertedInvoiceId = v; }
        public List<QuotationLineItem> getLineItems() { return lineItems; }
        public void setLineItems(List<QuotationLineItem> v) { lineItems = v == null ? new ArrayList<>() : new ArrayList<>(v); }
        public String getCustomerName() { return customerName; }
        public void setCustomerName(String v) { customerName = v; }
    }

    @Embeddable
    public static class QuotationLineItem {
        private String name;
        private String description;
        @Positive @Digits(integer = 16, fraction = 3)
        @Column(precision = 19, scale = 3) private BigDecimal quantity = BigDecimal.ONE;
        @DecimalMin("0.01") @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal unitPrice = BigDecimal.ZERO;
        public String getName() { return name; } public void setName(String v) { name = v; }
        public String getDescription() { return description; } public void setDescription(String v) { description = v; }
        public BigDecimal getQuantity() { return quantity; } public void setQuantity(BigDecimal v) { quantity = v; }
        public BigDecimal getUnitPrice() { return unitPrice; } public void setUnitPrice(BigDecimal v) { unitPrice = v; }
    }

    @Entity @Table(name = "jobs", uniqueConstraints = @UniqueConstraint(columnNames = {"business_id", "number"}))
    public static class Job extends BaseEntity {
        private String number;
        @NotNull private Long customerId;
        private Long quotationId;
        @NotBlank private String title;
        private String description;
        private String status = "SCHEDULED";
        private LocalDateTime scheduledAt;
        private String assignedTo;
        private String address;
        public String getNumber() { return number; } public void setNumber(String v) { number = v; }
        public Long getCustomerId() { return customerId; } public void setCustomerId(Long v) { customerId = v; }
        public Long getQuotationId() { return quotationId; } public void setQuotationId(Long v) { quotationId = v; }
        public String getTitle() { return title; } public void setTitle(String v) { title = v; }
        public String getDescription() { return description; } public void setDescription(String v) { description = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; }
        public LocalDateTime getScheduledAt() { return scheduledAt; } public void setScheduledAt(LocalDateTime v) { scheduledAt = v; }
        public String getAssignedTo() { return assignedTo; } public void setAssignedTo(String v) { assignedTo = v; }
        public String getAddress() { return address; } public void setAddress(String v) { address = v; }
    }

    @Entity @Table(name = "service_reports", uniqueConstraints = @UniqueConstraint(columnNames = {"business_id", "number"}))
    public static class ServiceReport extends BaseEntity {
        private String number;
        @NotNull private Long customerId;
        private Long jobId;
        @NotBlank private String title;
        @Column(length = 5000) private String findings;
        @Column(length = 5000) private String workPerformed;
        private String status = "DRAFT";
        private LocalDateTime completedAt;
        public String getNumber() { return number; } public void setNumber(String v) { number = v; }
        public Long getCustomerId() { return customerId; } public void setCustomerId(Long v) { customerId = v; }
        public Long getJobId() { return jobId; } public void setJobId(Long v) { jobId = v; }
        public String getTitle() { return title; } public void setTitle(String v) { title = v; }
        public String getFindings() { return findings; } public void setFindings(String v) { findings = v; }
        public String getWorkPerformed() { return workPerformed; } public void setWorkPerformed(String v) { workPerformed = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; }
        public LocalDateTime getCompletedAt() { return completedAt; } public void setCompletedAt(LocalDateTime v) { completedAt = v; }
    }

    @Entity(name = "Invoice") @Table(name = "invoices", uniqueConstraints = @UniqueConstraint(columnNames = {"business_id", "number"}))
    public static class Invoice extends BaseEntity {
        private String number;
        @NotNull private Long customerId;
        private Long quotationId;
        private Long jobId;
        @Column(length = 3000) private String description;
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal subtotal = BigDecimal.ZERO;
        @DecimalMin("0") @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal tax = BigDecimal.ZERO;
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal total = BigDecimal.ZERO;
        @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal balance = BigDecimal.ZERO;
        private String currency = "INR";
        private String status = "DUE";
        private LocalDate issueDate;
        private LocalDate dueDate;
        private LocalDate reServiceDate;
        @ElementCollection(fetch = FetchType.EAGER)
        @CollectionTable(name = "invoice_items", joinColumns = @JoinColumn(name = "invoice_id"))
        @Valid private List<QuotationLineItem> lineItems = new ArrayList<>();
        public String getNumber() { return number; } public void setNumber(String v) { number = v; }
        public Long getCustomerId() { return customerId; } public void setCustomerId(Long v) { customerId = v; }
        public Long getQuotationId() { return quotationId; } public void setQuotationId(Long v) { quotationId = v; }
        public Long getJobId() { return jobId; } public void setJobId(Long v) { jobId = v; }
        public String getDescription() { return description; } public void setDescription(String v) { description = v; }
        public BigDecimal getSubtotal() { return subtotal; } public void setSubtotal(BigDecimal v) { subtotal = v; }
        public BigDecimal getTax() { return tax; } public void setTax(BigDecimal v) { tax = v; }
        public BigDecimal getTotal() { return total; } public void setTotal(BigDecimal v) { total = v; }
        public BigDecimal getBalance() { return balance; } public void setBalance(BigDecimal v) { balance = v; }
        public String getCurrency() { return currency; } public void setCurrency(String v) { currency = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; }
        public LocalDate getIssueDate() { return issueDate; } public void setIssueDate(LocalDate v) { issueDate = v; }
        public LocalDate getDueDate() { return dueDate; } public void setDueDate(LocalDate v) { dueDate = v; }
        public LocalDate getReServiceDate() { return reServiceDate; } public void setReServiceDate(LocalDate v) { reServiceDate = v; }
        public List<QuotationLineItem> getLineItems() { return lineItems; }
        public void setLineItems(List<QuotationLineItem> v) { lineItems = v == null ? new ArrayList<>() : new ArrayList<>(v); }
    }

    @Entity @Table(name = "payments")
    public static class Payment extends BaseEntity {
        @NotNull private Long invoiceId;
        @NotNull @Positive @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal amount;
        private String method = "BANK_TRANSFER";
        private String reference;
        private LocalDate paidOn = LocalDate.now();
        private String notes;
        public Long getInvoiceId() { return invoiceId; } public void setInvoiceId(Long v) { invoiceId = v; }
        public BigDecimal getAmount() { return amount; } public void setAmount(BigDecimal v) { amount = v; }
        public String getMethod() { return method; } public void setMethod(String v) { method = v; }
        public String getReference() { return reference; } public void setReference(String v) { reference = v; }
        public LocalDate getPaidOn() { return paidOn; } public void setPaidOn(LocalDate v) { paidOn = v; }
        public String getNotes() { return notes; } public void setNotes(String v) { notes = v; }
    }

    @Entity @Table(name = "equipment")
    public static class Equipment extends BaseEntity {
        @NotNull private Long customerId;
        @NotBlank private String name;
        private String make;
        private String model;
        private String serialNumber;
        private LocalDate installedOn;
        private LocalDate warrantyUntil;
        private String status = "ACTIVE";
        private String notes;
        public Long getCustomerId() { return customerId; } public void setCustomerId(Long v) { customerId = v; }
        public String getName() { return name; } public void setName(String v) { name = v; }
        public String getMake() { return make; } public void setMake(String v) { make = v; }
        public String getModel() { return model; } public void setModel(String v) { model = v; }
        public String getSerialNumber() { return serialNumber; } public void setSerialNumber(String v) { serialNumber = v; }
        public LocalDate getInstalledOn() { return installedOn; } public void setInstalledOn(LocalDate v) { installedOn = v; }
        public LocalDate getWarrantyUntil() { return warrantyUntil; } public void setWarrantyUntil(LocalDate v) { warrantyUntil = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; }
        public String getNotes() { return notes; } public void setNotes(String v) { notes = v; }
    }

    @Entity(name = "Reminder") @Table(name = "reminders", uniqueConstraints = {
            @UniqueConstraint(columnNames = {"business_id", "source_customer_id"})
    })
    public static class Reminder extends BaseEntity {
        @NotNull private Long customerId;
        private Long equipmentId;
        @NotBlank private String title;
        @NotNull private LocalDate dueDate;
        private String status = "PENDING";
        private String channel = "EMAIL";
        private String notes;
        @Column(name = "auto_generated")
        private boolean autoGenerated;
        @Column(name = "source_customer_id")
        private Long sourceCustomerId;
        @Transient private String customerName;
        @Transient private String customerEmail;
        @Transient private String customerPhone;
        public Long getCustomerId() { return customerId; } public void setCustomerId(Long v) { customerId = v; }
        public Long getEquipmentId() { return equipmentId; } public void setEquipmentId(Long v) { equipmentId = v; }
        public String getTitle() { return title; } public void setTitle(String v) { title = v; }
        public LocalDate getDueDate() { return dueDate; } public void setDueDate(LocalDate v) { dueDate = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; }
        public String getChannel() { return channel; } public void setChannel(String v) { channel = v; }
        public String getNotes() { return notes; } public void setNotes(String v) { notes = v; }
        public boolean isAutoGenerated() { return autoGenerated; } public void setAutoGenerated(boolean v) { autoGenerated = v; }
        public Long getSourceCustomerId() { return sourceCustomerId; } public void setSourceCustomerId(Long v) { sourceCustomerId = v; }
        public String getCustomerName() { return customerName; } public void setCustomerName(String v) { customerName = v; }
        public String getCustomerEmail() { return customerEmail; } public void setCustomerEmail(String v) { customerEmail = v; }
        public String getCustomerPhone() { return customerPhone; } public void setCustomerPhone(String v) { customerPhone = v; }
    }

    @Entity(name = "ReminderNotification") @Table(name = "reminder_notifications", uniqueConstraints = {
            @UniqueConstraint(columnNames = {"business_id", "reminder_id", "days_before", "scheduled_for"})
    })
    public static class ReminderNotification extends BaseEntity {
        @NotNull private Long reminderId;
        @NotNull private Long customerId;
        @NotNull private LocalDate scheduledFor;
        private int daysBefore;
        @NotBlank private String title;
        @Column(length = 3000) private String message;
        @Column(name = "is_read")
        private boolean read;
        @Transient private String customerName;
        @Transient private String customerEmail;
        @Transient private String customerPhone;
        @Transient private LocalDate dueDate;
        public Long getReminderId() { return reminderId; } public void setReminderId(Long v) { reminderId = v; }
        public Long getCustomerId() { return customerId; } public void setCustomerId(Long v) { customerId = v; }
        public LocalDate getScheduledFor() { return scheduledFor; } public void setScheduledFor(LocalDate v) { scheduledFor = v; }
        public int getDaysBefore() { return daysBefore; } public void setDaysBefore(int v) { daysBefore = v; }
        public String getTitle() { return title; } public void setTitle(String v) { title = v; }
        public String getMessage() { return message; } public void setMessage(String v) { message = v; }
        public boolean isRead() { return read; } public void setRead(boolean v) { read = v; }
        public String getCustomerName() { return customerName; } public void setCustomerName(String v) { customerName = v; }
        public String getCustomerEmail() { return customerEmail; } public void setCustomerEmail(String v) { customerEmail = v; }
        public String getCustomerPhone() { return customerPhone; } public void setCustomerPhone(String v) { customerPhone = v; }
        public LocalDate getDueDate() { return dueDate; } public void setDueDate(LocalDate v) { dueDate = v; }
    }

    @Entity @Table(name = "recurring_plans")
    public static class RecurringPlan extends BaseEntity {
        @NotNull private Long customerId;
        @NotBlank private String name;
        private String frequency = "MONTHLY";
        @NotNull private LocalDate startDate;
        private LocalDate nextVisitDate;
        @DecimalMin("0") @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal price = BigDecimal.ZERO;
        private String status = "ACTIVE";
        private String notes;
        public Long getCustomerId() { return customerId; } public void setCustomerId(Long v) { customerId = v; }
        public String getName() { return name; } public void setName(String v) { name = v; }
        public String getFrequency() { return frequency; } public void setFrequency(String v) { frequency = v; }
        public LocalDate getStartDate() { return startDate; } public void setStartDate(LocalDate v) { startDate = v; }
        public LocalDate getNextVisitDate() { return nextVisitDate; } public void setNextVisitDate(LocalDate v) { nextVisitDate = v; }
        public BigDecimal getPrice() { return price; } public void setPrice(BigDecimal v) { price = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; }
        public String getNotes() { return notes; } public void setNotes(String v) { notes = v; }
    }

    @Entity @Table(name = "team_members")
    public static class TeamMember extends BaseEntity {
        @NotBlank private String fullName;
        @Email @NotBlank private String email;
        private String role = "TECHNICIAN";
        private String phone;
        private String jobTitle;
        private String department;
        private Integer managedCustomers;
        private boolean active = true;
        @Column(name = "app_user_id")
        private Long appUserId;
        private String status = "ACTIVE";
        private String permissions;
        public String getFullName() { return fullName; } public void setFullName(String v) { fullName = v; }
        public String getName() { return fullName; } public void setName(String v) { fullName = v; }
        public String getEmail() { return email; } public void setEmail(String v) { email = v; }
        public String getRole() { return role; } public void setRole(String v) { role = v; }
        public String getPhone() { return phone; } public void setPhone(String v) { phone = v; }
        public String getMobile() { return phone; } public void setMobile(String v) { phone = v; }
        public String getJobTitle() { return jobTitle; } public void setJobTitle(String v) { jobTitle = v; }
        public String getDepartment() { return department; } public void setDepartment(String v) { department = v; }
        public Integer getManagedCustomers() { return managedCustomers; } public void setManagedCustomers(Integer v) { managedCustomers = v; }
        public boolean isActive() { return active; } public void setActive(boolean v) { active = v; }
        public Long getAppUserId() { return appUserId; } public void setAppUserId(Long v) { appUserId = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; active = !"INACTIVE".equalsIgnoreCase(v); }
        public String getPermissions() { return permissions; } public void setPermissions(String v) { permissions = v; }
    }

    @Entity @Table(name = "subscription_plans")
    public static class SubscriptionPlan extends BaseEntity {
        @NotBlank private String code;
        @NotBlank private String name;
        @DecimalMin("0") @Digits(integer = 17, fraction = 2)
        @Column(precision = 19, scale = 2) private BigDecimal monthlyPrice = BigDecimal.ZERO;
        private String currency = "USD";
        private int includedSeats = 1;
        private String features;
        private boolean active = true;
        public String getCode() { return code; } public void setCode(String v) { code = v; }
        public String getName() { return name; } public void setName(String v) { name = v; }
        public BigDecimal getMonthlyPrice() { return monthlyPrice; } public void setMonthlyPrice(BigDecimal v) { monthlyPrice = v; }
        public String getCurrency() { return currency; } public void setCurrency(String v) { currency = v; }
        public int getIncludedSeats() { return includedSeats; } public void setIncludedSeats(int v) { includedSeats = v; }
        public String getFeatures() { return features; } public void setFeatures(String v) { features = v; }
        public boolean isActive() { return active; } public void setActive(boolean v) { active = v; }
    }

    @Entity @Table(name = "subscriptions")
    public static class Subscription extends BaseEntity {
        @NotBlank private String planCode = "PRO";
        private String status = "ACTIVE";
        private String billingCycle = "MONTHLY";
        private LocalDate startedOn;
        private LocalDate renewsOn;
        private int seats = 1;
        public String getPlanCode() { return planCode; } public void setPlanCode(String v) { planCode = v; }
        public String getPlan() { return planCode; } public void setPlan(String v) { planCode = v; }
        public String getStatus() { return status; } public void setStatus(String v) { status = v; }
        public String getBillingCycle() { return billingCycle; } public void setBillingCycle(String v) { billingCycle = v; }
        public LocalDate getStartedOn() { return startedOn; } public void setStartedOn(LocalDate v) { startedOn = v; }
        public LocalDate getRenewsOn() { return renewsOn; } public void setRenewsOn(LocalDate v) { renewsOn = v; }
        public LocalDate getRenewalDate() { return renewsOn; } public void setRenewalDate(LocalDate v) { renewsOn = v; }
        public int getSeats() { return seats; } public void setSeats(int v) { seats = v; }
    }

    @Entity @Table(name = "business_settings")
    public static class BusinessSettings extends BaseEntity {
        @NotBlank private String businessName;
        private String ownerName;
        @Email @NotBlank private String email;
        private String mobile;
        private String website;
        private String taxNumber;
        @Column(length = 2000) private String address;
        private String currency = "USD";
        private String quotationPrefix = "QT-";
        private String invoicePrefix = "INV-";
        private Long nextQuotationNumber = 1L;
        private Long nextInvoiceNumber = 1L;
        private Integer validityDays = 30;
        @Column(length = 3000) private String paymentInstructions;
        private boolean reminderNotifications = true;
        // Compatibility mapping for legacy databases that still require this column.
        // The retired option is intentionally not exposed by the API or UI.
        @JsonIgnore @Column(name = "email_notifications", nullable = false)
        private boolean emailNotifications = true;
        public String getBusinessName() { return businessName; } public void setBusinessName(String v) { businessName = v; }
        public String getOwnerName() { return ownerName; } public void setOwnerName(String v) { ownerName = v; }
        public String getEmail() { return email; } public void setEmail(String v) { email = v; }
        public String getMobile() { return mobile; } public void setMobile(String v) { mobile = v; }
        public String getWebsite() { return website; } public void setWebsite(String v) { website = v; }
        public String getTaxNumber() { return taxNumber; } public void setTaxNumber(String v) { taxNumber = v; }
        public String getAddress() { return address; } public void setAddress(String v) { address = v; }
        public String getCurrency() { return currency; } public void setCurrency(String v) { currency = v; }
        public String getQuotationPrefix() { return quotationPrefix; } public void setQuotationPrefix(String v) { quotationPrefix = v; }
        public String getInvoicePrefix() { return invoicePrefix; } public void setInvoicePrefix(String v) { invoicePrefix = v; }
        public long getNextQuotationNumber() { return nextQuotationNumber == null ? 1 : nextQuotationNumber; }
        public void setNextQuotationNumber(long v) { nextQuotationNumber = v; }
        public long getNextInvoiceNumber() { return nextInvoiceNumber == null ? 1 : nextInvoiceNumber; }
        public void setNextInvoiceNumber(long v) { nextInvoiceNumber = v; }
        public Integer getValidityDays() { return validityDays; } public void setValidityDays(Integer v) { validityDays = v; }
        public String getPaymentInstructions() { return paymentInstructions; } public void setPaymentInstructions(String v) { paymentInstructions = v; }
        public boolean isReminderNotifications() { return reminderNotifications; } public void setReminderNotifications(boolean v) { reminderNotifications = v; }
        public boolean isEmailNotifications() { return emailNotifications; }
        public void setEmailNotifications(boolean v) { emailNotifications = v; }
    }

    @Entity @Table(name = "activity_events")
    public static class ActivityEvent extends BaseEntity {
        @NotBlank private String employeeName;
        @NotBlank private String action;
        private String entityType;
        private Long entityId;
        @Column(length = 3000) private String description;
        public String getEmployeeName() { return employeeName; } public void setEmployeeName(String v) { employeeName = v; }
        public String getAction() { return action; } public void setAction(String v) { action = v; }
        public String getEntityType() { return entityType; } public void setEntityType(String v) { entityType = v; }
        public Long getEntityId() { return entityId; } public void setEntityId(Long v) { entityId = v; }
        public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    }
}
