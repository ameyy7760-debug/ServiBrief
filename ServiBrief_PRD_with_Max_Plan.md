ServiBrief -- Complete Product Requirements Document (PRD) Global,
Self-Service SaaS

Product: ServiBrief

Product Type: Global, Self-Service SaaS

Target Market: Independent service professionals, technicians,
contractors, and service businesses

Business Model: Monthly and annual subscriptions

Development Approach: Solo-developed MVP using a modular monolith
architecture

# 1. Product Overview

## 1.1 Introduction

ServiBrief is a cloud-based service documentation and customer
management platform designed for independent service professionals and
small-to-large service businesses.

The platform enables businesses to manage their complete customer
service lifecycle, from creating quotations and recording completed work
to generating invoices, tracking payments, maintaining customer
histories, and managing repeat-service reminders.

ServiBrief replaces disconnected spreadsheets, manually prepared
documents, and informal customer follow-ups with a structured and
professional workflow.

The platform will support four subscription tiers: Free, Starter, Pro,
and Max.

The Max plan will introduce multi-user business management, allowing
larger companies to create employee accounts and manage their teams
through an administrator account.

## 1.2 Product Vision

To become a simple, affordable, and reliable service management platform
that helps service businesses manage customers, employees,
documentation, payments, and repeat business.

## 1.3 Primary Objectives

-   Simplify quotation, service report, and invoice creation.

-   Maintain one central customer record.

-   Provide a complete history of customer interactions and services.

-   Document completed work with photos and notes.

-   Track invoices, partial payments, and outstanding balances.

-   Maintain equipment and warranty records.

-   Automate customer re-service reminders through email.

-   Support recurring maintenance plans.

-   Provide professional, branded PDF documents.

-   Allow customers to view and approve documents through secure links.

-   Support employee accounts for larger companies.

-   Allow administrators to manage employees and view their customers.

-   Provide a fully self-service subscription model.

## 1.4 Target Users

-   Independent technicians.

-   Electricians.

-   Plumbers.

-   HVAC service providers.

-   Appliance repair professionals.

-   Water purifier maintenance providers.

-   Pest control businesses.

-   Cleaning and maintenance companies.

-   Automotive service providers.

-   IT support and repair professionals.

-   Equipment installation and maintenance businesses.

-   Medium and large service companies with multiple employees.

# 2. Core Product Workflow

ServiBrief must support the following end-to-end customer lifecycle:

Customer → Quotation → Approval → Job → Service Report → Invoice →
Payment → Customer History → Re-service Reminder → Repeat Business

Not every workflow must follow every step.

-   A quotation can exist without a job.

-   A service report can exist without an invoice.

-   An invoice can be created directly without a quotation.

-   A job can be created without an approved quotation.

-   A customer can have multiple quotations, jobs, reports, invoices,
    payments, equipment records, and reminders.

For Max subscribers, the workflow must also support employee ownership
and administrator visibility.

Company Admin → Employee Account → Assigned Customers → Quotations /
Jobs / Reports / Invoices → Customer History → Re-service Reminders

Employees should work within the business account, while the
administrator retains the management visibility and controls defined by
the company's permissions.

# 3. User Registration and Onboarding

## 3.1 Registration

Users should be able to register independently.

Registration fields:

-   Full name -- mandatory.

-   Email address -- mandatory.

-   Mobile number -- optional or configurable.

-   Country code -- searchable international selector.

-   Password -- mandatory.

-   Country -- mandatory.

-   Preferred language.

## 3.2 Account Verification

-   Email verification through a secure link.

-   Password reset.

-   Login and logout.

-   Secure password storage.

-   Account activation and suspension handling.

## 3.3 Business Setup

After registration, users should be guided through business profile
setup.

Business profile fields: Field Requirement

Business name Optional

Owner/service provider name Mandatory

Business address Mandatory

Country Mandatory

Business email Mandatory

Business mobile Mandatory

Service category Mandatory

Business logo Optional

Tax registration number Optional

Business registration number Optional

Website Optional

Digital signature Optional

Default currency Mandatory

Time zone Mandatory

Preferred language Mandatory

## 3.4 Business Profile Management

-   Edit business details.

-   Upload or replace logo.

-   Configure contact information.

-   Configure tax details.

-   Set default currency.

-   Configure document numbering.

-   Configure default payment instructions.

-   Save digital signature.

-   Configure document terms and conditions.

Users can manage business profiles according to their subscription plan.

# 4. Service Catalogue and Templates

## 4.1 Objective

Provide a searchable global service catalogue that helps users select
common services when creating quotations, jobs, and invoices.

## 4.2 Catalogue Structure

Industry → Service Category → Specific Service

Examples:

-   Home Services: Plumbing, Electrical, HVAC, Appliance Repair.

-   Equipment Maintenance: Water Purifier, Air Conditioner, Washing
    Machine, Refrigerator.

-   Automotive: Vehicle Maintenance, Battery Replacement, General
    Repair.

The initial catalogue should include the prepared starter collection of
approximately 1,560 service/job types across 78 categories.

## 4.3 Service Template Fields

-   Service name.

-   Industry.

-   Service category.

-   Description.

-   Default price.

-   Unit of measurement.

-   Estimated duration.

-   Applicable tax.

-   Recommended next-service interval.

-   Internal notes.

-   Active/inactive status.

## 4.4 Catalogue Features

-   Search services.

-   Filter by industry and category.

-   Select an existing service.

-   Add a custom service.

-   Edit saved templates.

-   Deactivate unused templates.

-   Delete unused templates.

-   Configure default service prices.

-   Configure recommended maintenance intervals.

Users must be able to modify prices and descriptions when creating
individual documents.

Changes to service templates must never silently modify previously
issued documents.

# 5. Customer Management

## 5.1 Core Principle

Every customer-related activity must be connected to one central
customer record.

The customer profile must act as the central location for viewing all
customer-related documents, services, payments, equipment, and follow-up
activities.

## 5.2 Customer Registration Fields

Field Requirement

Customer name Mandatory

Company name Optional

Email address Optional

Mobile number Optional

Country code Optional

Billing address Optional

Service address Optional

Internal notes Optional

## 5.3 Customer Management Features

-   Add customer.

-   Edit customer.

-   Search and filter customers.

-   View customer details.

-   Deactivate customer.

-   Export customer information.

-   Detect possible duplicate customers.

-   Merge duplicate customer records through a controlled process.

Merging must preserve historical records and document references.

## 5.4 Central Customer Profile

Each customer should have a consolidated profile containing:

Customer Overview - Customer details.

-   Contact information.

-   Billing and service addresses.

-   Customer creation date.

-   Total quotations.

-   Approved quotations.

-   Total invoices.

-   Total invoiced amount.

-   Amount received.

-   Outstanding balance.

-   Total completed services.

-   Upcoming service dates.

Customer Documents - Quotations and revisions.

-   Invoices.

-   Payment receipts.

-   Service reports.

-   Attachments.

Customer Service History - Completed services.

-   Service dates.

-   Work performed.

-   Equipment serviced.

-   Technician details.

-   Recommendations.

-   Photos and attachments.

Equipment and Warranty - Registered equipment.

-   Brand and model.

-   Serial number.

-   Installation date.

-   Warranty expiry.

-   Service history.

-   Recommended next-service date.

Re-service Management - Upcoming reminders.

-   Past reminders.

-   Reminder emails.

-   Contact history.

-   Follow-up status.

-   Repeat-service bookings.

Activity Timeline Display a chronological timeline of important customer
activities.

## 5.5 Historical Data Protection

Customer contact information may change over time.

Previously issued documents must preserve the original customer
information used when they were created or issued.

Updating the customer profile must not silently modify historical
quotations, invoices, or service reports.

