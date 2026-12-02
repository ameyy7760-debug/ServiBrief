# ServiBrief Security Requirements

**Status:** Security baseline for implementation  
**Applies to:** Web application, REST API, database, object storage, background jobs, and administrative tooling.

> The PRD establishes baseline security requirements. Controls labelled **Recommended implementation control** add engineering detail and should be validated against the final hosting, identity, and provider choices.

## 1. Security objectives

- Prevent one business from accessing another business's records.
- Enforce employee-level access according to roles and permissions.
- Protect customer, employee, financial, and document information.
- Secure authentication, customer portal links, files, and background processing.
- Preserve auditability for important business and administrative actions.
- Support data export, deletion, retention, backup, and recovery workflows.

## 2. Authentication

Required:
- Email verification.
- Secure password storage.
- Password reset.
- Login and logout.
- Session/token management.
- Login protection.
- Account activation and suspension.
- Individual employee authentication.
- Immediate employee access revocation when deactivated.

Recommended implementation controls:
- Use Spring Security and a vetted password-hashing algorithm such as Argon2id or BCrypt with an appropriately configured work factor.
- Never store or log plaintext passwords.
- The browser uses the server-managed session cookie for application requests after login; passwords
  are not persisted in `localStorage` or `sessionStorage`.
- Session cookies are HttpOnly and SameSite=Lax. Production deployments must set
  `SERVIBRIEF_COOKIE_SECURE=true` behind HTTPS.
- Use short-lived access credentials and securely managed refresh/session mechanisms.
- If browser cookies are used, set `Secure`, `HttpOnly`, and appropriate `SameSite` attributes; implement CSRF protection for cookie-authenticated state-changing requests.
- Rate-limit login, password reset, verification, and invitation endpoints.
- Use generic authentication error messages to reduce account enumeration.
- Invalidate active sessions when a user is suspended, deactivated, or has critical permissions revoked.
- Do not allow administrators to view employee passwords.
- Password reset is available to every active AppUser role. Reset tokens use 32 random bytes,
  are URL-safe, expire after 15 minutes by default, and are stored only as SHA-256 hashes.
- Reset links are single-use. A successful reset invalidates other outstanding reset tokens,
  while forgot-password responses remain indistinguishable for known and unknown accounts.
- Forgot-password requests are bounded in memory and rate-limited per source address and
  normalized email. Audit events never contain email addresses, tokens, passwords, or provider keys.
- Password-reset mail is sent through Resend. `servibrief.com` (including the configured
  `support@servibrief.com` sender) must be verified in the Resend account before delivery.

## 3. Authorization and tenant isolation

- Enforce role-based access control.
- Enforce business-level and employee-level access control.
- Validate document-level and customer-level access on every request.
- Restrict platform administration separately from business administration.
- Employees must not elevate their own permissions.
- Frontend hiding is not authorization.

Recommended implementation controls:
- Resolve the authenticated user's active business membership server-side.
- Employee route authorization is enforced by Spring Security: only quotations, invoices/payments,
  service catalogue, recurring services, customers, reminders/notifications, and authentication
  context are permitted. Dashboard, employee management, settings, subscriptions, reports, and
  activity endpoints require OWNER or ADMIN.
- Scope every business query by the authorized `business_id`.
- Verify ownership before reading, updating, deleting, exporting, or generating a link for a record.
- Use centralized authorization services or method-level policies; avoid scattered ad hoc checks.
- Reject client-supplied business IDs unless the user is authorized for that business.
- Test object-level authorization against guessed and cross-tenant identifiers.
- Keep platform-admin privileges separate, narrowly assigned, and audited.

## 4. Max employee access

- Each employee has an individual account.
- Employee roles and permission changes must be auditable.
- Employee access must be revocable.
- Deactivated employees lose application access immediately.
- Their historical records remain part of the business and visible to authorized administrators.
- Employee passwords are BCrypt-hashed, minimum eight characters, never serialized, and may be
  reset by an owner/admin. Existing TeamMember rows can be assigned an account explicitly.
- Team member and AppUser active flags are synchronized. Inactive principals are rejected even when
  an already-issued session presents authentication.
- Reassignment must preserve original creator and assignment history.
- Employee permissions must be checked by the backend for each operation.

## 5. Customer portal and document links

The customer portal does not require a ServiBrief account, but access must be controlled.

Recommended implementation controls:
- Generate cryptographically random, unguessable tokens.
- Store only a secure hash of the token where feasible.
- Scope each token to a specific document or explicitly authorized set of documents.
- Apply expiry, revocation, and optional customer verification.
- Avoid placing sensitive information in URLs.
- Rate-limit token attempts and record access events.
- Do not expose adjacent customer records through predictable IDs.
- Ensure quotation approval records the exact version, status, timestamp, identity/verification method, comments, and optional signature.
- Keep customer acknowledgement of service completion distinct from acceptance of invoice terms or payment obligations.

