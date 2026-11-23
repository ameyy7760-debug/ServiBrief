# ServiBrief Design System

**Status:** Initial implementation baseline  
**Product:** ServiBrief  
**Applies to:** React, TypeScript, Tailwind CSS web application

> This document translates the ServiBrief PRD into practical UI standards. Exact brand colors, typography, and logo assets were not specified in the PRD; the visual tokens below are proposed defaults and should be confirmed before production branding is finalized.

## 1. Product experience principles

1. **Fast for field work:** prioritize common tasks such as finding a customer, creating a quotation, recording a service, and collecting a payment.
2. **Customer-centric:** customer profiles are the primary hub for documents, equipment, payments, service history, and reminders.
3. **Professional documents:** quotations, invoices, and service reports must look trustworthy and preserve the business's branding.
4. **Progressive complexity:** keep common workflows simple; expose advanced settings only when relevant.
5. **Role-aware:** show employees only modules and records permitted by their role and business permissions.
6. **Clear system feedback:** every save, send, approval, failure, permission denial, and limit state must be communicated clearly.
7. **Responsive by default:** support desktop, tablet, and mobile layouts, especially for technicians working on-site.

## 2. Information architecture

### Standard business navigation

1. Dashboard
2. Quotations
3. Invoices
4. Services & Jobs
5. Recurring Services
6. Customers
7. Re-service Reminders
8. Reports & Analytics
9. Branding & Templates
10. Settings

### Max administrator navigation

Add permission-controlled sections:
- Employees
- Team Management
- Employee Activity
- Company Reports

### Max employee navigation

Render only authorized modules. A typical technician may see:
- Dashboard
- My Customers
- My Jobs
- Quotations, if permitted
- Service Reports
- Invoices, if permitted
- Re-service Reminders
- Profile and Settings

Do not show disabled or inaccessible modules as if they were usable.

## 3. Proposed visual foundations

These are starter tokens, not final brand commitments.

| Token | Proposed value | Usage |
|---|---|---|
| `brand.primary` | `#245A81` | Primary actions, active navigation |
| `brand.deep` | `#17365D` | Strong headings, document accents |
| `brand.accent` | `#2F8F83` | Secondary accent, positive highlights |
| `surface.canvas` | `#F7F9FC` | Application background |
| `surface.card` | `#FFFFFF` | Cards and panels |
| `text.primary` | `#17212B` | Main text |
| `text.secondary` | `#5B6875` | Supporting text |
| `border.default` | `#DCE3EA` | Dividers and input borders |
| `status.success` | `#21865B` | Paid, completed, approved |
| `status.warning` | `#B7791F` | Due soon, pending |
| `status.danger` | `#C0393B` | Overdue, failed, rejected |
| `status.info` | `#2874C7` | Informational states |

Use semantic tokens rather than hard-coded colors inside components. Confirm contrast against WCAG 2.2 AA targets before release.

## 4. Typography and spacing

- Use a clean sans-serif system font stack. A bundled font may be introduced after licensing and performance review.
- Use a consistent type scale: page title, section heading, card heading, body, supporting text, and metadata.
- Body text should remain comfortably readable on mobile.
- Use a 4px base spacing scale; common gaps should be multiples of 4.
- Keep line lengths readable and avoid dense, wide text blocks.
- Use tabular numerals for amounts, invoice numbers, dates, and dashboard metrics where available.

## 5. Layout and responsive behavior

- Desktop: persistent navigation with a clear content area and optional contextual panel.
- Tablet: compact navigation and stacked content where needed.
- Mobile: single-column forms, large touch targets, sticky primary actions only when they do not obscure content.
- Data tables must provide a mobile alternative such as stacked rows or horizontally scrollable tables with clear labels.
- Filters should collapse into a filter panel on narrow screens.
- Preserve access to customer contact and job details during field workflows.

## 6. Component standards

Build reusable components for:
- Buttons: primary, secondary, tertiary, destructive, and loading states.
- Form controls: text, email, phone with country code, currency, date, searchable select, textarea, file upload.
- Data display: status badge, amount, document reference, customer summary, empty state, pagination.
- Navigation: sidebar, breadcrumbs, tabs, role-aware menu.
- Feedback: inline validation, toast, confirmation dialog, error panel, skeleton loader.
- Business workflows: customer selector, service line item editor, tax/discount summary, payment allocation, document preview, reminder schedule editor.
- Max: employee selector, assignment control, permission matrix, seat usage indicator, audit timeline.

Components must have documented variants and avoid one-off styling where a shared component is appropriate.

## 7. Forms and validation

- Group fields by task, not by database table.
- Clearly identify required fields and explain optional fields where helpful.
- Validate on the client for immediate feedback and on the server for authority.
- Preserve entered data after recoverable errors.
- Use appropriate input types and input modes.
- Currency, tax, discount, quantity, and totals must be formatted consistently.
- Never rely on frontend calculations as the authoritative financial result.
- Warn before leaving a form with unsaved changes.
- Do not silently change historical customer snapshots when the customer profile is edited.

## 8. Documents and PDF presentation

Quotations, invoices, and service reports are independent documents with their own identifiers, status, version history, and PDF representation.

Document templates should support:
- Business logo and identity
- Business and customer details
- Document number and dates
- Line items, quantities, prices, discounts, tax, totals
- Terms, notes, payment instructions, and signatures as applicable
- Page numbering and multi-page layouts
- Consistent print margins and readable tables

Issued documents and generated historical PDFs must remain stable when business branding or customer details later change.

## 9. Status and interaction language

Use the exact business states defined in the PRD where applicable:
- Quotations: Draft, Sent, Viewed, Approved, Rejected, Revision Requested, Expired, Converted.
- Jobs: Draft, Scheduled, Assigned, In Progress, Completed, Cancelled, On Hold.
- Invoices: Draft, Pending, Partially Paid, Paid, Overdue, Cancelled.
- Reminders: Pending, Scheduled, Sent, Delivery Failed, Contacted, Interested, Quote Requested, Quote Sent, Service Scheduled, Completed, Not Interested, Rescheduled.

Do not infer that a reminder means the customer accepted a booking. Customer acknowledgement of service completion is not acceptance of invoice terms or payment obligations.

## 10. Accessibility

- Target WCAG 2.2 AA.
- All controls must be keyboard operable and have visible focus.
- Provide programmatic labels and accessible names.
- Do not communicate status by color alone.
- Maintain sufficient contrast and scalable text.
- Support screen readers for dialogs, validation, tables, and status updates.
- Respect reduced-motion preferences.
- Use accessible confirmation flows for destructive actions.

## 11. Subscription and permission-aware UI

- Show plan limits and usage close to the action that consumes a quota.
- Explain upgrade paths without blocking unrelated access to existing records.
- Downgrades must not imply that existing data will be deleted.
- For Max, show included, active, and available employee seats before inviting or activating an employee.
- Deactivated employees must lose access, but their historical business records remain visible to authorized administrators.

## 12. Design quality checklist

- [ ] Uses shared design tokens and components.
- [ ] Works at desktop, tablet, and mobile widths.
- [ ] Has loading, empty, success, validation, permission-denied, and failure states.
- [ ] Uses role-aware navigation and actions.
- [ ] Preserves historical document snapshots.
- [ ] Uses clear financial formatting.
- [ ] Meets keyboard and screen-reader expectations.
- [ ] Has no decorative control that appears interactive but does nothing.
