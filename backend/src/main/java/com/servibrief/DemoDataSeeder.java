package com.servibrief;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static com.servibrief.TenantEntities.*;

@Component
public class DemoDataSeeder implements CommandLineRunner {
    private final BusinessRepository businesses;
    private final UserRepository users;
    private final CustomerRepository customers;
    private final ServiceTemplateRepository templates;
    private final QuotationRepository quotations;
    private final JobRepository jobs;
    private final ServiceReportRepository reports;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final EquipmentRepository equipment;
    private final ReminderRepository reminders;
    private final RecurringPlanRepository recurringPlans;
    private final TeamMemberRepository team;
    private final SubscriptionPlanRepository plans;
    private final SubscriptionRepository subscriptions;
    private final BusinessSettingsRepository settings;
    private final BrandingTemplateRepository branding;
    private final ActivityEventRepository activity;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    public DemoDataSeeder(BusinessRepository businesses, UserRepository users, CustomerRepository customers,
                          ServiceTemplateRepository templates, QuotationRepository quotations, JobRepository jobs,
                          ServiceReportRepository reports, InvoiceRepository invoices, PaymentRepository payments,
                          EquipmentRepository equipment, ReminderRepository reminders,
                          RecurringPlanRepository recurringPlans, TeamMemberRepository team,
                          SubscriptionPlanRepository plans, SubscriptionRepository subscriptions,
                          BusinessSettingsRepository settings, BrandingTemplateRepository branding,
                          ActivityEventRepository activity,
                          PasswordEncoder encoder,
                          @Value("${servibrief.demo.email:admin@servibrief.com}") String email,
                          @Value("${servibrief.demo.password:password}") String password) {
        this.businesses = businesses; this.users = users; this.customers = customers; this.templates = templates;
        this.quotations = quotations; this.jobs = jobs; this.reports = reports; this.invoices = invoices;
        this.payments = payments; this.equipment = equipment; this.reminders = reminders;
        this.recurringPlans = recurringPlans; this.team = team; this.plans = plans; this.subscriptions = subscriptions;
        this.encoder = encoder; this.email = email; this.password = password;
        this.settings = settings; this.branding = branding; this.activity = activity;
    }

