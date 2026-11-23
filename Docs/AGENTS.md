# AGENTS.md — ServiBrief Repository Instructions

This file provides working instructions for AI coding agents and contributors operating in the ServiBrief repository.

## 1. Product context

ServiBrief is a global, self-service SaaS platform for independent service professionals, technicians, contractors, and service businesses.

It manages:
- Customers and customer history
- Service catalogue and templates
- Quotations and customer approvals
- Jobs and assignments
- Independent service reports and attachments
- Invoices and manual payment tracking
- Equipment and warranty records
- Re-service reminders and recurring maintenance plans
- Business branding and PDF documents
- Subscriptions, usage limits, and administration
- Max-plan employee accounts, permissions, and company-wide visibility

The core lifecycle is:

`Customer → Quotation → Approval → Job → Service Report → Invoice → Payment → Customer History → Re-service Reminder → Repeat Business`

Not every step is mandatory. Preserve the independent creation paths defined in the PRD.

## 2. Source-of-truth documents

Before implementing a feature, read the relevant documents:
- `PRD.md` or the current product requirements document
- `DESIGN_SYSTEM.md`
- `ARCHITECTURE.md`
- `DATABASE.md`
- `SECURITY.md`
- `CODE_STYLE.md`
- `TESTING.md`

If these documents conflict, do not silently choose one. Identify the conflict and ask for clarification or document a proposed resolution. The PRD is the product behavior baseline; architecture and security documents govern implementation constraints.

## 3. Technology baseline

- Frontend: React, TypeScript, Tailwind CSS
- Backend: Java 21, Spring Boot, Spring Security
- API: REST
- Database: Microsoft SQL Server
- Files: S3-compatible object storage
- PDFs: server-side HTML-to-PDF
- Email: transactional email provider
- Background processing: Spring Scheduler initially
- Architecture: modular monolith
- Build: Maven or Gradle; follow the existing repository choice

Do not replace the stack, introduce microservices, or add major infrastructure without explaining the reason and obtaining approval.

## 4. Non-negotiable product rules

1. **Tenant isolation:** every business-owned record must be scoped to the correct `business_id`; enforce this server-side.
2. **Customer-centric history:** quotations, jobs, reports, invoices, payments, equipment, and reminders connect to the central customer record.
3. **Independent documents:** quotations, service reports, and invoices have independent IDs, numbering, statuses, versions, and lifecycles.
4. **Historical integrity:** issued documents preserve the customer/business data and content used at issue time.
5. **Quotation conversion:** conversion creates a new invoice; it never mutates the approved quotation.
6. **Financial integrity:** use decimal-safe calculations; outstanding balance is invoice total minus valid allocations and adjustments.
7. **Payment status:** do not mark an invoice Paid until its outstanding balance is satisfied.
8. **Reminder semantics:** a reminder is not customer acceptance or a confirmed booking.
9. **Employee traceability:** preserve original creator, current assignee, and last updater separately.
10. **Employee offboarding:** deactivation revokes access but never deletes historical business records.
11. **Backend enforcement:** permissions, plan limits, employee seats, and tenant access cannot rely on frontend checks.
12. **Idempotency:** scheduled reminders, email sends, and retryable operations must prevent duplicates.
13. **No fabricated capability:** do not implement or display a feature as functional unless its backend behavior and permissions exist.

## 5. Subscription baseline

- Free: $0/month.
- Starter: $9/month or ₹399/month.
- Pro: $19/month or ₹799/month.
- Max: $49/month or ₹1,999/month.
- Max annual: $490/year or ₹19,990/year.
- Max includes 1 administrator and 5 employee seats.
- Additional active employee seats: ₹249 / $6 per employee per month.

Do not change these values or plan entitlements without an explicit product decision. Enforce limits in backend services and preserve existing data on downgrade.

## 6. Max plan access model

- Each employee has an individual login identity.
- Suggested roles: Administrator, Manager, Technician/Employee, Accounts/Finance.
- Permissions may be customized by the administrator.
- Customer ownership and assignment are separate.
- Administrators retain company-wide visibility.
- Employee visibility is restricted by configured permissions.
- Record employee actions in audit history.
- Show seat allowance and usage to administrators.
- Deactivating an employee releases a seat but retains historical records.

## 7. Implementation workflow

For each task:
1. Inspect the existing code and repository conventions before editing.
2. Identify the owning module and related API/database/UI flows.
3. Read relevant sections of the PRD and supporting engineering docs.
4. State assumptions where the requirements are incomplete.
5. Implement the smallest coherent change.
6. Add or update database migrations where needed.
7. Add unit, integration, authorization, and UI tests as appropriate.
8. Run formatting, linting, type checks, builds, and relevant tests.
9. Review tenant isolation, permissions, audit history, and subscription limits.
10. Summarize files changed, behavior implemented, tests run, and remaining risks.

Do not claim tests passed unless they were actually run.

## 8. Backend rules

- Keep controllers thin.
- Use DTOs; do not expose persistence entities directly.
- Use constructor injection.
- Keep domain rules in application/domain services.
- Use transactions for atomic database state changes.
- Avoid network calls inside long-running database transactions.
- Use `BigDecimal` for money.
- Validate on the server.
- Use consistent error responses.
- Authorize every object access using authenticated business membership.
- Use migrations for schema changes; never edit an already-applied migration.

## 9. Frontend rules

- TypeScript strict mode.
- Reuse design-system tokens and components.
- Use accessible semantic controls.
- Implement loading, empty, validation, error, success, and permission-denied states.
- Treat backend authorization as authoritative.
- Do not duplicate financial or subscription rules as frontend-only logic.
- Preserve user-entered form data after recoverable errors.
- Ensure responsive behavior for field technicians.

## 10. Security rules

- Never commit secrets, tokens, credentials, or real customer data.
- Never log passwords, tokens, or payment secrets.
- Enforce tenant and object-level authorization server-side.
- Keep customer portal tokens scoped, expiring, and revocable.
- Keep object storage private and authorize downloads.
- Rate-limit sensitive public endpoints.
- Audit employee permission, assignment, payment, document, and administrative actions.
- Do not weaken security controls to make a test pass.

## 11. Testing expectations

At minimum, add tests for:
- The new feature's normal behavior.
- Validation and error behavior.
- Cross-tenant access denial.
- Role/permission denial where relevant.
- Subscription entitlement enforcement where relevant.
- Historical document integrity where relevant.
- Audit history where relevant.
- Idempotency for scheduled or retryable work.

Use synthetic test data. Keep tests deterministic and isolate external services.

## 12. Dependency and architecture discipline

- Prefer existing dependencies and patterns.
- Avoid unnecessary abstractions and generic frameworks.
- Do not add a microservice for a module that fits the modular monolith.
- Pin dependency versions through the existing build/dependency management.
- Explain significant dependency additions and security implications.
- Record material architecture changes as ADRs.

## 13. Definition of done

A change is complete only when:
- Requirements and assumptions are clear.
- Backend behavior and UI behavior agree.
- Tenant and permission checks are implemented.
- Subscription rules are enforced where applicable.
- Data migrations are included and tested.
- Audit and historical integrity are preserved.
- Tests are added and relevant checks pass.
- Documentation is updated.
- No known critical security issue is introduced.
- The final summary accurately reports what was and was not verified.