## 5.6 Employee-Owned Customers -- Max Plan

For Max subscribers, customer records must support employee ownership
and assignment.

When an employee creates a customer, the system should record:

-   Business ID.

-   Customer ID.

-   Created by employee ID.

-   Assigned employee ID.

-   Creation date.

-   Last updated by.

-   Customer status.

The company administrator must be able to:

-   View all customers across the business.

-   Filter customers by employee.

-   View customers created by a particular employee.

-   View customers currently assigned to an employee.

-   Reassign customers to another employee.

-   View the customer's complete history.

-   View related quotations, jobs, reports, invoices, payments, and
    reminders.

Employees should be able to access their own assigned customers and
associated records according to their permissions.

The business administrator may configure whether employees can view only
their assigned customers or all business customers.

Customer ownership and assignment must be separate concepts. Reassigning
a customer must not erase the original creator or historical activity.

# 6. Quotation Management

## 6.1 Objective

Allow service providers to prepare professional quotations and share
them with customers for review and approval.

## 6.2 Create Quotation

The quotation should contain:

-   Business information.

-   Business logo.

-   Customer information.

-   Quotation number.

-   Quotation date.

-   Validity date.

-   Estimated service date.

-   Service description.

-   Multiple service line items.

-   Quantity.

-   Unit price.

-   Discount.

-   Tax.

-   Subtotal.

-   Grand total.

-   Terms and conditions.

-   Notes.

-   Digital signature.

## 6.3 Quotation Features

-   Create quotation.

-   Save quotation as draft.

-   Edit draft quotation.

-   Add multiple service items.

-   Add custom service descriptions.

-   Apply discounts.

-   Configure taxes.

-   Preview PDF.

-   Download PDF.

-   Email quotation.

-   Share secure quotation link.

-   Duplicate quotation.

-   Revise quotation.

-   Track quotation status.

## 6.4 Quotation Statuses

-   Draft.

-   Sent.

-   Viewed.

-   Approved.

-   Rejected.

-   Revision Requested.

-   Expired.

-   Converted.

## 6.5 Customer Quotation Portal

Customers should access quotations through secure links without
requiring a ServiBrief account.

They can:

-   View and download quotations.

-   Approve quotations.

-   Reject quotations.

-   Request changes.

-   Provide comments.

-   Optionally provide an acceptance signature.

The system must record the quotation version, status, timestamp,
customer identity or verification method, comments, and optional
signature.

## 6.6 Quotation Version Management

Once a quotation has been sent, changes must be managed through
revisions.

The system must preserve previous versions, maintain version history,
record changes, and preserve the exact version approved by the customer.

## 6.7 Quotation-to-Invoice Conversion

An approved quotation may be converted into a separate invoice.

Transfer:

-   Customer details.

-   Accepted services.

-   Quantities.

-   Prices.

-   Discounts.

-   Tax configuration.

-   Relevant terms.

The new invoice must have its own identifier and lifecycle. Changes to
the invoice must not modify the approved quotation.

Quotation approval does not automatically mean that a job is completed
or payment has been received.

## 6.8 Employee Quotation Management -- Max Plan

-   Employees can create quotations for customers assigned to them,
    subject to permissions.

-   Every quotation must record its creator and responsible employee.

-   Administrators can view all business quotations.

-   Administrators can filter quotations by employee.

-   Administrators can view quotation values, statuses, approval rates,
    and conversion history.

-   Administrators can reassign quotation responsibility where
    necessary.

-   Employee access to quotations created by other employees must follow
    configured permissions.

# 7. Services and Job Management

## 7.1 Objective

Provide a simple way to manage scheduled and completed service
activities.

## 7.2 Job Creation

A job can be created from:

# 1. An approved quotation.

# 2. A customer profile.

# 3. The job module directly.

## 7.3 Job Information

-   Job reference number.

-   Customer.

-   Service location.

-   Selected service.

-   Description.

-   Scheduled date.

-   Assigned technician.

-   Equipment information.

-   Customer instructions.

-   Internal notes.

-   Source quotation, if applicable.

## 7.4 Job Statuses

-   Draft.

-   Scheduled.

-   Assigned.

-   In Progress.

-   Completed.

-   Cancelled.

-   On Hold.

## 7.5 Service Execution Details

Technicians can record:

-   Work performed.

-   Issues identified.

-   Diagnosis or findings.

-   Parts replaced.

-   Materials used.

-   Measurements or test readings.

-   Additional work.

-   Recommendations.

-   Customer instructions.

-   Additional charges.

## 7.6 Photo Attachments

Allow multiple photos grouped by:

-   Before Service.

-   During Service.

-   After Service.

-   Equipment Condition.

-   Defects or Damage.

-   Other Attachments.

## 7.7 Employee Job Management -- Max Plan

The administrator should be able to:

-   Create jobs.

-   Assign jobs to employees.

-   Reassign jobs.

-   View all business jobs.

-   Filter jobs by employee.

-   View scheduled, in-progress, completed, and cancelled jobs.

-   View job details and related customer records.

-   Monitor employee job activity.

Employees should be able to:

-   View assigned jobs.

-   Update permitted job statuses.

-   Record work performed.

-   Upload service photos.

-   Complete service reports.

-   Update relevant customer service history.

Employee actions must be recorded in the activity and audit history.

# 8. Service Report Management

## 8.1 Objective

Allow service providers to create professional reports documenting work
performed, findings, and recommendations.

## 8.2 Independent Document Requirement

A service report must be an independent document with its own database
record, report number, creation date, status, version history, PDF,
customer reference, and optional job reference.

A service report must be creatable without an invoice or quotation.

## 8.3 Service Report Fields

-   Service report number.

-   Business details.

-   Customer details.

-   Job reference, if applicable.

-   Service date.

-   Equipment information.

-   Service performed.

-   Work completed.

-   Inspection findings.

-   Parts replaced.

-   Measurements and test results, where supplied.

-   Recommendations.

-   Photos.

-   Technician name.

-   Technician signature.

-   Optional customer acknowledgement.

-   Recommended next-service date.

## 8.4 Service Report Features

-   Create report.

-   Edit draft report.

-   Add service details.

-   Attach photos.

-   Preview report.

-   Generate PDF.

-   Download report.

-   Email report.

-   Share secure link.

-   View historical reports.

Issued reports must not be silently overwritten.

## 8.5 Customer Acknowledgement

Customer acknowledgement may confirm service completion, equipment
handover, or inspection completion. It must remain separate from
acceptance of invoice terms or payment obligations.

## 8.6 Future AI Voice-to-Report

Future support may convert technician voice notes into structured
reports.

AI must preserve the original meaning, highlight missing information,
and require review. It must never invent readings, parts, diagnoses, or
completed work.

## 8.7 Employee Service Reports -- Max Plan

-   Employees can create reports for assigned jobs and customers.

-   Reports must record the employee who created them.

-   Administrators can view all business reports.

-   Administrators can filter reports by employee, customer, date, and
    status.

-   Administrators can review employee-submitted reports.

-   Optional approval workflows may be enabled by the administrator.

-   Issued reports must retain their history even if an employee leaves
    the business.

# 9. Invoice Management

## 9.1 Objective

Allow users to create professional invoices independently or from
approved quotations.

## 9.2 Invoice Creation Methods

Method 1 -- Convert Approved Quotation

Convert an approved quotation into a separate invoice.

Method 2 -- Direct Invoice

Create an invoice directly for a customer without requiring a quotation.

## 9.3 Invoice Fields

-   Invoice number.

-   Invoice date.

-   Due date.

-   Business information.

-   Customer information.

-   Service descriptions.

-   Multiple line items.

-   Quantity.

-   Unit price.

-   Discount.

-   Tax.

-   Subtotal.

-   Total amount.

