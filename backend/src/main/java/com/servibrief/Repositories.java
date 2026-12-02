package com.servibrief;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import static com.servibrief.TenantEntities.*;

@Repository interface BusinessRepository extends JpaRepository<Business, Long> {}
@Repository interface UserRepository extends JpaRepository<AppUser, Long> {
    @EntityGraph(attributePaths = "business")
    Optional<AppUser> findByEmailIgnoreCase(String email);
    List<AppUser> findAllByBusinessId(Long businessId);
}
@Repository interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update PasswordResetToken token set token.usedAt = :usedAt " +
            "where token.user.id = :userId and token.usedAt is null")
    int revokeUnusedByUser(@Param("userId") Long userId, @Param("usedAt") Instant usedAt);
}
@NoRepositoryBean
interface TenantRepository<T extends TenantEntities.BaseEntity> extends JpaRepository<T, Long> {
    List<T> findAllByBusinessIdOrderByIdDesc(Long businessId);
    List<T> findAllByBusinessIdAndCreatedByIgnoreCaseOrderByIdDesc(Long businessId, String createdBy);
    Optional<T> findByIdAndBusinessId(Long id, Long businessId);
}
@Repository interface CustomerRepository extends TenantRepository<Customer> {}
@Repository interface ServiceTemplateRepository extends TenantRepository<ServiceTemplate> {}
@Repository interface QuotationRepository extends TenantRepository<Quotation> {}
@Repository interface JobRepository extends TenantRepository<Job> {}
@Repository interface ServiceReportRepository extends TenantRepository<ServiceReport> {}
@Repository interface InvoiceRepository extends TenantRepository<Invoice> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.id = :id and i.business.id = :businessId")
    Optional<Invoice> findByIdAndBusinessIdForUpdate(@Param("id") Long id,
                                                    @Param("businessId") Long businessId);
}
@Repository interface PaymentRepository extends TenantRepository<Payment> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Payment> findOneByIdAndBusinessId(Long id, Long businessId);
}
@Repository interface EquipmentRepository extends TenantRepository<Equipment> {}
@Repository interface ReminderRepository extends TenantRepository<Reminder> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reminder> findOneForUpdateByBusinessIdAndSourceCustomerId(Long businessId, Long sourceCustomerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reminder r join fetch r.business where r.dueDate is not null and upper(r.status) in ('PENDING', 'SCHEDULED')")
    List<Reminder> findAllPendingForNotificationProcessing();
}
@Repository interface ReminderNotificationRepository extends TenantRepository<ReminderNotification> {
    @Query("select (count(n) > 0) from ReminderNotification n where n.business.id = :businessId " +
            "and n.reminderId = :reminderId and n.daysBefore = :daysBefore and n.scheduledFor = :scheduledFor")
    boolean existsByBusinessIdAndReminderIdAndDaysBeforeAndScheduledFor(
            @Param("businessId") Long businessId, @Param("reminderId") Long reminderId,
            @Param("daysBefore") int daysBefore, @Param("scheduledFor") LocalDate scheduledFor);
    List<ReminderNotification> findAllByBusinessIdOrderByCreatedAtDesc(Long businessId);
}
@Repository interface RecurringPlanRepository extends TenantRepository<RecurringPlan> {}
@Repository interface TeamMemberRepository extends TenantRepository<TeamMember> {
    Optional<TeamMember> findByEmailIgnoreCaseAndBusinessId(String email, Long businessId);
    long countByBusinessIdAndActiveTrue(Long businessId);
}
@Repository interface SubscriptionPlanRepository extends TenantRepository<SubscriptionPlan> {}
@Repository interface SubscriptionRepository extends TenantRepository<Subscription> {}
@Repository interface BusinessSettingsRepository extends TenantRepository<BusinessSettings> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<BusinessSettings> findForNumberingUpdateByBusinessId(Long businessId);
}
@Repository interface ActivityEventRepository extends TenantRepository<ActivityEvent> {}