    @Override @Transactional
    public void run(String... args) {
        if (users.findByEmailIgnoreCase(email).isPresent()) return;
        Business business = new Business();
        business.setName("ServiBrief Demo Services");
        business.setEmail("hello@servibrief-demo.com");
        business.setPhone("+91 98765 43210");
        business.setAddress("42 Service Road, Bengaluru, Karnataka");
        business.setCurrency("INR"); business.setCountry("IN"); business.setTimezone("Asia/Kolkata");
        businesses.save(business);

        AppUser admin = new AppUser();
        admin.setFullName("Aarav Sharma");
        admin.setEmail(email);
        admin.setPasswordHash(encoder.encode(password));
        admin.setRole("OWNER"); admin.setBusiness(business);
        users.save(admin);

        plan("FREE","Free",0,1,"Core records",business);
        plan("STARTER","Starter",9,1,"Invoicing and reports",business);
        plan("PRO","Pro",19,3,"Automation and analytics",business);
        plan("MAX","Max",49,5,"Team management",business);

        Customer priya = customer("Priya Nair","priya.nair@example.com","+91 98450 11022","Indiranagar, Bengaluru","Riya's office contact",business);
        Customer green = customer("Greenleaf Apartments","manager@greenleaf.example","+91 98765 90807","Whitefield, Bengaluru","Apartment association",business);
        Customer daniel = customer("Daniel Thomas","daniel.thomas@example.com","+91 99800 44556","Koramangala, Bengaluru","",business);

        template("Air conditioner preventive service","HVAC","Filter wash, coil inspection and performance check","1499",business);
        template("Water purifier filter replacement","Water Purifier","Replace sediment and carbon filters and sanitize tank","2499",business);
        template("Electrical safety inspection","Electrical","Circuit, earthing and safety device inspection","1999",business);

        Quotation quote = new Quotation();
        quote.setBusiness(business); quote.setCustomerId(priya.getId()); quote.setNumber("QT-DEMO-1001");
        quote.setTitle("Annual AC service package"); quote.setDescription("Preventive service for two split air conditioners");
        quote.setSubtotal(new BigDecimal("2998")); quote.setTax(new BigDecimal("539.64"));
        quote.setTotal(new BigDecimal("3537.64")); quote.setCurrency("INR"); quote.setStatus("APPROVED");
        quote.setValidUntil(LocalDate.now().plusDays(30)); quote.setCreatedBy(email); quote.setUpdatedBy(email);
        quotations.save(quote);

        Job job = new Job();
        job.setBusiness(business); job.setCustomerId(priya.getId()); job.setQuotationId(quote.getId());
        job.setNumber("JOB-DEMO-1001"); job.setTitle("Service two split AC units");
        job.setStatus("COMPLETED"); job.setScheduledAt(LocalDateTime.now().minusDays(3));
        job.setAssignedTo("Vikram Rao"); job.setAddress(priya.getAddress()); job.setCreatedBy(email); job.setUpdatedBy(email);
        jobs.save(job);

        ServiceReport report = new ServiceReport();
        report.setBusiness(business); report.setCustomerId(priya.getId()); report.setJobId(job.getId());
        report.setNumber("SR-DEMO-1001"); report.setTitle("AC preventive service report");
        report.setFindings("Filters clogged and outdoor coil moderately dirty.");
        report.setWorkPerformed("Cleaned filters and coils, checked refrigerant pressure and electrical connections.");
        report.setStatus("COMPLETED"); report.setCompletedAt(LocalDateTime.now().minusDays(3));
        report.setCreatedBy(email); report.setUpdatedBy(email); reports.save(report);

        Invoice invoice = new Invoice();
        invoice.setBusiness(business); invoice.setCustomerId(priya.getId()); invoice.setQuotationId(quote.getId());
        invoice.setJobId(job.getId()); invoice.setNumber("INV-DEMO-1001"); invoice.setDescription("Annual AC service package");
        invoice.setSubtotal(quote.getSubtotal()); invoice.setTax(quote.getTax()); invoice.setTotal(quote.getTotal());
        invoice.setBalance(new BigDecimal("1537.64")); invoice.setCurrency("INR"); invoice.setStatus("PARTIALLY_PAID");
        invoice.setDueDate(LocalDate.now().plusDays(7)); invoice.setCreatedBy(email); invoice.setUpdatedBy(email);
        invoices.save(invoice);
        quote.setConvertedInvoiceNumber(invoice.getNumber()); quote.setStatus("CONVERTED"); quotations.save(quote);

        Payment payment = new Payment();
        payment.setBusiness(business); payment.setInvoiceId(invoice.getId()); payment.setAmount(new BigDecimal("2000"));
        payment.setMethod("UPI"); payment.setReference("UPI-784521"); payment.setPaidOn(LocalDate.now().minusDays(2));
        payment.setCreatedBy(email); payment.setUpdatedBy(email); payments.save(payment);

        Equipment ac = new Equipment();
        ac.setBusiness(business); ac.setCustomerId(priya.getId()); ac.setName("Split AC - Living room");
        ac.setMake("Daikin"); ac.setModel("FTKL50UV16"); ac.setSerialNumber("AC-784521");
        ac.setInstalledOn(LocalDate.now().minusYears(2)); ac.setWarrantyUntil(LocalDate.now().plusMonths(6));
        ac.setCreatedBy(email); ac.setUpdatedBy(email); equipment.save(ac);

        Reminder reminder = new Reminder();
        reminder.setBusiness(business); reminder.setCustomerId(priya.getId()); reminder.setEquipmentId(ac.getId());
        reminder.setTitle("Quarterly AC service follow-up"); reminder.setDueDate(LocalDate.now().plusDays(83));
        reminder.setCreatedBy(email); reminder.setUpdatedBy(email); reminders.save(reminder);

        RecurringPlan maintenance = new RecurringPlan();
        maintenance.setBusiness(business); maintenance.setCustomerId(green.getId()); maintenance.setName("Quarterly water purifier maintenance");
        maintenance.setFrequency("QUARTERLY"); maintenance.setStartDate(LocalDate.now().minusMonths(1));
        maintenance.setNextVisitDate(LocalDate.now().plusMonths(2)); maintenance.setPrice(new BigDecimal("7999"));
        maintenance.setCreatedBy(email); maintenance.setUpdatedBy(email); recurringPlans.save(maintenance);

        TeamMember technician = new TeamMember();
        technician.setBusiness(business); technician.setFullName("Vikram Rao"); technician.setEmail("vikram@servibrief-demo.com");
        technician.setRole("TECHNICIAN"); technician.setPhone("+91 99000 22113");
        technician.setCreatedBy(email); technician.setUpdatedBy(email); team.save(technician);

        Subscription subscription = new Subscription();
        subscription.setBusiness(business); subscription.setPlanCode("MAX"); subscription.setStatus("ACTIVE");
        subscription.setBillingCycle("ANNUAL"); subscription.setStartedOn(LocalDate.now().minusDays(12));
        subscription.setRenewsOn(LocalDate.now().plusDays(353)); subscription.setSeats(5);
        subscription.setCreatedBy(email); subscription.setUpdatedBy(email); subscriptions.save(subscription);

        BusinessSettings configuration = new BusinessSettings();
        configuration.setBusiness(business); configuration.setBusinessName(business.getName());
        configuration.setOwnerName(admin.getFullName()); configuration.setEmail(business.getEmail());
        configuration.setMobile(business.getPhone()); configuration.setAddress(business.getAddress());
        configuration.setCurrency("INR"); configuration.setQuotationPrefix("QT-"); configuration.setInvoicePrefix("INV-");
        configuration.setValidityDays(30); configuration.setPaymentInstructions("UPI or bank transfer. Please include the invoice number.");
        configuration.setCreatedBy(email); configuration.setUpdatedBy(email); settings.save(configuration);

        BrandingTemplate brandingTemplate = new BrandingTemplate();
        brandingTemplate.setBusiness(business); brandingTemplate.setName("ServiBrief Professional");
        brandingTemplate.setType("Invoice"); brandingTemplate.setAccentColor("#245A81");
        brandingTemplate.setTerms("Payment is due within 30 days. Thank you for your business.");
        brandingTemplate.setPaymentInstructions(configuration.getPaymentInstructions());
        brandingTemplate.setCreatedBy(email); brandingTemplate.setUpdatedBy(email); branding.save(brandingTemplate);

        ActivityEvent event = new ActivityEvent();
        event.setBusiness(business); event.setEmployeeName(technician.getFullName()); event.setAction("Completed");
        event.setEntityType("Job"); event.setEntityId(job.getId());
        event.setDescription("Completed annual AC service package for " + priya.getName());
        event.setCreatedBy(email); event.setUpdatedBy(email); activity.save(event);
    }

    private void plan(String code,String name,int price,int seats,String features,Business business) {
        SubscriptionPlan p = new SubscriptionPlan();
        p.setBusiness(business); p.setCode(code); p.setName(name); p.setMonthlyPrice(BigDecimal.valueOf(price));
        p.setCurrency("USD"); p.setIncludedSeats(seats); p.setFeatures(features); p.setCreatedBy(email); p.setUpdatedBy(email);
        plans.save(p);
    }
    private Customer customer(String name,String email,String phone,String address,String notes,Business business) {
        Customer c = new Customer();
        c.setBusiness(business); c.setName(name); c.setEmail(email); c.setPhone(phone); c.setAddress(address);
        c.setNotes(notes); c.setCreatedBy(this.email); c.setUpdatedBy(this.email); return customers.save(c);
    }
    private void template(String name,String category,String description,String price,Business business) {
        ServiceTemplate t = new ServiceTemplate();
        t.setBusiness(business); t.setName(name); t.setCategory(category); t.setDescription(description);
        t.setUnitPrice(new BigDecimal(price)); t.setCreatedBy(email); t.setUpdatedBy(email); templates.save(t);
    }
}