-   Payment instructions.

-   Bank details.

-   Payment terms.

-   Notes.

-   Digital signature.

-   Optional service report reference.

-   Optional job reference.

-   Optional source quotation reference.

## 9.4 Invoice Features

-   Create invoice.

-   Save draft.

-   Edit draft.

-   Configure invoice numbering.

-   Generate PDF.

-   Preview invoice.

-   Download invoice.

-   Email invoice.

-   Share secure invoice link.

-   Record payment.

-   Track outstanding balance.

-   Track overdue invoices.

-   Send payment reminders.

## 9.5 Invoice Statuses

-   Draft.

-   Pending.

-   Partially Paid.

-   Paid.

-   Overdue.

-   Cancelled.

## 9.6 Invoice Numbering

Allow configurable prefixes and sequential numbering, such as
INV-000001.

Numbering must be unique within the relevant business scope and safe
under concurrent usage.

## 9.7 Issued Invoice Protection

Issued invoices must not be silently overwritten. Corrections should use
controlled revisions, cancellation, or applicable credit-note processes.

## 9.8 Employee Invoice Management -- Max Plan

-   Employees can create invoices for assigned customers, subject to
    permissions.

-   Administrators can view all invoices.

-   Administrators can filter invoices by employee.

-   Administrators can view invoiced amounts, payment statuses, and
    outstanding balances.

-   Administrators can control whether employees can issue invoices
    directly or require approval.

-   All invoice creation and modification activity must record the
    responsible user.

# 10. Payment Management

## 10.1 Objective

Allow service providers to record payments and monitor outstanding
invoice balances.

The initial release should support manual payment recording.

## 10.2 Payment Information

-   Invoice reference.

-   Customer.

-   Payment amount.

-   Payment date.

-   Payment method.

-   Transaction reference.

-   Notes.

-   Received by.

## 10.3 Supported Payment Methods

-   Cash.

-   Bank Transfer.

-   UPI.

-   Card.

-   Cheque.

-   Other.

## 10.4 Payment Features

-   Record full payment.

-   Record partial payment.

-   Record multiple payments against an invoice.

-   Allocate payments to invoices.

-   View payment history.

-   Calculate outstanding balance.

-   Generate payment receipt.

-   Email paid invoice or receipt.

## 10.5 Payment Calculation

Outstanding amount must be calculated from the invoice total minus valid
allocated payments and applicable adjustments.

The application must not mark an invoice as paid unless the outstanding
amount has been satisfied.

## 10.6 Future Online Payment Integration

Online payment gateway integration may be introduced later.

## 10.7 Employee Payment Visibility -- Max Plan

-   Employees may record payments according to permissions.

-   Administrators can view all payments across the business.

-   Administrators can filter payments by employee, customer, invoice,
    and date.

-   Payment records must identify who recorded the payment.

-   Administrators may restrict employees from editing or deleting
    recorded payment entries.

-   Corrections must be handled through auditable adjustments.

# 11. Custom Branding and Document Templates

## 11.1 Objective

Allow users to generate professional documents carrying their business
identity.

## 11.2 Branding Features

-   Upload business logo.

-   Configure primary and secondary brand colors.

-   Configure business details.

-   Configure footer.

-   Configure terms and conditions.

-   Configure payment instructions.

-   Add digital signature.

-   Configure document layout.

## 11.3 Supported Documents

Separate templates for:

-   Quotations.

-   Invoices.

-   Service Reports.

## 11.4 Document Branding

Support logo positioning, brand colors, contact details, numbering,
signatures, footer text, payment instructions, and customer information.

Changes to templates must not alter previously issued PDFs or historical
document snapshots.

# 12. Equipment and Warranty Management

## 12.1 Objective

Maintain records of equipment serviced for each customer.

## 12.2 Equipment Information

-   Equipment name.

-   Equipment category.

-   Brand.

-   Model.

-   Serial number.

-   Installation date.

-   Warranty start date.

-   Warranty expiry date.

-   Last service date.

-   Recommended next-service date.

-   Maintenance notes.

-   Customer reference.

## 12.3 Equipment Features

-   Register equipment against a customer.

-   Edit equipment information.

-   View equipment details.

-   View service history.

-   View related reports.

-   View warranty information.

-   Attach equipment photos.

-   Record repairs.

-   Record replacements.

-   Record inspections.

-   Schedule next service.

Equipment records must remain connected to the relevant customer and
service history.

# 13. Re-service Reminder Management

## 13.1 Product Differentiator

Re-service management is a core feature of ServiBrief.

The platform should help service providers generate repeat business by
reminding customers when previously serviced equipment or services may
need attention again.

It must integrate with customer profiles, equipment records, completed
services, recurring plans, jobs, quotations, and service history.

## 13.2 Creating a Re-service Reminder

After completing a service, the user should be able to enter:

-   Customer.

-   Equipment, if applicable.

-   Service performed.

-   Previous service date.

-   Recommended next-service date.

-   Reminder interval.

-   Internal notes.

-   Reminder preferences.

Example:

A water purifier is serviced on 22 November 2026. The technician
recommends the next service after six months. The next recommended
service date becomes 22 May 2027.

Intervals must be configurable and based on the relevant service or
manufacturer recommendations.

## 13.3 Reminder Scheduling

Pro users should be able to configure reminder stages such as:

-   30 days before.

-   15 days before.

-   7 days before.

-   On the due date.

-   Optional overdue follow-up.

## 13.4 Reminder Dashboard

Display:

-   Upcoming reminders.

-   Due today.

-   Overdue reminders.

-   Reminders contacted.

-   Customers interested.

-   Customers not interested.

-   Service scheduled.

-   Service completed.

-   Rescheduled reminders.

-   Failed email deliveries.

## 13.5 Reminder Actions

-   View reminder details.

-   Send customer email manually.

-   Schedule an email.

-   Edit reminder date.

-   Mark customer as contacted.

-   Record customer response.

-   Create quotation.

-   Create job.

-   Schedule service.

-   Mark as completed.

-   Mark as not interested.

-   Reschedule reminder.

The system must not automatically assume customer acceptance or booking.

## 13.6 Customer Reminder Email

Subject: Your \[Service/Equipment\] Service Is Due

Hello \[Customer Name\],

Our records show that your \[Service/Equipment\] was last serviced on
\[Previous Service Date\].

The next recommended service is due on \[Recommended Service Date\].

Please contact us if you would like to schedule your next service.

Regards,

\[Business Name\]

\[Contact Information\]

The email should be editable before sending.

## 13.7 Reminder Statuses

-   Pending.

-   Scheduled.

-   Sent.

-   Delivery Failed.

-   Contacted.

-   Interested.

-   Quote Requested.

-   Quote Sent.

-   Service Scheduled.

-   Completed.

-   Not Interested.

-   Rescheduled.

## 13.8 Reminder History

Maintain scheduled date, actual send date, email content, delivery
status where available, failure reason, customer response, follow-up
actions, and related quotation, job, or service references.

## 13.9 Subscription-Based Reminder Capabilities

Free

-   Manual next-service date entry.

-   No manual customer reminder email.

-   No automated customer reminders.

Starter

-   Manual re-service tracking.

-   Manual customer reminder emails.

-   Basic reminder history.

-   No automated scheduled reminders.

Pro

-   Automated customer re-service notifications.

-   Configurable reminder schedules.

-   Email notifications and follow-up tracking.

-   Bulk customer reminder emails.

-   Advanced reminder history.

-   Recurring maintenance schedules.

Max

-   All Pro reminder features.

-   Employee-level reminder ownership.

-   Administrator visibility across all employee reminders.

-   Employee-wise reminder performance.

-   Centralized company reminder dashboard.

-   Employee assignment and reassignment of follow-ups.

