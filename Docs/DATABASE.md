# ServiBrief Database Design

**Database:** Microsoft SQL Server  
**Status:** Initial logical data model; physical schema and migrations are implementation tasks.

## 1. Database principles

1. Microsoft SQL Server is the source of truth for structured business data.
2. Every business-owned record must be tenant-scoped by `business_id` or an equivalent enforceable relationship.
3. Use foreign keys for relational integrity.
4. Preserve creator, assignee, and last-updater separately.
5. Store timestamps consistently in UTC; display them using the business or user timezone.
6. Use document snapshots and versions to preserve issued content.
7. Keep quotations, service reports, and invoices as independent records.
8. Store files in S3-compatible object storage; keep file metadata and references in SQL Server.
9. Use migrations for all schema changes. Do not modify production schemas manually.
10. Define indexes based on actual query patterns and validate with query plans.

## 2. Logical entity catalogue

| Module | Main entities |
|---|---|
| Account | `users`, `roles`, `user_roles`, `verification_tokens` |
| Business | `business_profiles`, `business_settings` |
| Employee management | `business_users`, `employee_profiles`, `employee_invitations` |
| Permissions | `permissions`, `role_permissions`, `user_permissions` |
| Catalogue | `industries`, `service_categories`, `service_templates` |
| Customer | `customers`, `customer_addresses`, `customer_assignments`, `customer_activities` |
| Quotation | `quotations`, `quotation_items`, `quotation_versions`, `quotation_approvals` |
| Job | `jobs`, `job_assignments`, `job_activities` |
| Service report | `service_reports`, `service_report_items`, `report_attachments`, `report_versions` |
| Invoice | `invoices`, `invoice_items`, `invoice_versions` |
| Payment | `payments`, `payment_allocations`, `payment_receipts` |
| Equipment | `customer_equipment`, `equipment_history`, `warranties` |
| Reminder | `service_reminders`, `reminder_schedules`, `reminder_events` |
| Recurring services | `maintenance_plans`, `plan_services`, `plan_visits` |
| Documents | `stored_documents`, `document_versions` |
| Subscription | `subscriptions`, `subscription_plans`, `subscription_usage`, `billing_transactions` |
| Notification | `notifications`, `email_templates`, `email_deliveries` |
| Administration | `admin_users`, `support_requests` |
| Audit | `audit_logs` |

Names are illustrative logical names. Final naming and normalization should be established in migrations.

## 3. Tenant and membership relationships

Conceptual relationship:

```text
users
  |
  +--- business_users --- business_profiles
            |
            +--- role / permission assignments
            |
            +--- employee_profiles (where applicable)

business_profiles
  +--- customers
  +--- quotations
  +--- jobs
  +--- service_reports
  +--- invoices
  +--- payments
  +--- equipment
  +--- reminders
  +--- maintenance_plans
  +--- subscriptions
```

A user may have a business membership. A Max employee is an individual user with a membership in the business. Do not use a shared employee login.

## 4. Common audit and ownership fields

Business-owned tables should generally include:
- `id`
- `business_id`
- `created_at`
- `created_by_user_id`
- `updated_at`
- `updated_by_user_id`
- `status` where applicable

Records that can be assigned should also include:
- `assigned_to_user_id` (nullable where unassigned is valid)

Keep assignment history in a separate history/event table where the PRD requires traceability. Do not overwrite original creator fields when reassignment occurs.

Use database constraints and indexes to prevent cross-tenant references. Where appropriate, use composite uniqueness such as `(business_id, document_number)`.

## 5. Core entity relationships

### Customer

A customer belongs to one business and can have:
- Multiple addresses
- Quotations and quotation versions
- Jobs and job assignments
- Service reports
- Invoices and invoice versions
- Payments and allocations
- Equipment and warranty records
- Re-service reminders
- Maintenance plans
- Activity timeline entries

A customer merge must preserve historical document references and audit history. Use a controlled merge record or redirect relationship rather than destructive deletion.

### Quotations

- `quotation` belongs to a business and customer.
- `quotation_item` belongs to a quotation.
- `quotation_version` preserves revisions/snapshots.
- `quotation_approval` records the exact version, status, timestamp, identity/verification method, comments, and optional signature.
- An approved quotation converted to an invoice creates a new invoice record with its own identifier and lifecycle.

### Jobs and service reports

- A job may reference a customer and optionally a source quotation.
- A job may have one or more assignments and activity events.
- A service report is an independent document and may optionally reference a job.
- A service report can exist without a quotation, job, or invoice as permitted by the product workflow.
- Report attachments reference object-storage objects and their categories.

