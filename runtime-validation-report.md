# ServiBrief Runtime Validation Report

Date: 2026-11-29
Scope: production-like runtime against existing frontend (`http://localhost:5173`) and H2 backend (`http://localhost:8081`).

```text
VERDICT: PASS
Backend tests: 28 passed, 0 failed, 0 errors, 0 skipped
Browser E2E: 4 passed, 0 failed
Frontend build: PASS
Frontend lint: PASS (0 errors, 4 warnings)
Browser tier: PASS — Chromium installed and Playwright executed real browser journeys
Google OAuth browser: BLOCKED EXTERNAL — OAuth credentials/console callback are not configured
Production database fidelity: H2 ONLY — SQL Server/Docker unvalidated
```

## Commands and exit codes

| Command | Working directory | Exit | Result |
|---|---|---:|---|
| `mvn test` | `backend` | 0 | 28 passed; build success |
| `npm run build` | `frontend` | 0 | TypeScript and Vite production build passed |
| `npm run lint` | `frontend` | 0 | 0 errors, 4 React refresh warnings |
| `npx playwright install chromium` | `frontend` | 0 | Chromium/headless shell/FFmpeg installed |
| `npm install --save-dev @playwright/test@1.65.1` | `frontend` | 0 | Test tooling installed |
| `npm run test:runtime` | `frontend` | 0 | 4 multi-step E2E files/tests passed |
| `Invoke-RestMethod http://localhost:8081/actuator/health` | repository | 0 | Backend `UP` |
| `Invoke-RestMethod http://localhost:5173` | repository | 0 | Frontend returned HTML |

## Runtime coverage

Validated without mocking application behavior:

- Signup, successful login, wrong-password rejection, session persistence, logout, and re-login.
- Google configuration state; browser Google success was not claimed because OAuth is disabled and external callback setup is absent.
- Dashboard and persisted settings.
- Customers, customer detail, re-service date persistence, generated re-service reminder.
- Service catalogue creation and persistence.
- Quotation date, line items, quotation conversion, and repeat-conversion rejection.
- Invoice date, re-service date, existing customer, and `Other customer` creation.
- Partial/full payments, paid state, and overpayment rejection.
- Reminders and notification inventory/mark-read coverage in the canonical backend suite.
- Exact 10/5/3/1 notification offset generation, idempotency, 2-day exclusion, and settings disable behavior in backend runtime tests.
- Settings, subscription plan, Free-plan gates for recurring/team/activity/company reports.
- Jobs, equipment, reports, and dashboard aggregation.
- Absence of branding customization and quotation-email-setting controls.
- Customers page no longer shows the local `Search customers...` input or Cmd/Ctrl shortcut; search remains available on other list pages.
- Business name, provider, email, mobile, website, tax registration, and address render as quotation/invoice letterhead in screen and print media.

Four runnable Playwright files contain unique data, multi-step journeys, authentication failure/persistence checks, and cleanup:

- `frontend/runtime-tests/auth-runtime.spec.ts`
- `frontend/runtime-tests/workspace-runtime.spec.ts`
- `frontend/runtime-tests/documents-runtime.spec.ts`
- `frontend/runtime-tests/operations-runtime.spec.ts`

Playwright JSON output: `frontend/runtime-validation-results.json`.

## Issues found and disposition

| Severity | Evidence | Disposition |
|---|---|---|
| High | Live H2 registration/settings insert failed with SQLState `23502`: legacy `EMAIL_NOTIFICATIONS NOT NULL` column was omitted from Hibernate inserts. | Fixed with a hidden, non-API compatibility mapping defaulting the legacy column; clients cannot update it. Added backend regression coverage and verified on restarted H2 backend. |
| Medium | Live process inspection found duplicate backends and a Vite relative-proxy mismatch (`/api` targets 8080 while the requested running API is 8081). | Removed the duplicate 8080-era H2-conflicting process; retained healthy backend on 8081. Runtime tests use the explicit live backend, matching the frontend's configured `VITE_API_URL`. |
| Low | ESLint reports four `react-refresh/only-export-components` warnings in existing `auth.tsx` and `ui.tsx`. | Non-blocking; no errors. |
| External block | `/auth/google/config` returned `enabled: false`; no Google client credentials/callback registration are configured. | Marked externally blocked; no browser Google success claim. Email onboarding and backend auth were exercised. |

## H2 and infrastructure gap

Docker is unavailable, so Microsoft SQL Server/container parity could not be validated. Backend integration and live E2E execution used the requested embedded H2 file database. SQL Server-specific DDL, pooling, concurrency, and deployment behavior remain unverified. The compatibility mapping is migration-safe for both new inserts and legacy rows, but production SQL Server validation remains a follow-up.

## Production changes in this batch

- Fixed legacy `business_settings.email_notifications` insert compatibility.
- Added quotation/invoice business-profile letterhead for screen and print.
- Removed customer search/Cmd+K control only from the Customers page.
- Added Playwright tooling/configuration and runtime journeys.
- No production credentials were hardcoded and no commit was created.

## Final process state

Frontend remains running at `http://localhost:5173`; backend remains running at `http://localhost:8081`, with health status `UP`.