## 13.10 Reminder Analytics

Display:

-   Reminders scheduled.

-   Reminders sent.

-   Delivery failures.

-   Customers contacted.

-   Customers interested.

-   Quotations generated from reminders.

-   Repeat services booked.

-   Repeat services completed.

-   Revenue generated through repeat services.

For Max, provide employee-wise and company-wide metrics.

## 13.11 Customer Communication Preferences

Support customer communication preferences and appropriate consent
management.

Where required, provide unsubscribe or opt-out functionality.

Service reminders must not be used as unrestricted marketing
communications.

## 13.12 Preventing Duplicate Reminders

Reminder scheduling must be idempotent and prevent duplicate reminder
creation and duplicate emails.

Recurring maintenance plans should not create unnecessary duplicate
reminders for the same service event.

# 14. Recurring Service Plans

## 14.1 Objective

Allow businesses to create ongoing maintenance agreements for customers.

Recurring service plans are separate from ServiBrief software
subscriptions.

## 14.2 Plan Configuration

-   Plan name.

-   Description.

-   Customer.

-   Included services.

-   Number of included visits.

-   Service frequency.

-   Plan duration.

-   Start date.

-   End date.

-   Renewal preference.

-   Plan price.

-   Discount.

-   Additional service charges.

-   Terms and conditions.

-   Notes.

## 14.3 Plan Features

-   Create maintenance plan.

-   Share plan with customer.

-   Record customer acceptance.

-   Activate plan.

-   Generate scheduled service events.

-   View upcoming visits.

-   Track completed visits.

-   Record additional services.

-   Generate service reports.

-   Create invoices.

-   Track payments.

-   Renew plans.

-   Cancel plans.

-   View plan history.

## 14.4 Recurring Service Workflow

Customer → Plan Created → Customer Acceptance → Plan Activated → Service
Scheduled → Reminder → Visit Completed → Service Report →
Invoice/Payment → Next Scheduled Visit.

## 14.5 Important Distinctions

The system must distinguish between:

-   Recommended next-service date.

-   Contractually included service visit.

-   Paid service appointment.

-   Additional service requested by the customer.

-   Completed service.

# 15. Customer Portal

## 15.1 Objective

Allow customers to interact with their documents without requiring a
ServiBrief account.

## 15.2 Portal Features

Customers should be able to:

-   View and download quotations.

-   Approve quotations.

-   Reject quotations.

-   Request quotation revisions.

-   View and download invoices.

-   View invoice payment status.

-   View service reports shared with them.

-   View service photos shared with them.

-   View active maintenance plans.

-   View relevant scheduled service details.

## 15.3 Security

Customer access must use secure, revocable links with unique tokens,
expiry, optional verification, restricted document access, and access
audit history.

Customers must never be able to access other customers' records.

# 16. Notifications and Email Management

## 16.1 Transactional Emails

-   Email verification.

-   Password reset.

-   Quotation sent to customer.

-   Quotation approved notification.

-   Quotation rejected notification.

-   Quotation revision notification.

-   Invoice sent to customer.

-   Payment confirmation.

-   Payment receipt.

-   Upcoming service notification to business.

-   Customer re-service reminder.

-   Service appointment notification, where enabled.

-   Maintenance plan renewal notification.

-   Employee account invitation.

-   Employee account activation.

-   Employee password reset.

-   Employee account suspension or removal notification, where
    appropriate.

## 16.2 Email Management

-   Reusable email templates.

-   Business-specific email branding.

-   Editable email content.

-   Delivery tracking where supported.

-   Failed email tracking.

-   Retry handling.

-   Email history.

-   Customer communication preferences.

## 16.3 Future Channels

Future versions may support WhatsApp Business Platform, SMS, and
additional notification channels, subject to provider costs, platform
policies, and customer consent.

# 17. Dashboard and Analytics

## 17.1 Dashboard Objective

Provide an overview of daily service and financial activities.

## 17.2 Standard Dashboard Metrics

Quotations - Total quotations.

-   Draft quotations.

-   Sent quotations.

-   Approved quotations.

-   Rejected quotations.

-   Quotation conversion rate.

Invoices - Total invoices.

-   Total invoiced amount.

-   Amount received.

-   Outstanding balance.

-   Overdue invoices.

Customers - Total customers.

-   New customers.

-   Active customers.

-   Repeat customers.

Services - Scheduled jobs.

-   In-progress jobs.

-   Completed jobs.

-   Cancelled jobs.

Re-service - Upcoming reminders.

-   Reminders due today.

-   Overdue reminders.

-   Reminders sent.

-   Repeat services booked.

Recurring Plans - Active plans.

-   Upcoming visits.

-   Plans approaching renewal.

-   Completed visits.

## 17.3 Max Company Dashboard

Max subscribers should receive an additional company-level dashboard.

Employee Overview - Total employees.

-   Active employee accounts.

-   Suspended employee accounts.

-   Employees with assigned customers.

-   Employees with assigned jobs.

Customer Overview - Total business customers.

-   Customers by employee.

-   Unassigned customers.

-   New customers by employee.

-   Repeat customers by employee.

Quotation Overview - Quotations by employee.

-   Approved quotations by employee.

-   Rejected quotations by employee.

-   Quotation conversion rate by employee.

-   Total quotation value by employee.

Job Overview - Jobs assigned by employee.

-   Jobs in progress.

-   Completed jobs.

-   Overdue or delayed jobs.

-   Cancelled jobs.

Financial Overview - Invoices created by employee.

-   Total invoiced value.

-   Payments recorded.

-   Outstanding balances.

-   Collection performance.

Re-service Overview - Reminders due.

-   Reminders sent by employee.

-   Customer responses.

-   Repeat services booked.

-   Repeat-service revenue.

The administrator should be able to filter the dashboard by employee and
date range.

Employee performance metrics should be presented as operational
reporting, not as an assumption of employee productivity or quality
without suitable context.

## 17.4 Reports

-   Monthly invoice report.

-   Monthly revenue report.

-   Payment collection report.

-   Outstanding payment report.

-   Quotation conversion report.

-   Customer growth report.

-   Popular services report.

-   Repeat customer report.

-   Recurring service report.

-   Re-service reminder performance report.

Max additionally supports employee-wise reports and consolidated company
reports.

# 18. Subscription Management and Pricing

ServiBrief will offer four subscription plans.

The prices below are agreed initial pricing for Free, Starter, and Pro.
Max pricing is to be finalized before launch.

## 18.1 Free Plan

Price: \$0/month Feature Limit

Business profiles 1

Saved service templates 5

Customers 5

Invoices 5/month

Quotations 5/month

PDF generation Included

Customer history Basic

Manual payment tracking Included

Basic ServiBrief branding Included

Next-service date entry Manual

Manual customer reminder email Not included

Automated reminders Not included

Employee accounts Not included

## 18.2 Starter Plan

Price: \$9/month or ₹399/month Feature Availability

Business profiles 1

Saved service templates Unlimited

Customers Up to 500

Invoices 100/month

Quotations 100/month

Custom logo and branding Included

Customer history Included

Quotation approval Included

Quotation conversion Included

Photo attachments Included

Feature Availability

Service reports Included

Recurring service plans Included

Partial payment tracking Included

Email invoice delivery Included

Equipment and warranty records Included

Manual re-service tracking Included

Manual customer reminder emails Included

Basic reminder history Included

Automated scheduled reminders Not included

Employee accounts Not included

## 18.3 Pro Plan

Price: \$19/month or ₹799/month

Includes everything in Starter, plus: Feature Availability

Business profiles Unlimited

Customers Unlimited

Invoices Unlimited

Quotations Unlimited

Automated customer re-service notifications Included

Configurable reminder schedules Included

Email notifications and follow-up tracking Included

