# ServiBrief REST API

The application API uses `/api/v1` and requires HTTP Basic authentication for business endpoints. The local development account is `admin@servibrief.com` / `password`.

## Core routes

| Method | Route | Purpose |
|---|---|---|
| POST | `/auth/login` | Validate credentials and return the signed-in user context |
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
| GET/POST | `/recurring-plans` | List or create recurring plans |
| GET/POST | `/team` | List or invite team members |
| GET | `/subscription` | Current plan, usage, and available plans |

All collection responses are tenant-scoped by the authenticated business membership. Resource mutations update actor and audit fields server-side; clients cannot select another business by supplying an identifier.
