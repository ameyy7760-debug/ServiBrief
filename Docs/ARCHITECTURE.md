# ServiBrief Architecture

**Status:** Initial technical architecture baseline  
**Architecture style:** Modular monolith  
**Primary stack:** React, TypeScript, Tailwind CSS, Java 21, Spring Boot, Spring Security, Microsoft SQL Server

## 1. Architecture goals

- Deliver a solo-developer-friendly MVP without premature microservices.
- Support multiple businesses in one SaaS application with strict tenant isolation.
- Support Free, Starter, Pro, and Max subscription entitlements.
- Keep customer, document, payment, equipment, and reminder records connected.
- Preserve independent document lifecycles and historical versions.
- Allow future scaling of application instances, database capacity, file storage, email, and background processing.

## 2. High-level logical architecture

```text
Browser / Mobile Web
        |
        | HTTPS
        v
React + TypeScript + Tailwind
        |
        | REST API
        v
Spring Boot Modular Monolith
  | Account & Business
  | Employee / Roles / Permissions
  | Subscription & Entitlements
  | Service Catalogue
  | Customers & Customer Activity
  | Quotations
  | Jobs & Assignments
  | Service Reports
  | Invoices & Payments
  | Equipment & Warranty
  | Re-service Reminders
  | Recurring Services
  | Documents & PDFs
  | Notifications / Email
  | Reporting & Administration
  | Audit
        |
        +------ Microsoft SQL Server (transactional data)
        |
        +------ S3-compatible object storage (PDFs, photos, attachments)
        |
        +------ Transactional email provider
        |
        +------ Spring Scheduler (initial background processing)
```

This is a logical view. Deployment topology, network boundaries, provider choices, and production sizing must be finalized during implementation.

## 3. Technology baseline

| Layer | Technology |
|---|---|
| Frontend | React |
| Frontend language | TypeScript |
| Styling | Tailwind CSS |
| Backend | Java 21 |
| Framework | Spring Boot |
| Security | Spring Security |
| API style | REST |
| Database | Microsoft SQL Server |
| File storage | S3-compatible object storage |
| PDF generation | Server-side HTML-to-PDF |
| Email | Transactional email provider |
| Background jobs | Spring Scheduler initially |
| Hosting | Managed cloud hosting |
| Version control | Git |
| Build | Maven or Gradle |

Do not silently replace these choices. Any proposed change should document the reason, operational impact, migration cost, and effect on the PRD.

## 4. Backend module boundaries

Use modules with explicit responsibilities and dependencies:

1. **Account:** registration, login lifecycle, verification, password reset.
2. **Business:** business profile, settings, document numbering, currency, timezone.
3. **Team:** employee invitations, activation, deactivation, employee profiles.
4. **Authorization:** roles, permissions, business membership, access policies.
5. **Subscription:** plan configuration, billing state, usage, seat entitlements.
6. **Catalogue:** industries, categories, service templates.
7. **Customer:** customer records, addresses, assignments, duplicate management, activity timeline.
8. **Quotation:** quotation items, lifecycle, versions, customer approvals.
9. **Job:** scheduling, assignments, execution details, job activity.
10. **Service Report:** independent reports, report versions, attachments, acknowledgement.
11. **Invoice:** independent invoices, numbering, revisions, status.
12. **Payment:** manual payment records, allocations, receipts, adjustments.
13. **Equipment:** customer equipment, warranty, service history.
14. **Reminder:** next-service dates, reminder schedules, delivery and follow-up history.
15. **Recurring Service:** maintenance plans, visits, renewal and completion history.
16. **Document:** document snapshots, generated PDFs, secure links.
17. **Notification:** email templates, send requests, delivery tracking, retries.
18. **Reporting:** operational and financial aggregates.
19. **Administration:** platform users, support, catalogue administration, monitoring.
20. **Audit:** immutable or append-only business activity history.

Keep business logic in the owning module. Avoid controllers calling unrelated repositories directly.

## 5. Multi-tenancy and identity model

- A business is the tenant boundary for business-owned records.
- A user is an authentication identity.
- A business-user membership connects a user to a business and contains membership status and role/permission context.
- A Max business has one administrator/owner account and employee memberships.
- A customer belongs to a business; customer creator and current assignee are separate references.
- Employee assignment must never replace original creator information.
- Every business-owned record must carry `business_id` or an equivalent enforceable tenant reference.
- Relevant records should retain `created_by_user_id`, `assigned_to_user_id`, and `updated_by_user_id`.

All tenant and employee-level authorization must be enforced server-side and at the data access boundary. Frontend filtering is not security.

## 6. REST API conventions