Bulk customer reminder emails Included

Advanced reminder history Included

Recurring maintenance schedules Included

Advanced customer history Included

Advanced reports and analytics Included

Custom branding across documents Included

Priority support Included

Employee accounts Not included

## 18.4 Max Plan

Recommended launch price: \$49/month or ₹1,999/month

Annual price: \$490/year or ₹19,990/year

Designed for growing and established service businesses that need
centralized employee, customer, job, document, and financial management.

The recommended launch allowance is 1 administrator account plus 5
employee accounts. The administrator account does not consume an
employee seat.

Includes everything in Pro, plus: Feature Availability

Business profiles Unlimited

Customers Unlimited

Invoices Unlimited

Quotations Unlimited

Administrator account 1 included

Employee accounts 5 included

Additional employee accounts ₹249 / \$6 per employee per month

Employee login credentials Individual accounts

Employee account invitation and activation Included

Feature Availability

Employee account activation/deactivation Included

Employee role and permissions Included

Default employee roles Manager, Technician/Employee, Accounts/Finance

Custom permission configuration Included

Assign customers to employees Included

Reassign customers Included

View all business customers Included

View employee-wise customers Included

View employee quotations Included

View employee jobs Included

View employee service reports Included

View employee invoices Included

View employee payments Included

Employee-wise reminders Included

Company-wide dashboard Included

Employee-wise analytics Included

Employee activity history and audit trail Included

Centralized company reporting Included

Employee and customer data export Included

All Pro features Included

Additional-seat rules - The administrator/owner account is included and
does not count as an employee seat.

-   Five employee accounts are included in the base Max subscription.

-   Additional employee seats are billed at ₹249 or \$6 per active
    employee per month.

-   Employee seats should be prorated when added or removed during a
    billing period, where supported by the billing provider.

-   Deactivating an employee releases the seat but does not delete the
    employee's historical records or audit history.

-   Only active employee accounts count toward the seat allowance.

-   Seat limits must be enforced by the backend.

-   The administrator must be able to see included, active, and
    available employee seats before inviting or activating another
    employee.

-   Do not silently deactivate employees when a subscription payment
    fails or a plan is downgraded; apply the documented subscription
    grace-period and access policy.

Max positioning Max is intended for service businesses with a small
office team and multiple field employees. It should provide the core
company-wide visibility and employee accountability of established
field-service platforms without enterprise-level pricing or a mandatory
sales-led onboarding process.

Businesses requiring more than 20 employee accounts can be offered a
separately negotiated volume plan in a future release. Do not make this
a dependency for the initial Max launch.

Max pricing rationale The recommended Max launch price is based on a
directional review of published field-service SaaS pricing. Jobber lists
team plans at substantially higher monthly prices as team size grows;
Housecall Pro lists team-oriented tiers with included users and paid
additional users; ServiceM8 offers paid tiers with unlimited users but
applies monthly job-volume limits; and Zoho FSM uses
appointment-volume-based pricing with higher user allowances. These
models are not directly equivalent, but they indicate that team
management, operational visibility, and workflow automation support a
higher price than a solo-business plan.

ServiBrief should enter below these established team-plan price points
to reduce adoption friction for small and growing service businesses.
Reassess the price after launch using conversion, support cost,
email/storage usage, active seats, and gross margin data.

Reference pricing pages (reviewed November 2026):

-   Jobber: https://www.getjobber.com/pricing/

-   Housecall Pro: https://www.housecallpro.com/pricing/

-   ServiceM8: https://www.servicem8.com/pricing

-   Zoho FSM: https://www.zoho.com/fsm/pricing.html

## 18.5 Annual Pricing

Plan Monthly Price Annual Price

Starter \$9 / ₹399 \$90 / ₹3,990

Pro \$19 / ₹799 \$190 / ₹7,990

Max \$49 / ₹1,999 \$490 / ₹19,990

Max additional employee seats: \$6 / ₹249 per active employee per month.
Annual billing for additional seats should receive the same annual
discount structure where supported.

Annual pricing represents proposed launch pricing for Starter and Pro.

## 18.6 Subscription Management Features

-   View current plan.

-   Upgrade subscription.

-   Downgrade subscription.

-   Cancel subscription.

-   View billing history.

-   View invoices.

-   View renewal date.

-   Manage payment method.

-   Receive subscription notifications.

-   Track feature usage.

-   View employee-seat usage for Max.

## 18.7 Subscription Enforcement

-   Limits must be enforced on the backend.

-   Upgrades should unlock features after successful payment
    confirmation.

-   Downgrades must never automatically delete existing data.

-   Existing over-limit data should remain accessible.

-   New record creation should be restricted where limits are exceeded.

-   Unlimited plans remain subject to reasonable fair-use and storage
    policies.

-   Usage counters should reset according to the billing period.

-   Max employee-account limits must be enforced when creating or
    activating employee accounts.

-   Max includes 5 active employee seats plus 1 administrator account;
    additional active employee seats are billed separately at the
    published seat rate.

-   Seat usage, available seats, and additional-seat charges must be
    visible to the administrator before account activation.

# 19. Employee and Company Management -- Max Plan

## 19.1 Objective

Allow larger service businesses to use ServiBrief through a central
administrator account and multiple employee accounts.

The company should not need to share one login among all employees.

Each employee must have an individual user ID and password.

## 19.2 Account Structure

The Max subscription should support the following hierarchy:

ServiBrief Platform

-   Company Business Account

-   Administrator Account

-   Employee Account 1

-   Employee Account 2

-   Employee Account 3

-   Additional Employee Accounts

All employees operate under the same business account and business
profile, subject to their assigned permissions.

Each employee has an individual login identity.

## 19.3 Administrator Account

The administrator is the primary owner or authorized manager of the
business account.

The administrator should be able to:

-   Create employee accounts.

-   Enter employee details.

-   Generate or invite employee login credentials.

-   Send employee invitations through email.

-   Activate employee accounts.

-   Deactivate employee accounts.

-   Suspend employee access.

-   Reset or initiate password resets.

-   Edit employee information.

-   Assign employee roles.

-   Configure employee permissions.

-   Assign customers to employees.

-   Reassign customers between employees.

-   View all business customers.

-   View customers created by each employee.

-   View all business quotations.

-   View all jobs.

-   View all service reports.

-   View all invoices.

-   View all payments.

-   View all re-service reminders.

-   View employee activity history.

-   View company-wide analytics.

-   Export permitted company reports.

The administrator must retain visibility of business records even when
an employee account is deactivated.

## 19.4 Employee Account Creation

The administrator should be able to create an employee account using:

-   Employee full name.

-   Employee email address.

-   Employee mobile number, optional.

-   Employee ID or staff reference, optional.

-   Assigned role.

-   Account status.

-   Assigned customers, optional.

-   Additional permissions.

The system should generate a secure invitation or account activation
process.

Preferred process:

# 1. Administrator enters employee details.

# 2. ServiBrief creates a pending employee account.

# 3. Employee receives an invitation email.

# 4. Employee verifies their email.

# 5. Employee sets their own password.

# 6. Employee activates their account.

# 7. Employee can log in using their individual credentials.

The administrator should not need to know or retain the employee's
permanent password.

If temporary credentials are supported, the employee must be required to
set a new password at first login.

## 19.5 Employee Dashboard

Employees should have their own dashboard showing information relevant
to their role and permissions.

Potential dashboard sections:

-   Assigned customers.

-   Recently created customers.

-   Assigned jobs.

-   Upcoming appointments.

-   Jobs in progress.

-   Completed jobs.

-   Quotations created.

-   Quotations awaiting approval.

-   Service reports.

-   Invoices.

-   Payment records, if permitted.

-   Upcoming re-service reminders.

