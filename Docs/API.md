# ServiBrief REST API

The application API uses `/api/v1` and requires HTTP Basic authentication for business endpoints. No public demo account is provided; local accounts are created through registration or an explicitly enabled `demo` profile with externally supplied credentials.

## Core routes

| Method | Route | Purpose |
|---|---|---|
| POST | `/auth/login` | Validate credentials and return the signed-in user context |
| POST | `/auth/forgot-password` | Public, rate-limited reset request; always returns `202` with generic success |
| POST | `/auth/reset-password` | Public single-use reset; `{token,newPassword,confirmPassword}` |
| GET | `/auth/me` | Return the current user and business |
| GET | `/dashboard` | Tenant-scoped dashboard aggregates |
| GET/POST | `/customers` | List or create customers |
| GET/PUT/DELETE | `/customers/{id}` | Manage one customer |
| GET/POST | `/catalogue` | List or create service templates |
| GET/POST | `/quotations` | List or create quotations |
| GET/PUT/DELETE | `/quotations/{id}` | Manage one quotation |
| POST | `/quotations/{id}/convert` | Convert an approved quotation into an independent invoice |
| GET/POST | `/jobs` | List or create jobs |
| GET/POST | `/service-reports` | List or create independent service reports |
| GET/POST | `/invoices` | List or create invoices |
| GET/POST | `/payments` | List or record payments |
| GET/POST | `/equipment` | List or register equipment |
| GET/POST | `/reminders` | List or create re-service reminders |
| GET | `/notifications` | List durable in-app reminder notifications, newest first |
| PUT/PATCH | `/notifications/{id}/read` | Mark one tenant-owned notification as read |
| GET/POST | `/recurring-plans` | List or create recurring plans |
| GET/POST | `/team` | List or create employee accounts (password required on create) |
| PUT/DELETE | `/team/{id}` | Update/reset an employee password or deactivate access |
| GET | `/activity/summary?employeeEmail=` | Admin-only tenant-scoped employee action summary |
| GET | `/subscription` | Current plan, usage, and available plans |

`POST /auth/forgot-password` accepts `{ "email": "..." }`. For known, unknown, or inactive
accounts it always returns the same `202` response. Active OWNER, ADMIN, and EMPLOYEE users
receive a branded email containing a 15-minute, single-use URL when mail is configured.
Only a SHA-256 token hash is persisted.

`POST /auth/reset-password` returns `204` on success and a generic `400` for an invalid,
expired, already-used, inactive-account, too-short, or mismatched reset. A successful reset
uses BCrypt and revokes every other outstanding reset token for the user.

All collection responses are tenant-scoped by the authenticated business membership. Resource mutations update actor and audit fields server-side; clients cannot select another business by supplying an identifier.

Employee creation/update never returns password material. Employees authenticate through `/auth/login` and are server-side restricted to records they created: customers, quotations, invoices/payments, recurring plans, and reminders. Reminders for an employee-owned customer are also visible and editable. Catalogue entries are shared for reading and creation, but an employee may update or delete only entries they created. Direct access, conversion, payment recording, customer detail, and reference changes are checked against this ownership scope; inaccessible IDs return 404. Owner/admin-only routes include dashboard, team, reports/activity, settings, and subscriptions.

`BaseEntity.createdBy` is assigned server-side only on initial persistence and is immutable. Updates assign `updatedBy` to the current actor without changing the creator. Resource responses expose `createdBy`, `updatedBy`, `employeeEmail`, `creatorName`, and `employeeId` for administrator attribution. Admin list pages show the creator. `/activity/summary` and `/employee-activity` are owner/admin-only, tenant-scoped summaries with exact per-employee counts for customers, quotations, invoices, catalogue items, recurring plans, and reminders, plus action records.

Creating or updating a customer with `reServiceDate` creates or updates one generated in-app re-service reminder. Clearing the date removes only that generated reminder. Reminder responses include transient `customerName`, `customerEmail`, and `customerPhone` fields. Notification generation runs daily at the configured application schedule for exact 10-, 5-, 3-, and 1-day offsets and is idempotent.