## 6. Data protection and secrets

Required:
- HTTPS.
- Secure handling of passwords and tokens.
- Encryption at rest where supported.
- Secure file storage.
- Restricted document access.
- Audit logs.

Recommended implementation controls:
- Store secrets in a managed secret store or protected deployment environment, never in source control.
- Keep `.env` and provider credential exports ignored; commit placeholders only in `.env.example`.
- Rotate provider credentials and signing keys according to a documented policy.
- Encrypt sensitive backups and restrict backup access.
- Minimize sensitive data in logs and analytics.
- Security audit events must use safe event/outcome/request identifiers and must never include passwords, OAuth codes/tokens, cookies, or secret values.
- Use TLS for database and provider connections where supported.
- Apply least privilege to database, storage, email, and deployment identities.
- Separate development, staging, and production credentials and data.

## 7. File upload and object storage

- Validate file size, type, and content; do not trust filename extensions alone.
- Generate storage keys server-side.
- Prevent path traversal and overwrite of another tenant's object.
- Store uploads privately and authorize every download.
- Consider malware scanning for user-uploaded files.
- Apply size and count limits based on subscription and operational policy.
- Avoid serving active content from the primary application origin where possible.
- Use short-lived signed URLs only after authorization.
- Record file ownership, business, uploader, and related document.

## 8. API and application security

Recommended implementation controls:
- Validate all request inputs on the server.
- Use parameterized queries and ORM-safe query construction.
- Encode output appropriately to reduce XSS risk.
- Configure CORS with explicit trusted origins.
- Add rate limits and abuse controls to public and sensitive endpoints.
- Use secure HTTP headers, including an appropriate Content Security Policy.
- Avoid mass assignment by using explicit request DTOs.
- Return safe error messages; never return stack traces or SQL details.
- Keep dependencies patched and scan them regularly.
- Protect state-changing endpoints against CSRF where applicable.
- Apply idempotency controls to retried financial and notification operations.

## 9. Payments and financial records

The initial release supports manual payment recording. Online payment gateway integration is a future enhancement.

- Do not store card numbers or security codes.
- Record payment method, amount, date, reference, notes, and received-by identity as required by the PRD.
- Calculate outstanding amounts from valid allocations and adjustments.
- Do not mark an invoice paid before the balance is satisfied.
- Prevent unauthorized edits/deletions of recorded payments.
- Use auditable adjustments for corrections.
- If a payment gateway is added later, verify provider callbacks/webhooks and never trust browser redirects as proof of payment.

## 10. Audit logging

Record important events, including:
- Login/security events where appropriate.
- Customer creation, updates, and assignment changes.
- Quotation creation, revisions, approvals, and status changes.
- Job assignments and status updates.
- Service report creation and issue.
- Invoice creation and changes.
- Payment recording and adjustments.
- Reminder scheduling and sending.
- Employee activation, deactivation, and permission changes.
- Subscription and seat changes.
- Administrative access to customer data.

Audit records should include actor, business, action, target, timestamp, and relevant safe metadata. Ordinary users must not be able to edit audit history. Avoid recording secrets or unnecessary personal data.

## 11. Background jobs and email

- Make reminder scheduling and notification processing idempotent.
- Prevent duplicate sends.
- Keep provider credentials outside the database where practical.
- Record delivery identifiers and delivery status where supported.
- Retry transient failures with bounded attempts.
- Do not retry permanent failures indefinitely.
- Respect customer communication preferences, consent, and opt-out requirements.
- Service reminders must not become unrestricted marketing communications.

## 12. Subscription and access enforcement

- Enforce plan limits and employee seats in backend services.
- Do not rely on frontend feature flags for security.
- Do not delete existing data on downgrade.
- Define a clear grace-period and access policy for failed payments.
- Deactivating an employee releases a seat but preserves history.
- Expose usage and seat counts only to authorized business administrators.

## 13. Privacy and legal readiness

Provide:
- Privacy policy.
- Terms and conditions.
- Subscription terms.
- Communication preferences and consent handling.
- Data export.
- Account deletion and customer data deletion/retention workflows.
- Document retention policy.

Tax, invoice, employment, and privacy obligations vary by country. Do not claim universal legal compliance. Obtain jurisdiction-specific legal review before launch in each target market.

## 14. Security testing and release gate

- [ ] Cross-tenant access tests pass.
- [ ] Employee role and assignment tests pass.
- [ ] Deactivated employee sessions are revoked.
- [ ] Customer portal tokens expire and can be revoked.
- [ ] File access is tenant-scoped.
- [ ] Authentication endpoints are rate-limited.
- [ ] Secrets are absent from repository and logs.
- [ ] Dependencies and container images are scanned.
- [ ] Backup restoration has been tested.
- [ ] Audit events cover critical actions.
- [ ] No unresolved critical/high security findings remain without documented risk acceptance.