The employee dashboard should not expose business-wide financial or
customer information unless the administrator grants permission.

## 19.6 Customer Ownership and Assignment

Customer records must support:

-   Business ownership.

-   Original creator.

-   Current assigned employee.

-   Assignment history.

-   Assignment date.

-   Last updated by.

Example:

An employee named Employee A creates a customer called ABC Services.

The customer is automatically assigned to Employee A unless the
administrator configures a different assignment rule.

The administrator can view the customer under:

-   All Customers.

-   Employee A's Customers.

The administrator can later reassign the customer to Employee B.

The customer remains part of the same business account. Reassignment
must not create a duplicate customer or break existing document
relationships.

## 19.7 Administrator Visibility

The administrator must have a company-wide view of records created by
all employees.

This includes:

-   Customers.

-   Quotations.

-   Jobs.

-   Service reports.

-   Invoices.

-   Payments.

-   Equipment.

-   Re-service reminders.

-   Recurring service plans.

-   Activity history.

The administrator must be able to filter records by:

-   Employee.

-   Customer.

-   Document type.

-   Status.

-   Creation date.

-   Service date.

-   Payment status.

## 19.8 Employee Permissions

Max should support role-based and permission-based access.

Suggested initial roles:

Administrator

-   Full access to the business account.

-   Employee management.

-   Customer management.

-   Business settings.

-   Subscription management.

-   Company-wide reporting.

Manager

-   View assigned team records.

-   Manage customers and jobs within the permitted scope.

-   Assign or reassign work if authorized.

-   View relevant reports.

-   No access to subscription ownership or sensitive account settings
    unless granted.

Technician / Employee

-   View assigned customers.

-   View assigned jobs.

-   Update job status.

-   Record work performed.

-   Upload photos.

-   Create service reports.

-   View permitted customer history.

-   Create quotations if authorized.

Accounts / Finance

-   View customers and invoices within assigned scope.

-   Create invoices.

-   Record payments.

-   View payment reports.

-   No access to employee administration unless separately granted.

The administrator should be able to configure permissions beyond these
default roles where appropriate.

## 19.9 Employee Access Rules

-   Employees must have individual authentication credentials.

-   Employees must not share one common business login.

-   Employees must only access records allowed by their permissions.

-   Employees must not access another employee's private records if
    restricted by the administrator.

-   The administrator must retain company-wide access.

-   Deactivated employees must immediately lose application access.

-   Employee deactivation must not delete their historical records.

-   Employee actions must be recorded against their individual user
    identity.

## 19.10 Employee Activity and Audit Trail

Maintain a record of important employee actions:

-   Login and logout events, subject to security and retention policies.

-   Customer creation and updates.

-   Customer assignment changes.

-   Quotation creation and revisions.

-   Quotation status changes.

-   Job assignment and status updates.

-   Service report creation and issue.

-   Invoice creation and updates.

-   Payment recording.

-   Reminder scheduling and sending.

-   Record deletion or cancellation, where permitted.

The administrator should be able to view relevant activity history.

Audit records must not be editable by ordinary employees.

## 19.11 Employee Removal and Historical Ownership

When an employee leaves the business:

-   Administrator can deactivate their account.

-   Their login access is revoked.

-   Their customer records remain with the business.

-   Their quotations, jobs, reports, invoices, and payments remain
    intact.

-   Administrator can reassign their customers and open jobs.

-   Original creator information must remain preserved.

-   New ownership must be recorded separately from historical ownership.

# 20. Main Application Navigation

## 20.1 Standard User Navigation

# 1. Dashboard.

# 2. Quotations.

# 3. Invoices.

# 4. Services & Jobs.

# 5. Recurring Services.

# 6. Customers.

# 7. Re-service Reminders.

# 8. Reports & Analytics.

# 9. Branding & Templates.

# 10. Settings.

## 20.2 Max Administrator Navigation

Max administrators should additionally see:

-   Employees.

-   Team Management.

-   Employee Activity.

-   Company Reports.

These sections should be visible only to users with the required
permissions.

## 20.3 Max Employee Navigation

Employees should see only the modules enabled by their permissions.

For example:

-   Dashboard.

-   My Customers.

-   My Jobs.

-   Quotations.

-   Service Reports.

-   Invoices, if authorized.

-   Re-service Reminders.

-   Profile and Settings.

The interface should remain simple and avoid displaying inaccessible
features as though they are available.

# 21. Administration Panel

ServiBrief should provide a separate internal platform administration
interface.

## 21.1 User and Business Management

-   View registered users.

-   View business profiles.

-   View account status.

-   Suspend or reactivate accounts according to policy.

-   View registration information.

-   View subscription status.

-   View employee-account usage for Max businesses.

## 21.2 Subscription Administration

-   View active subscriptions.

-   View cancelled subscriptions.

-   View expired subscriptions.

-   View subscription usage.

-   View payment status.

-   Manage plan configurations.

-   Configure Max employee-seat allowances.

## 21.3 Global Service Catalogue

-   Manage industries.

-   Manage categories.

-   Manage service types.

-   Add new catalogue entries.

-   Edit catalogue entries.

-   Deactivate catalogue entries.

## 21.4 Email Administration

-   Manage email templates.

-   Monitor email delivery.

-   View failed emails.

-   Retry eligible failed emails.

-   Monitor email usage.

## 21.5 Support Management

-   View support requests.

-   Track support status.

-   Respond to customer queries.

-   Maintain support history.

## 21.6 Platform Monitoring

-   Registered users.

-   Active subscriptions.

-   Monthly recurring revenue.

-   New registrations.

-   Platform usage.

-   Storage consumption.

-   Email usage.

-   Failed background jobs.

-   Application errors.

## 21.7 Administrative Security

Administrative access to customer data must be restricted,
permission-based, and audited.

# 22. Technical Architecture

## 22.1 Recommended Technology Stack

Layer Technology

Frontend React

Frontend Language TypeScript

UI Styling Tailwind CSS

Backend Java 21

Framework Spring Boot

Security Spring Security

API REST APIs

Database Microsoft SQL Server

File Storage S3-compatible object storage

PDF Generation Server-side HTML-to-PDF

Email Transactional email provider

Background Jobs Spring Scheduler initially

Hosting Managed cloud hosting

Version Control Git

Build Tool Maven or Gradle

## 22.2 Architecture Pattern

Use a modular monolith initially.

Do not introduce microservices unnecessarily.

Logical modules:

# 1. Account Management.

# 2. Business Profile Management.

# 3. Employee and Team Management.

# 4. Role and Permission Management.

# 5. Service Catalogue.

# 6. Customer Management.

# 7. Quotation Management.

# 8. Job Management.

# 9. Service Report Management.

# 10. Invoice Management.

# 11. Payment Management.

# 12. Equipment Management.

# 13. Re-service Reminder Management.

# 14. Recurring Service Management.

# 15. Subscription Management.

# 16. Notification Management.

# 17. Document Management.

# 18. Reporting and Analytics.

# 19. Administration.

# 20. Audit Management.

## 22.3 Database Design Principles

-   Relational database structures.

-   Unique identifiers.

-   Created and updated timestamps.

-   Foreign-key relationships.

-   Business-level tenant ownership.

-   Employee ownership and assignment references.

-   Appropriate indexes.

-   Document version records.

-   Audit records.

-   Historical document snapshots.

## 22.4 Multi-Tenant and Multi-User Architecture

ServiBrief must support multiple businesses using the same
application.

Every business-owned record must be associated with the relevant
business ID.

For Max, employee records must also be associated with the relevant user
ID and, where applicable, an assigned employee ID.

Recommended relationship:

Business → Users → Roles and Permissions → Customers → Business Records

Every business-owned record should maintain the appropriate references:

-   business_id

-   created_by_user_id

