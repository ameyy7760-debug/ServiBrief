# ServiBrief Testing Strategy

**Status:** Initial test strategy  
**Objective:** Verify business workflows, tenant isolation, document integrity, subscription entitlements, and reliability.

## 1. Testing principles

- Test behavior and business outcomes, not implementation details alone.
- Treat tenant isolation and authorization as release-critical.
- Test financial calculations with precise decimal values.
- Verify that historical documents do not change after source records are edited.
- Test scheduled jobs for retries and duplicate prevention.
- Use representative roles and subscription plans in test data.
- Keep tests deterministic; isolate time, external providers, and generated identifiers where possible.

## 2. Test levels

### Unit tests

Backend:
- Domain calculations and status transitions.
- Quotation and invoice totals, discounts, and taxes.
- Payment allocations and outstanding balances.
- Reminder scheduling and idempotency keys.
- Subscription entitlements and employee seat calculations.
- Permission policy decisions.

Frontend:
- Form validation and formatting.
- Status and entitlement presentation.
- Role-aware navigation.
- Component interaction and accessibility states.

### Integration tests

- Spring application services with Microsoft SQL Server.
- Repository tenant filters and foreign-key constraints.
- REST validation and error mapping.
- Authentication and authorization.
- Object storage adapter behavior.
- Email provider adapter and retry state.
- PDF generation and document snapshot persistence.
- Scheduler coordination and job idempotency.

### End-to-end tests

Exercise complete user journeys through the browser and API:
- Registration and business onboarding.
- Customer creation and history.
- Quotation draft, send, approval, revision, and conversion.
- Direct invoice creation.
- Manual and partial payment recording.
- Job execution and service report generation.
- Equipment and warranty record management.
- Re-service reminders and customer communication.
- Recurring maintenance plans.
- Max employee invitation, assignment, and administrator oversight.
- Subscription upgrade, downgrade, and usage limits.

## 3. Critical business test scenarios

### Customer and history
- One customer has multiple quotations, jobs, reports, invoices, payments, equipment records, and reminders.
- Editing customer contact details does not change issued document snapshots.
- Duplicate merge preserves historical references.
- Reassignment preserves original creator and assignment history.

### Quotations
- Draft can be edited.
- Sent quotation changes create a revision.
- Approval is tied to the exact version.
- Rejection and revision request are recorded.
- Conversion creates a separate invoice.
- Quotation approval does not imply job completion or payment.

### Jobs and service reports
- Job can be created from approved quotation, customer profile, or directly.
- Service report can be created without quotation, job, or invoice where allowed.
- Job status transitions are validated.
- Photos are grouped and access-controlled.
- Issued report history is preserved.
- Customer acknowledgement remains distinct from payment acceptance.

### Invoices and payments
- Invoice can be created directly or from an approved quotation.
- Invoice numbering remains unique under concurrent requests.
- Partial payments update outstanding balance correctly.
- Invoice is not marked Paid until outstanding balance is zero or appropriately adjusted.
- Payment corrections are auditable.
- Issued invoice data is not silently overwritten.

### Reminders and recurring services
- Configured reminder stages are scheduled at the correct local dates.
- Duplicate scheduler execution does not create duplicate reminders or emails.
- Retry behavior is bounded and visible.
- Delivery failure is recorded.
- Customer opt-out and communication preferences are respected.
- Reminder does not automatically create a booking or customer acceptance.
- Recurring plan visits do not duplicate reminders for the same event.

### Max employee management
- Owner creates an employee with an explicit password and the employee signs in individually.
- Employee sees only the permitted quotations, invoices, catalogue, recurring, customer, reminder, and support navigation.
- Employee attempts against dashboard/team/settings/subscription/report/activity return 403.
- Employee record writes retain the employee email and appear in the admin activity summary.
- Administrator can view all business records.
- Assignment and reassignment preserve history.
- Deactivated employee loses access immediately.
- Password reset invalidates old credentials; deactivation denies both new login and an existing session.
- Employee's historical records remain available to authorized administrators.
- Permission changes are audited.
- Seat count and additional-seat billing rules are enforced.

## 4. Tenant isolation and authorization matrix

Create at least:
- Business A administrator
- Business A manager
- Business A technician
- Business A accounts user
- Business B administrator
- Platform administrator