Proposed conventions:
- Version public APIs, for example `/api/v1/...`.
- Use resource-oriented paths and HTTP methods.
- Use DTOs rather than exposing persistence entities.
- Validate request payloads at the API boundary.
- Return consistent error structures with a stable machine-readable code and safe user-facing message.
- Use pagination and sorting for collection endpoints.
- Apply idempotency protection to operations that may be retried, especially payment-related writes, document issuance, and scheduled notifications.
- Do not expose internal stack traces, database details, or secrets.
- Enforce authorization for every object identifier supplied by a client.

The final endpoint catalogue should be maintained alongside the implementation or in a separate API specification.

## 7. Core workflow and transaction boundaries

The customer lifecycle is:

`Customer → Quotation → Approval → Job → Service Report → Invoice → Payment → Customer History → Re-service Reminder → Repeat Business`

Not every step is mandatory:
- A quotation can exist without a job.
- A service report can exist without an invoice or quotation.
- An invoice can be created directly.
- A job can be created without an approved quotation.
- A quotation-to-invoice conversion creates a new invoice; it does not mutate the approved quotation.

Use database transactions for atomic state changes within a module. For cross-module side effects such as email, PDF generation, or scheduled follow-ups, persist the business change first and dispatch side effects reliably. An outbox pattern is a recommended implementation option when delivery reliability becomes important.

## 8. Document and file architecture

- Microsoft SQL Server stores structured document data and version metadata.
- Object storage stores generated PDFs, logos, photos, and attachments.
- Each issued document preserves a snapshot of the business and customer details used at issue time.
- Quotations, invoices, and service reports have independent IDs, numbering, statuses, and version histories.
- PDFs are representations of structured data, not the source of truth.
- Secure customer links use unguessable, revocable tokens with expiry and limited scope.
- Object storage must not be publicly writable; access should be mediated by the application or short-lived signed URLs.

## 9. Background processing

Use Spring Scheduler initially for:
- Re-service reminders.
- Recurring maintenance visit generation.
- Subscription renewal checks.
- Email retries.
- Overdue invoice checks.
- Scheduled notification processing.

Requirements:
- Jobs must be idempotent.
- Duplicate reminder creation and duplicate emails must be prevented.
- Persist job execution state and failure details.
- Retry transient failures with bounded attempts and backoff.
- Avoid holding database transactions open while calling external providers.
- For multiple application instances, use a database-backed lock or a dedicated scheduler/queue strategy so the same scheduled task is not run concurrently by every instance.

Introduce a dedicated queue and worker architecture only when measured volume or reliability requirements justify it.

## 10. Subscription and entitlement enforcement

Plans:
- Free: $0.
- Starter: $9/month or ₹399/month.
- Pro: $19/month or ₹799/month.
- Max: $49/month or ₹1,999/month; annual $490 or ₹19,990.

Max baseline:
- 1 administrator account.
- 5 employee seats included.
- Additional active employee seats: ₹249 / $6 per employee per month.

Entitlements and usage limits must be enforced by backend services, not just by hiding UI controls. Downgrades must not delete existing data. Existing over-limit data remains accessible while new creation or activation is restricted according to the applicable plan policy.

## 11. Reporting and analytics

- Use tenant-scoped queries.
- Apply employee filters only after verifying the requesting user's permissions.
- Distinguish operational counts from financial totals.
- Define metric calculations centrally to avoid inconsistent dashboard values.
- Use pagination or pre-aggregated summaries when query volume requires it.
- Do not label employee activity counts as productivity or quality without context.

## 12. Observability and operations

Recommended baseline:
- Structured application logs with correlation/request IDs.
- Health and readiness endpoints.
- Error monitoring.
- Background-job failure monitoring.
- Email delivery and retry monitoring.
- Database backup and restore procedures.
- Object-storage lifecycle and retention policies.
- Metrics for registrations, active subscriptions, MRR, usage, storage, email, and errors.

Do not log passwords, access tokens, private customer data, or full payment details.

## 13. Deployment and scaling

Start with a managed deployment of the modular monolith, Microsoft SQL Server, object storage, and transactional email. Keep configuration externalized and secrets in a managed secret store.

Scale application instances horizontally only after confirming stateless session handling, shared file storage, scheduler coordination, and database connection limits.

## 14. Architecture decisions to record

Maintain an Architecture Decision Record (ADR) when changing:
- Framework or database
- Tenant isolation approach
- Authentication/session model
- Object storage provider
- PDF generation library
- Scheduler/queue design
- Billing provider
- Email provider
- Public API compatibility

Each ADR should state context, decision, alternatives, consequences, and migration considerations.