-   assigned_to_user_id, where applicable

-   updated_by_user_id, where applicable

The exact schema may vary, but the application must preserve equivalent
ownership and audit relationships.

Business ownership and employee assignment must remain separate.

The business administrator can view all business records, while
employees access only the records allowed by their permissions.

Tenant and employee-level authorization must be enforced in the backend
and database-access layer, not merely through frontend filtering.

## 22.5 Document Storage

Structured document information must be stored in Microsoft SQL Server.

Generated PDFs should be stored separately in object storage.

Store:

-   Original document data.

-   Document version.

-   PDF file reference.

-   Creation timestamp.

-   Issued timestamp.

-   Related customer.

-   Related business.

-   Creator user.

-   Optional assigned employee.

-   Optional job reference.

-   Optional source document reference.

## 22.6 Background Processing

Initially use Spring Scheduler for:

-   Scheduled reminders.

-   Recurring maintenance schedule generation.

-   Subscription renewal checks.

-   Email retries.

-   Overdue invoice checks.

-   Scheduled notification processing.

For higher scale, introduce a dedicated queue and worker architecture.

Scheduled processing must be idempotent and prevent duplicate execution.

## 22.7 PDF Generation

Generate PDFs on the backend using structured document data and HTML
templates.

Support consistent layouts, business branding, multiple pages, tables,
totals, logos, signatures, and attachments.

## 22.8 Email Architecture

Use a transactional email provider.

The backend should manage email templates, recipients, sending requests,
delivery identifiers, delivery status where available, failed messages,
and retry attempts.

# 23. Security Requirements

## 23.1 Authentication

-   Secure password hashing.

-   Email verification.

-   Password reset.

-   Individual employee authentication.

-   Session/token management.

-   Login protection.

-   Logout.

-   Account suspension.

-   Immediate employee access revocation when deactivated.

## 23.2 Authorization

-   Role-based access control.

-   Business-level access control.

-   Employee-level access control.

-   Tenant isolation.

-   Restricted administrative access.

-   Document-level access validation.

-   Customer-level access validation.

## 23.3 Data Protection

-   HTTPS.

-   Secure handling of passwords and tokens.

-   Encryption at rest where supported.

-   Secure file storage.

-   Restricted document access.

-   Secure customer portal links.

-   Audit logs.

## 23.4 Employee Security

-   Each employee must have an individual account.

-   Passwords must never be stored or displayed in plain text.

-   Administrators must not be able to view employee passwords.

-   Employee access must be revocable.

-   Role and permission changes must be auditable.

-   Employee sessions should be invalidated when access is revoked.

-   Employees must not be able to elevate their own permissions.

## 23.5 Data Management

-   Data export.

-   Account deletion process.

-   Customer data deletion or retention workflows.

-   Database backups.

-   Recovery procedures.

-   Document retention policies.

## 23.6 Privacy and Legal Considerations

Provide privacy policy, terms and conditions, subscription terms,
communication preferences, consent handling, and data export/deletion
processes.

Tax, invoice, employment, and privacy requirements vary by country.
ServiBrief must support configurable settings without claiming
universal legal compliance.

# 24. Reliability and Non-Functional Requirements

## 24.1 Performance

-   Responsive user interface.

-   Efficient customer and document search.

-   Paginated data lists.

-   Optimized PDF generation.

-   Background processing for scheduled activities.

-   Efficient image and file loading.

## 24.2 Reliability

-   Database backups.

-   Error logging.

-   Background-job monitoring.

-   Email failure handling.

-   Idempotent scheduled operations.

-   Recovery procedures.

## 24.3 Scalability

The architecture should allow future scaling of application instances,
database capacity, file storage, email processing, and background jobs.

## 24.4 Usability

-   Simple onboarding.

-   Minimal navigation.

-   Responsive desktop and mobile layouts.

-   Clear forms and validation.

-   Clear success and error messages.

-   Easy document creation.

-   Searchable dropdowns.

-   Consistent design system.

-   Role-specific dashboards.

## 24.5 Internationalization

Support international phone country codes, configurable currencies,
country-specific address formats where practical, time-zone-aware
scheduling, localized date and number formatting, and additional
languages in future releases.

Store timestamps consistently, preferably in UTC, and display them in
the relevant business or user time zone.

# 25. Suggested Database Entities

The following is the initial logical data model. Exact table design
should be finalized during technical design. Module Main Entities

Account User, Role, UserRole, VerificationToken

Business BusinessProfile, BusinessSettings

Employee Management BusinessUser, EmployeeProfile, EmployeeInvitation

Permissions Permission, RolePermission, UserPermission

Catalogue Industry, ServiceCategory, ServiceTemplate

Customer Customer, CustomerAddress, CustomerAssignment, CustomerActivity

Quotation Quotation, QuotationItem, QuotationVersion, QuotationApproval

Job Job, JobAssignment, JobActivity

Service Report ServiceReport, ServiceReportItem, ReportAttachment,
ReportVersion

Invoice Invoice, InvoiceItem, InvoiceVersion

Payment Payment, PaymentAllocation, PaymentReceipt

Equipment CustomerEquipment, EquipmentHistory, Warranty

Reminder ServiceReminder, ReminderSchedule, ReminderEvent

Recurring Services MaintenancePlan, PlanService, PlanVisit

Documents StoredDocument, DocumentVersion

Subscription Subscription, SubscriptionPlan, SubscriptionUsage,
BillingTransaction

Notification Notification, EmailTemplate, EmailDelivery

Administration AdminUser, SupportRequest

Audit AuditLog

Every business-owned record must include the appropriate business
ownership reference.

Records created or managed by employees must preserve the relevant user
references.

# 26. Critical Data and Workflow Design Principles

These principles are mandatory across the application and must guide
database design, API development, UI design, and future feature
additions.

## 26.1 Customer-Centric Record Management

Every quotation, job, service report, invoice, payment, equipment
record, and re-service reminder must be connected to the central
customer record.

The customer profile is the primary location for viewing
customer-related activity.

The system must provide:

-   One central customer profile per business.

-   Traceable links to all related records.

-   A consolidated activity timeline.

-   Historical document references.

-   Controlled duplicate detection and merging.

-   Customer-level reporting.

-   Employee assignment information for Max.

## 26.2 Independent Document Management

Quotations, service reports, and invoices must remain separate business
documents.

Each must have its own database record, unique document number,
lifecycle, status, creation and issue dates, version history, PDF
representation, customer reference, and optional job reference.

Their relationships must be maintained through references rather than
treating them as one combined document.

An approved quotation can generate a new invoice, but it must not alter
the approved quotation.

Issued documents must preserve historical data and support controlled
corrections.

Structured data in the database is the source of truth; PDFs are
document representations.

## 26.3 Integrated Re-service Management

Re-service management must be a core part of the customer lifecycle.

Every completed service should allow the service provider to record a
recommended next-service date against the relevant customer and
equipment, where applicable.

The reminder system must connect with customer records, equipment
records, completed services, service reports, recurring plans,
quotations, jobs, and future service history.

Max must provide company-wide and employee-level reminder visibility.

The system must never assume that a reminder equals customer acceptance
or a confirmed booking.

## 26.4 Company and Employee Traceability

For Max subscribers, all employee-created business records must remain
traceable to:

-   The business account.

-   The employee who originally created the record.

-   The employee currently responsible for the record, where applicable.

-   The user who last modified the record.

-   The relevant customer.

-   Related quotations, jobs, reports, invoices, payments, and
    reminders.

Reassigning a customer or job must not remove its historical creator
information.

Deactivating an employee must not delete business records or break
customer history.

## 26.5 Complete End-to-End Traceability

The platform should maintain the connected lifecycle:

