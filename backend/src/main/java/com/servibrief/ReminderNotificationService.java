package com.servibrief;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

import static com.servibrief.TenantEntities.*;

@Service
public class ReminderNotificationService {
    private static final Set<Long> OFFSETS = Set.of(10L, 5L, 3L, 1L);
    private final ReminderRepository reminders;
    private final ReminderNotificationRepository notifications;
    private final CustomerRepository customers;
    private final BusinessSettingsRepository settings;
    private final CurrentTenant tenant;
    private final Entitlements entitlements;
    private final Clock clock;
    private final boolean schedulerEnabled;
    private final SchedulerLeaseService schedulerLease;
    private final Duration leaseDuration;
    private final TransactionTemplate transactions;

    public ReminderNotificationService(ReminderRepository reminders,
                                       ReminderNotificationRepository notifications,
                                       CustomerRepository customers,
                                       BusinessSettingsRepository settings,
                                       CurrentTenant tenant,
                                       Entitlements entitlements,
                                       Clock clock,
                                       SchedulerLeaseService schedulerLease,
                                       PlatformTransactionManager transactionManager,
                                       @Value("${servibrief.notifications.scheduler.enabled:true}") boolean schedulerEnabled,
                                       @Value("${servibrief.notifications.scheduler.lease-duration:PT10M}") Duration leaseDuration) {
        this.reminders = reminders;
        this.notifications = notifications;
        this.customers = customers;
        this.settings = settings;
        this.tenant = tenant;
        this.entitlements = entitlements;
        this.clock = clock;
        this.schedulerEnabled = schedulerEnabled;
        this.schedulerLease = schedulerLease;
        this.leaseDuration = leaseDuration;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    @Scheduled(cron = "${servibrief.notifications.scheduler.cron:0 0 9 * * *}",
            zone = "${servibrief.notifications.scheduler.timezone:Asia/Kolkata}")
    public void scheduledRun() {
        if (schedulerEnabled) {
            schedulerLease.executeIfAcquired(
                    "reminder-notifications", leaseDuration,
                    () -> transactions.executeWithoutResult(status -> generateNotifications()));
        }
    }

    @Transactional
    public int generateNotifications() {
        return process(reminders.findAllPendingForNotificationProcessing(), null);
    }

    @Transactional
    public int generateNotificationsForDate(LocalDate applicationDate) {
        return process(reminders.findAllPendingForNotificationProcessing(), applicationDate);
    }

    private int process(List<Reminder> candidates, LocalDate forcedDate) {
        int created = 0;
        for (Reminder reminder : candidates) {
            Long businessId = reminder.getBusiness().getId();
            if (!settings.findAllByBusinessIdOrderByIdDesc(businessId).stream().findFirst()
                    .map(BusinessSettings::isReminderNotifications).orElse(true)) continue;
            LocalDate today = forcedDate == null ? businessDate(reminder.getBusiness()) : forcedDate;
            long daysBefore = ChronoUnit.DAYS.between(today, reminder.getDueDate());
            if (!OFFSETS.contains(daysBefore)) continue;
            if (notifications.existsByBusinessIdAndReminderIdAndDaysBeforeAndScheduledFor(
                    businessId, reminder.getId(), (int) daysBefore, today)) continue;
            Customer customer = customers.findByIdAndBusinessId(reminder.getCustomerId(), businessId)
                    .orElse(null);
            ReminderNotification notification = new ReminderNotification();
            notification.setBusiness(reminder.getBusiness());
            notification.setReminderId(reminder.getId());
            notification.setCustomerId(reminder.getCustomerId());
            notification.setScheduledFor(today);
            notification.setDaysBefore((int) daysBefore);
            notification.setTitle(daysBefore + "-day re-service reminder");
            notification.setMessage(reminderMessage(reminder, customer, (int) daysBefore));
            notification.setCreatedBy("SYSTEM");
            notification.setUpdatedBy("SYSTEM");
            notifications.save(notification);
            created++;
        }
        return created;
    }

    private LocalDate businessDate(Business business) {
        try {
            return LocalDate.now(clock.withZone(ZoneId.of(business.getTimezone())));
        } catch (RuntimeException ignored) {
            return LocalDate.now(clock);
        }
    }

    private static String reminderMessage(Reminder reminder, Customer customer, int daysBefore) {
        String name = customer == null ? reminder.getCustomerName() : customer.getName();
        String identity = name == null ? "Customer" : name;
        String phone = customer == null ? reminder.getCustomerPhone() : customer.getPhone();
        String email = customer == null ? reminder.getCustomerEmail() : customer.getEmail();
        return "Re-service for " + identity + " is due on " + reminder.getDueDate() + " (" + daysBefore
                + " days from now). Phone: " + (phone == null || phone.isBlank() ? "not provided" : phone)
                + ". Email: " + (email == null || email.isBlank() ? "not provided" : email) + ".";
    }

    @Transactional(readOnly = true)
    public List<ReminderNotification> list() {
        Long businessId = tenant.business().getId();
        List<ReminderNotification> values = notifications.findAllByBusinessIdOrderByCreatedAtDesc(businessId)
                .stream().filter(this::canRead).toList();
        values.forEach(this::enrich);
        return values;
    }

    @Transactional
    public ReminderNotification markRead(Long id) {
        ReminderNotification notification = notifications.findByIdAndBusinessId(id, tenant.business().getId())
                .orElseThrow(() -> new ApiException(org.springframework.http.HttpStatus.NOT_FOUND,
                        "NOT_FOUND", "Notification " + id + " was not found"));
        if (!canRead(notification))
            throw new ApiException(org.springframework.http.HttpStatus.NOT_FOUND,
                    "NOT_FOUND", "Notification " + id + " was not found");
        notification.setRead(true);
        notification.setUpdatedBy(tenant.email());
        ReminderNotification saved = notifications.save(notification);
        enrich(saved);
        return saved;
    }

    private void enrich(ReminderNotification notification) {
        customers.findByIdAndBusinessId(notification.getCustomerId(), notification.getBusiness().getId())
                .ifPresent(customer -> {
                    notification.setCustomerName(customer.getName());
                    notification.setCustomerEmail(customer.getEmail());
                    notification.setCustomerPhone(customer.getPhone());
                });
        reminders.findByIdAndBusinessId(notification.getReminderId(), notification.getBusiness().getId())
                .ifPresent(reminder -> notification.setDueDate(reminder.getDueDate()));
    }

    private boolean canRead(ReminderNotification notification) {
        if (!entitlements.isEmployee()) return true;
        boolean ownCustomer = customers.findByIdAndBusinessId(
                notification.getCustomerId(), notification.getBusiness().getId())
                .map(customer -> tenant.email().equalsIgnoreCase(customer.getCreatedBy()))
                .orElse(false);
        boolean ownReminder = reminders.findByIdAndBusinessId(
                notification.getReminderId(), notification.getBusiness().getId())
                .map(reminder -> tenant.email().equalsIgnoreCase(reminder.getCreatedBy()))
                .orElse(false);
        return ownCustomer || ownReminder;
    }
}
