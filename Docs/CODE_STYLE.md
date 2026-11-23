# ServiBrief Code Style and Engineering Conventions

**Stack:** React, TypeScript, Tailwind CSS, Java 21, Spring Boot, Spring Security, Microsoft SQL Server  
**Status:** Proposed conventions for a consistent solo-developed codebase.

## 1. General principles

- Prefer readable, explicit code over clever abstractions.
- Keep modules cohesive and responsibilities clear.
- Avoid premature microservices and unnecessary frameworks.
- Keep business rules out of UI components and HTTP controllers.
- Validate at system boundaries.
- Make financial calculations deterministic and testable.
- Preserve tenant and audit context through every business operation.
- Do not introduce a dependency without a clear need.

## 2. Repository organization

A suggested structure:

```text
servicebrief/
  frontend/
    src/
      app/
      components/
      features/
      hooks/
      lib/
      routes/
      styles/
      types/
  backend/
    src/
      main/
        java/.../servicebrief/
          account/
          business/
          team/
          authorization/
          subscription/
          catalogue/
          customer/
          quotation/
          job/
          servicereport/
          invoice/
          payment/
          equipment/
          reminder/
          recurringservice/
          document/
          notification/
          reporting/
          administration/
          audit/
        resources/
      test/
  docs/
  infra/
  scripts/
```

Adapt package and folder names to the actual build tooling, but preserve clear feature/module boundaries.

## 3. Java 21 and Spring conventions

- Use standard Java naming: `UpperCamelCase` for types and `lowerCamelCase` for fields/methods.
- Use packages by business capability, not only by technical layer.
- Keep controllers thin: parse requests, invoke application services, return DTOs.
- Put business rules in application/domain services.
- Use repositories for persistence access; avoid repository calls from controllers.
- Use request and response DTOs; do not serialize JPA entities directly.
- Use constructor injection.
- Prefer immutable request/value objects where practical.
- Use Bean Validation for request constraints and enforce critical rules in domain services too.
- Use explicit transaction boundaries on application service methods.
- Avoid broad `@Transactional` boundaries around slow external network calls.
- Use a consistent exception-to-API-error mapping.
- Do not swallow exceptions or return success after a failed operation.
- Use `BigDecimal` for monetary calculations; never `double` or `float`.
- Use `Instant`/`OffsetDateTime` for instants and `ZoneId` for business timezone behavior.
- Use enums or controlled reference values for defined statuses.
- Keep configuration externalized; do not commit secrets.

### Suggested backend layering

```text
controller/   HTTP boundary and request/response mapping
application/  use cases and transaction orchestration
domain/       business rules and value objects
repository/   persistence interfaces and implementations
integration/  email, object storage, billing, external providers
config/       Spring configuration
```

This is a guide, not a mandate to create empty layers for every small feature.

## 4. TypeScript and React conventions

- Enable TypeScript strict mode.
- Use `PascalCase` for React components and types; `camelCase` for variables and functions.
- Prefer function components and hooks.
- Keep components focused; extract reusable UI only when the abstraction is clear.
- Keep API access in a shared client/service layer, not scattered through components.
- Use explicit types for API responses and form models.
- Avoid `any`; use `unknown` and narrow it when the shape is not known.
- Handle loading, empty, validation, permission-denied, success, and failure states.
- Do not treat hidden UI controls as authorization.
- Use semantic HTML and accessible labels.
- Avoid duplicating backend business rules in frontend calculations.

## 5. Tailwind and CSS conventions

- Use shared design tokens and reusable component variants.
- Avoid arbitrary values when an existing token or utility fits.
- Keep component-specific styles close to the component.
- Avoid global selectors that unexpectedly affect unrelated modules.
- Ensure focus, hover, disabled, error, and loading states are designed.
- Do not use color alone to communicate status.
- Follow the responsive and accessibility rules in `DESIGN_SYSTEM.md`.

## 6. API and DTO conventions

- Use versioned REST routes, such as `/api/v1`.
- Use nouns for resource paths and HTTP methods for operations.
- Use explicit request/response DTOs.
- Validate input at the API boundary.
- Return consistent error payloads with stable error codes.
- Paginate collection endpoints.
- Avoid exposing internal database IDs or fields unless needed by the client.
- Authorize every record lookup using business and user context.
- Document breaking API changes.

## 7. Naming conventions

- Use descriptive names based on business language: `ServiceReminder`, `QuotationVersion`, `PaymentAllocation`.
- Avoid vague names such as `DataManager`, `Helper2`, or `CommonService`.
- Use `createdByUserId`, `assignedToUserId`, and `updatedByUserId` distinctly.
- Use `businessId` consistently for tenant scope.
- Keep status names aligned with the PRD.
- Name booleans as predicates, e.g. `isActive`, `hasOutstandingBalance`.

## 8. Financial and date/time rules

- Use `BigDecimal` and Microsoft SQL Server `NUMERIC` for money.
- Store currency code with amounts.
- Centralize rounding rules.
- Recalculate and validate totals on the server.
- Never trust a client-supplied grand total.
- Store timestamps in UTC and render them in the business/user timezone.
- Use calendar-aware date operations for reminder schedules and recurring services.
- Preserve the timezone used to interpret business-local schedules.

## 9. Error handling and logging

- Log with correlation/request IDs.
- Use structured logs.
- Do not log passwords, tokens, payment secrets, or unnecessary customer data.
- Return safe user-facing errors.
- Keep detailed diagnostic information in protected server logs.
- Distinguish validation errors, authorization errors, missing resources, conflicts, and provider failures.

## 10. Comments and documentation

- Explain why a non-obvious decision exists, not what obvious code does.
- Document public APIs and non-trivial domain rules.
- Add ADRs for architecture changes.
- Keep README and setup instructions current.
- Update tests and docs when behavior changes.

## 11. Formatting and static analysis

Recommended tooling to select and configure:
- Java formatter and static analysis (e.g. Spotless and Checkstyle/PMD or equivalent).
- ESLint and Prettier for TypeScript.
- TypeScript strict type checking.
- Dependency and secret scanning.
- SonarQube/SonarCloud or equivalent quality gate if adopted.

The exact versions and rulesets should be pinned in repository configuration so local and CI results match.

## 12. Pull request / change checklist

- [ ] Change is within the correct module.
- [ ] Tenant scope and authorization are enforced server-side.
- [ ] Input is validated.
- [ ] Errors are handled consistently.
- [ ] Financial and date calculations are server-authoritative.
- [ ] Audit history is updated where required.
- [ ] Tests cover success, failure, and authorization.
- [ ] Accessibility and responsive behavior are checked.
- [ ] Documentation and migrations are updated.
- [ ] No secrets or customer data are committed.