Customer → Quotation → Approval → Job → Service Report → Invoice →
Payment → Customer History → Re-service Reminder → Repeat Business

For Max, this must additionally support:

Business Administrator → Employee → Assigned Customer → Employee
Activities → Company-Wide Visibility

The system must remain flexible and allow independent document creation
without forcing every workflow step.

# 27. Initial Development Roadmap

Development should be phased to keep the initial product achievable.

Phase 1 -- Foundation - Project setup.

-   Authentication.

-   Email verification.

-   User management.

-   Business profile.

-   Business settings.

-   Basic service catalogue.

-   Customer management.

-   Core navigation and dashboard.

Phase 2 -- Quotations - Quotation creation.

-   Multiple line items.

-   PDF generation.

-   Quotation email.

-   Secure customer quotation link.

-   Customer approval and rejection.

-   Quotation version history.

Phase 3 -- Invoices and Payments - Direct invoice creation.

-   Quotation-to-invoice conversion.

-   Invoice numbering.

-   PDF generation.

-   Invoice email.

-   Manual payment recording.

-   Partial payments.

-   Outstanding balance calculation.

-   Payment receipts.

Phase 4 -- Jobs and Service Reports - Job creation.

-   Job scheduling.

-   Job status management.

-   Service execution records.

-   Photo attachments.

-   Independent service reports.

-   Service report PDFs.

-   Customer acknowledgement.

Phase 5 -- Customer and Equipment History - Consolidated customer
profile.

-   Customer activity timeline.

-   Equipment records.

-   Warranty tracking.

-   Historical service records.

-   Document relationship views.

Phase 6 -- Re-service Management - Next-service date entry.

-   Re-service dashboard.

-   Manual reminders.

-   Customer reminder email.

-   Reminder history.

-   Reminder status tracking.

-   Starter and Pro subscription restrictions.

Phase 7 -- Recurring Services - Maintenance plan creation.

-   Customer acceptance.

-   Recurring visit schedules.

-   Visit tracking.

-   Plan history.

-   Related reports and invoices.

Phase 8 -- SaaS Subscription and Administration - Free, Starter, Pro,
and Max plans.

-   Subscription billing integration.

-   Usage enforcement.

-   Upgrade and downgrade.

-   Billing history.

-   Administration panel.

-   Support management.

-   Platform analytics.

Phase 9 -- Max Employee Management - Employee account creation.

-   Employee invitation and activation.

-   Individual employee login.

-   Employee roles and permissions.

-   Customer assignment.

-   Customer reassignment.

-   Employee dashboard.

-   Administrator company-wide dashboard.

-   Employee-wise reporting.

-   Employee activity audit.

-   Employee deactivation and record retention.

Phase 10 -- Automated Features - Scheduled customer reminders.

-   Configurable reminder intervals.

-   Bulk reminder emails.

-   Email delivery tracking.

-   Follow-up automation.

-   Advanced reminder analytics.

-   Recurring maintenance schedule automation.

Future Enhancements - AI voice-to-service-report generation.

-   Online payment gateway integration.

-   WhatsApp Business Platform integration.

-   SMS notifications.

-   Accounting integrations.

-   Advanced reporting.

-   Mobile application.

-   Additional language support.

# 28. MVP Scope and Product Priorities

Must Have - Registration and login.

-   Business profile.

-   Customer management.

-   Service catalogue.

-   Quotation creation.

-   Quotation PDF.

-   Secure quotation approval.

-   Independent invoice creation.

-   Quotation-to-invoice conversion.

-   Invoice PDF.

-   Manual payment tracking.

-   Service/job creation.

-   Independent service reports.

-   Photo attachments.

-   Central customer history.

-   Manual next-service date tracking.

-   Manual re-service reminder emails for Starter and Pro.

-   Basic subscription management.

Important Next Features - Equipment and warranty records.

-   Recurring maintenance plans.

-   Automated Pro reminders.

-   Advanced reminder history.

-   Advanced reporting.

-   Custom document templates.

-   Bulk reminder emails.

Max Plan Features - Company administrator account.

-   Individual employee accounts.

-   Employee invitation and activation.

-   Employee roles and permissions.

-   Customer assignment and reassignment.

-   Administrator access to all employee customers.

-   Employee-wise customer and activity views.

-   Company-wide quotations, jobs, reports, invoices, and payments.

-   Employee activity tracking.

-   Company-wide analytics.

Future Features - AI voice-to-report.

-   Online payments.

-   WhatsApp integration.

-   SMS integration.

-   Advanced automation.

-   Accounting integrations.

# 29. Product Success Metrics

SaaS Metrics - New user registrations.

-   Activated businesses.

-   Free-to-paid conversion.

-   Starter subscriptions.

-   Pro subscriptions.

-   Max subscriptions.

-   Monthly recurring revenue.

-   Annual recurring revenue.

-   Monthly churn.

-   Subscription upgrades.

-   Customer acquisition cost, when measurable.

Product Usage Metrics - Customers created.

-   Quotations generated.

-   Quotation approval rate.

-   Invoices generated.

-   Payments recorded.

-   Service reports generated.

-   Jobs completed.

-   Equipment records created.

-   Re-service reminders scheduled.

-   Re-service reminders sent.

-   Repeat services booked.

-   Recurring maintenance plans activated.

Max Business Metrics - Max businesses registered.

-   Active employee accounts.

-   Average employees per Max business.

-   Customers per employee.

-   Jobs per employee.

-   Quotations per employee.

-   Service reports per employee.

-   Invoices per employee.

-   Employee-wise repeat-service performance.

-   Company-wide customer retention.

Customer Value Metrics - Repeat-service conversion.

-   Revenue generated from repeat services.

-   Customer retention.

-   Time required to prepare documents.

-   Reduction in manual follow-up activity.

-   Payment collection performance.

# 30. Final Product Definition

ServiBrief is a global, self-service SaaS platform for independent
service professionals and service businesses of different sizes.

It simplifies the management of customers, quotations, jobs, service
reports, invoices, payments, equipment records, and repeat-service
opportunities.

The platform offers four subscription tiers:

-   Free: Basic service documentation and customer management.

-   Starter: Expanded documentation, customer management, and manual
    re-service reminders.

-   Pro: Advanced features, automation, and business-level reporting.

-   Max: \$49/month or ₹1,999/month; all Pro capabilities plus 1
    administrator account, 5 employee seats, optional paid additional
    seats, employee permissions, customer assignments, and company-wide
    visibility.

The product is built around five fundamental principles:

# 1. One central customer record: All customer-related documents, services, payments, equipment, and reminders must be connected

and traceable through the customer's profile.

# 2. Independent business documents: Quotations, service reports, and invoices must each have their own records, identifiers,

statuses, versions, and lifecycles while maintaining appropriate
relationships.

# 3. Integrated re-service management: Completed services should create opportunities for future customer engagement through

next-service dates, reminders, follow-ups, quotations, repeat bookings,
and service history.

# 4. Individual employee accountability: Max businesses must have separate employee login accounts, roles, permissions, customer

assignments, and activity histories.

# 5. Centralized company visibility: Max administrators must be able to view and manage all business customers and employee

activities from one company account without losing employee-level
ownership and history.

The complete business lifecycle should remain connected without forcing
users into unnecessary steps.

ServiBrief should be simple enough for an independent technician,
professional enough for a growing service business, and capable of
supporting larger companies with multiple employees.

Product positioning: Manage customers, employees, document every
service, get paid, and bring customers back --- all from one platform.

Core workflow: Customer → Quotation → Approval → Job → Service Report →
Invoice → Payment → Customer History → Re-service Reminder → Repeat
Business.

Max company workflow: Company Administrator → Employee Accounts →
Customer Assignment → Service Operations → Company-Wide Visibility and
Reporting.
