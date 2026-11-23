package com.servibrief;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static com.servibrief.TenantEntities.*;

@Repository interface BusinessRepository extends JpaRepository<Business, Long> {}
@Repository interface UserRepository extends JpaRepository<AppUser, Long> {
    @EntityGraph(attributePaths = "business")
    Optional<AppUser> findByEmailIgnoreCase(String email);
}
@NoRepositoryBean
interface TenantRepository<T extends TenantEntities.BaseEntity> extends JpaRepository<T, Long> {
    List<T> findAllByBusinessIdOrderByIdDesc(Long businessId);
    Optional<T> findByIdAndBusinessId(Long id, Long businessId);
}
@Repository interface CustomerRepository extends TenantRepository<Customer> {}
@Repository interface ServiceTemplateRepository extends TenantRepository<ServiceTemplate> {}
@Repository interface QuotationRepository extends TenantRepository<Quotation> {}
@Repository interface JobRepository extends TenantRepository<Job> {}
@Repository interface ServiceReportRepository extends TenantRepository<ServiceReport> {}
@Repository interface InvoiceRepository extends TenantRepository<Invoice> {
}
@Repository interface PaymentRepository extends TenantRepository<Payment> {}
@Repository interface EquipmentRepository extends TenantRepository<Equipment> {}
@Repository interface ReminderRepository extends TenantRepository<Reminder> {}
@Repository interface RecurringPlanRepository extends TenantRepository<RecurringPlan> {}
@Repository interface TeamMemberRepository extends TenantRepository<TeamMember> {}
@Repository interface SubscriptionPlanRepository extends TenantRepository<SubscriptionPlan> {}
@Repository interface SubscriptionRepository extends TenantRepository<Subscription> {}
@Repository interface BusinessSettingsRepository extends TenantRepository<BusinessSettings> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<BusinessSettings> findForNumberingUpdateByBusinessId(Long businessId);
}
@Repository interface BrandingTemplateRepository extends TenantRepository<BrandingTemplate> {}
@Repository interface ActivityEventRepository extends TenantRepository<ActivityEvent> {}