Verify:
- Business A users cannot read, modify, export, or infer Business B records.
- A technician cannot access another employee's restricted customer/job.
- Accounts role cannot manage employees unless explicitly granted.
- Manager access is limited to assigned scope.
- Platform administration is separately authorized and audited.
- Changing an object ID in a URL or request body never bypasses authorization.

## 5. Subscription and quota tests

Test all four plans:
- Free: 1 business profile, 5 saved service templates, 5 customers, 5 invoices/month, 5 quotations/month; basic history, manual payment tracking, PDF generation, basic branding, manual next-service date entry; no manual reminder email, automated reminders, or employee accounts.
- Starter: 1 business profile, up to 500 customers, 100 invoices/month, 100 quotations/month; manual reminder email and basic reminder history; no automated scheduled reminders or employee accounts.
- Pro: unlimited business profiles, customers, invoices, and quotations; automated reminders, schedules, bulk reminder emails, advanced history/reporting; no employee accounts.
- Max: Pro features plus 1 administrator and 5 included employee seats; additional active seats at ₹249 / $6 per employee per month.

Verify:
- Backend rejects over-limit creation.
- Usage resets according to the billing period.
- Upgrade unlocks features only after successful payment confirmation.
- Downgrade does not delete existing data.
- Existing over-limit data remains accessible according to policy.
- Employee seat activation and deactivation update usage correctly.
- Failed payment/grace-period behavior follows the documented subscription policy.

## 6. Security tests

- Authentication rate limits and password reset behavior.
- Password hashing and no plaintext secret logging.
- CSRF/XSS protections as applicable to the chosen session model.
- CORS and security headers.
- Cross-tenant object access.
- Customer portal token expiry, revocation, and scope.
- Private file upload/download authorization.
- Employee privilege escalation attempts.
- Administrative data access audit events.
- Secret and dependency scanning.

## 7. Non-functional tests

- Search and list performance with representative data volumes.
- Pagination correctness.
- PDF generation with multi-page documents and attachments.
- Background job performance and scheduler concurrency.
- Email provider outage and retry handling.
- Database backup and restore.
- Application restart during scheduled work.
- Responsive UI checks on desktop, tablet, and mobile.
- Accessibility checks for keyboard navigation and screen readers.

Performance targets and load profiles are not yet specified in the PRD; define measurable targets before production launch.

## 8. Test data and environments

- Use synthetic customers, employees, businesses, and documents.
- Never copy production personal data into development/test environments unless formally approved and protected.
- Maintain separate development, test/staging, and production credentials.
- Use provider sandboxes or test doubles for email and billing.
- Seed a representative service catalogue without embedding secrets.
- Make test fixtures reproducible.

## 9. CI quality gates

Recommended pipeline:
1. Format and lint.
2. Compile/build.
3. Unit tests.
4. Integration tests.
5. Frontend type check and tests.
6. Dependency and secret scanning.
7. Migration validation.
8. End-to-end critical workflows.
9. Package/deploy to staging.
10. Smoke tests.

Block release for failing critical tests, tenant isolation failures, broken migrations, or unresolved critical security findings without documented risk acceptance.

## 10. Release checklist

- [ ] All critical workflows pass.
- [ ] Tenant isolation suite passes.
- [ ] Role/permission suite passes.
- [ ] Subscription entitlement tests pass.
- [ ] Financial calculations are verified.
- [ ] Document snapshot/version tests pass.
- [ ] Reminder idempotency and retry tests pass.
- [ ] Backup restore has been tested.
- [ ] Monitoring and alerts are configured.
- [ ] Rollback/recovery steps are documented.
# Reminder and onboarding verification

- Verify customer re-service date creation, idempotent edits, due-date changes, and clearing without deleting manual reminders.
- Verify exact-once 10/5/3/1-day notification creation, skipped offset days, disabled business reminder settings, tenant isolation, and read state.
- Verify Google onboarding displays saved confirmation and logs out only after “Proceed to login”; no onboarding password is written to browser storage.
- Scheduler date tests use an explicit date. Production uses the business timezone when valid, then the configured application timezone (`servibrief.timezone`, default `Asia/Kolkata`).