### Invoices and payments

- An invoice belongs to a business and customer and may optionally reference a quotation, job, or service report.
- Invoice items are stored independently from quotation items.
- A payment is a recorded receipt and can be allocated to one or more invoices if the implemented allocation model supports it.
- Outstanding balance is derived from invoice total less valid allocated payments and applicable adjustments.
- Do not mark an invoice paid until the outstanding amount is satisfied.
- Corrections to issued financial records must be auditable; do not silently overwrite or delete payment history.

### Equipment and reminders

- Equipment belongs to a customer and business.
- Equipment history links service events, reports, repairs, replacements, and inspections.
- A reminder references a customer and may reference equipment, service, completed job, or maintenance plan.
- Reminder schedule and delivery events must be recorded to prevent duplicate sends and retain history.
- A reminder is not proof of customer acceptance or a confirmed booking.
- `customers.re_service_date` drives one idempotent generated reminder (`reminders.auto_generated` and `source_customer_id`). Manual reminders remain independent.
- `reminder_notifications` stores tenant, reminder, customer, trigger date, days-before offset, title/message, and read state. Unique `(business_id, reminder_id, days_before, scheduled_for)` prevents duplicate in-app delivery.

### Recurring service plans

Maintenance plans are business-to-customer agreements and are separate from ServiBrief software subscriptions. Track plan configuration, acceptance, visits, renewal preference, and completion history.

## 6. Document snapshots and versioning

For issued quotations, invoices, and service reports:
- Preserve the exact customer and business details used at issue time.
- Preserve line items, prices, discounts, tax settings, terms, and totals.
- Preserve the version that a customer approved.
- Preserve the generated PDF reference and issue timestamp.
- Use controlled revisions, cancellation, or applicable credit-note workflows for corrections.
- Changes to a customer profile, service template, or branding configuration must not silently change historical documents or PDFs.

Structured database data remains authoritative; PDF files are representations.

## 7. Numbering and uniqueness

- Document numbers must be unique within the relevant business scope.
- Support configurable prefixes and sequential numbering.
- Use database-safe allocation under concurrent requests; do not generate numbers with an unsafe `MAX(number) + 1` query.
- Enforce uniqueness with database constraints.
- Define behavior for cancelled documents and numbering gaps before implementation.

## 8. Indexing guidance

Evaluate indexes for:
- `business_id` on all tenant-owned tables.
- `(business_id, customer_id)` on customer-linked records.
- `(business_id, status, created_at)` for common list views.
- `(business_id, assigned_to_user_id, status)` for employee work queues.
- `(business_id, document_number)` unique indexes.
- Reminder due dates and processing status.
- Invoice due dates and payment status.
- Foreign keys used in joins and deletes.

Avoid adding indexes without query evidence; indexes increase write and storage costs.

## 9. Data types and precision

- Use `NUMERIC` with an explicitly chosen precision/scale for money, not floating-point types.
- Store currency code alongside monetary values.
- Define rounding rules for line totals, discounts, tax, and invoice totals.
- Use `TIMESTAMPTZ` for instants and store business timezone identifiers separately.
- Use appropriate lengths and constraints for document numbers, email addresses, and external references.
- Store phone numbers in a normalized international format while retaining country code information as needed.

## 10. Deletion, retention, and privacy

- Prefer controlled deactivation/soft deletion for business records where history must remain.
- Employee deactivation must not delete employee-created records.
- Define account deletion, customer data deletion, and retention workflows by applicable jurisdiction and contract.
- Avoid indefinite retention by default without a documented purpose.
- Maintain backups and test restore procedures.
- Ensure export and deletion workflows are tenant-scoped and auditable.

## 11. Migrations and seed data

- Use version-controlled migrations (tool choice to be finalized, e.g. Flyway or Liquibase).
- Never edit an already-applied migration; create a new migration.
- Test migrations against a clean database and a representative existing database.
- Keep seed/reference data separate from customer data.
- The initial catalogue is expected to contain approximately 1,560 service/job types across 78 categories; import it through repeatable, validated seed/import processes.
- Do not place real customer data or secrets in seed files.

## 12. Required database tests

- Tenant isolation and cross-business foreign-key rejection.
- Unique document numbering under concurrent creation.
- Correct payment allocation and outstanding balance.
- Historical snapshot stability after customer or branding edits.
- Customer reassignment without losing creator history.
- Employee deactivation without deleting business records.
- Idempotent reminder scheduling.
- Migration upgrade and rollback/recovery strategy.
