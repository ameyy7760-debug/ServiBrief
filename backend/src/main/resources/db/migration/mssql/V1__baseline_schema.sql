CREATE TABLE businesses (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    name NVARCHAR(255) NOT NULL,
    email NVARCHAR(255) NOT NULL,
    phone NVARCHAR(255),
    address NVARCHAR(2000),
    country NVARCHAR(16) NOT NULL DEFAULT 'IN',
    currency NVARCHAR(16) NOT NULL DEFAULT 'INR',
    timezone NVARCHAR(100) NOT NULL DEFAULT 'Asia/Kolkata'
);

CREATE TABLE app_users (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    full_name NVARCHAR(255) NOT NULL,
    email NVARCHAR(255) NOT NULL,
    password_hash NVARCHAR(255) NOT NULL,
    [role] NVARCHAR(32) NOT NULL DEFAULT 'OWNER',
    active BIT NOT NULL DEFAULT 1,
    business_id BIGINT NOT NULL,
    CONSTRAINT uk_app_users_email UNIQUE (email),
    CONSTRAINT fk_app_users_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE customers (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    name NVARCHAR(255) NOT NULL, company_name NVARCHAR(255), email NVARCHAR(255),
    phone NVARCHAR(255), address NVARCHAR(2000), billing_address NVARCHAR(2000),
    service_address NVARCHAR(2000), status NVARCHAR(32), notes NVARCHAR(MAX),
    assigned_to NVARCHAR(255), re_service_date DATE,
    CONSTRAINT fk_customers_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE service_templates (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    name NVARCHAR(255) NOT NULL, industry NVARCHAR(255), category NVARCHAR(255),
    description NVARCHAR(3000), unit_price DECIMAL(19,2), unit NVARCHAR(64),
    estimated_duration NVARCHAR(255), next_service_interval NVARCHAR(255),
    active BIT NOT NULL DEFAULT 1, status NVARCHAR(32),
    CONSTRAINT fk_service_templates_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE quotations (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    [number] NVARCHAR(255), customer_id BIGINT NOT NULL, title NVARCHAR(255) NOT NULL,
    description NVARCHAR(5000), subtotal DECIMAL(19,2) NOT NULL, tax DECIMAL(19,2),
    total DECIMAL(19,2) NOT NULL, currency NVARCHAR(16), status NVARCHAR(32),
    issue_date DATE, valid_until DATE, converted_invoice_number NVARCHAR(255),
    converted_invoice_id BIGINT,
    CONSTRAINT uk_quotations_business_number UNIQUE (business_id, [number]),
    CONSTRAINT fk_quotations_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE quotation_items (
    quotation_id BIGINT NOT NULL, name NVARCHAR(255), description NVARCHAR(5000),
    quantity DECIMAL(19,3), unit_price DECIMAL(19,2),
    CONSTRAINT fk_quotation_items_quotation FOREIGN KEY (quotation_id) REFERENCES quotations(id) ON DELETE CASCADE
);

CREATE TABLE jobs (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    [number] NVARCHAR(255), customer_id BIGINT NOT NULL, quotation_id BIGINT,
    title NVARCHAR(255) NOT NULL, description NVARCHAR(MAX), status NVARCHAR(32),
    scheduled_at DATETIME2(6), assigned_to NVARCHAR(255), address NVARCHAR(2000),
    CONSTRAINT uk_jobs_business_number UNIQUE (business_id, [number]),
    CONSTRAINT fk_jobs_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE service_reports (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    [number] NVARCHAR(255), customer_id BIGINT NOT NULL, job_id BIGINT,
    title NVARCHAR(255) NOT NULL, findings NVARCHAR(5000), work_performed NVARCHAR(5000),
    status NVARCHAR(32), completed_at DATETIME2(6),
    CONSTRAINT uk_service_reports_business_number UNIQUE (business_id, [number]),
    CONSTRAINT fk_service_reports_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE invoices (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    [number] NVARCHAR(255), customer_id BIGINT NOT NULL, quotation_id BIGINT, job_id BIGINT,
    description NVARCHAR(3000), subtotal DECIMAL(19,2) NOT NULL, tax DECIMAL(19,2),
    total DECIMAL(19,2) NOT NULL, balance DECIMAL(19,2), currency NVARCHAR(16),
    status NVARCHAR(32), issue_date DATE, due_date DATE, re_service_date DATE,
    CONSTRAINT uk_invoices_business_number UNIQUE (business_id, [number]),
    CONSTRAINT fk_invoices_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE invoice_items (
    invoice_id BIGINT NOT NULL, name NVARCHAR(255), description NVARCHAR(5000),
    quantity DECIMAL(19,3), unit_price DECIMAL(19,2),
    CONSTRAINT fk_invoice_items_invoice FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE CASCADE
);

CREATE TABLE payments (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    invoice_id BIGINT NOT NULL, amount DECIMAL(19,2) NOT NULL, method NVARCHAR(64),
    reference NVARCHAR(255), paid_on DATE, notes NVARCHAR(MAX),
    CONSTRAINT fk_payments_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE equipment (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    customer_id BIGINT NOT NULL, name NVARCHAR(255) NOT NULL, make NVARCHAR(255),
    model NVARCHAR(255), serial_number NVARCHAR(255), installed_on DATE,
    warranty_until DATE, status NVARCHAR(32), notes NVARCHAR(MAX),
    CONSTRAINT fk_equipment_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE reminders (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    customer_id BIGINT NOT NULL, equipment_id BIGINT, title NVARCHAR(255) NOT NULL,
    due_date DATE NOT NULL, status NVARCHAR(32), channel NVARCHAR(64), notes NVARCHAR(MAX),
    auto_generated BIT NOT NULL DEFAULT 0, source_customer_id BIGINT,
    CONSTRAINT uk_reminders_business_source UNIQUE (business_id, source_customer_id),
    CONSTRAINT fk_reminders_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE reminder_notifications (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    reminder_id BIGINT NOT NULL, customer_id BIGINT NOT NULL, scheduled_for DATE NOT NULL,
    days_before INT NOT NULL, title NVARCHAR(255) NOT NULL, message NVARCHAR(3000),
    is_read BIT NOT NULL DEFAULT 0,
    CONSTRAINT uk_notifications_identity UNIQUE (business_id, reminder_id, days_before, scheduled_for),
    CONSTRAINT fk_notifications_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE recurring_plans (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    customer_id BIGINT NOT NULL, name NVARCHAR(255) NOT NULL, frequency NVARCHAR(64),
    start_date DATE NOT NULL, next_visit_date DATE, price DECIMAL(19,2),
    status NVARCHAR(32), notes NVARCHAR(MAX),
    CONSTRAINT fk_recurring_plans_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE team_members (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    full_name NVARCHAR(255) NOT NULL, email NVARCHAR(255) NOT NULL, [role] NVARCHAR(64),
    phone NVARCHAR(255), job_title NVARCHAR(255), department NVARCHAR(255),
    managed_customers INT, active BIT NOT NULL DEFAULT 1, app_user_id BIGINT,
    status NVARCHAR(32), permissions NVARCHAR(MAX),
    CONSTRAINT fk_team_members_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE subscription_plans (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    code NVARCHAR(64) NOT NULL, name NVARCHAR(255) NOT NULL,
    monthly_price DECIMAL(19,2), currency NVARCHAR(16), included_seats INT NOT NULL,
    features NVARCHAR(MAX), active BIT NOT NULL DEFAULT 1,
    CONSTRAINT fk_subscription_plans_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE subscriptions (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    plan_code NVARCHAR(64) NOT NULL, status NVARCHAR(32), billing_cycle NVARCHAR(64),
    started_on DATE, renews_on DATE, seats INT NOT NULL,
    CONSTRAINT fk_subscriptions_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE business_settings (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    business_name NVARCHAR(255) NOT NULL, owner_name NVARCHAR(255), email NVARCHAR(255) NOT NULL,
    mobile NVARCHAR(255), website NVARCHAR(500), tax_number NVARCHAR(255), address NVARCHAR(2000),
    currency NVARCHAR(16), quotation_prefix NVARCHAR(64), invoice_prefix NVARCHAR(64),
    next_quotation_number BIGINT, next_invoice_number BIGINT, validity_days INT,
    payment_instructions NVARCHAR(3000), reminder_notifications BIT NOT NULL DEFAULT 1,
    email_notifications BIT NOT NULL DEFAULT 1,
    CONSTRAINT fk_business_settings_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE activity_events (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    business_id BIGINT NOT NULL,
    created_by NVARCHAR(255), updated_by NVARCHAR(255),
    created_at DATETIMEOFFSET(6), updated_at DATETIMEOFFSET(6),
    employee_name NVARCHAR(255) NOT NULL, action NVARCHAR(255) NOT NULL,
    entity_type NVARCHAR(255), entity_id BIGINT, description NVARCHAR(3000),
    CONSTRAINT fk_activity_events_business FOREIGN KEY (business_id) REFERENCES businesses(id)
);

CREATE TABLE password_reset_tokens (
    id BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    token_hash NVARCHAR(64) NOT NULL, user_id BIGINT NOT NULL,
    expires_at DATETIMEOFFSET(6) NOT NULL, used_at DATETIMEOFFSET(6),
    created_at DATETIMEOFFSET(6) NOT NULL,
    CONSTRAINT uk_password_reset_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_password_reset_token_user FOREIGN KEY (user_id) REFERENCES app_users(id) ON DELETE CASCADE
);
CREATE INDEX idx_password_reset_user_active ON password_reset_tokens(user_id, used_at);

CREATE TABLE scheduler_locks (
    lock_name NVARCHAR(128) NOT NULL PRIMARY KEY,
    owner_id NVARCHAR(36),
    acquired_at DATETIMEOFFSET(6), expires_at DATETIMEOFFSET(6),
    last_started_at DATETIMEOFFSET(6), last_completed_at DATETIMEOFFSET(6),
    last_error NVARCHAR(1000)
);
INSERT INTO scheduler_locks(lock_name) VALUES ('reminder-notifications');

CREATE TABLE SPRING_SESSION (
    PRIMARY_ID CHAR(36) NOT NULL PRIMARY KEY,
    SESSION_ID CHAR(36) NOT NULL,
    CREATION_TIME BIGINT NOT NULL,
    LAST_ACCESS_TIME BIGINT NOT NULL,
    MAX_INACTIVE_INTERVAL INT NOT NULL,
    EXPIRY_TIME BIGINT NOT NULL,
    PRINCIPAL_NAME NVARCHAR(100)
);
CREATE UNIQUE INDEX SPRING_SESSION_IX1 ON SPRING_SESSION(SESSION_ID);
CREATE INDEX SPRING_SESSION_IX2 ON SPRING_SESSION(EXPIRY_TIME);
CREATE INDEX SPRING_SESSION_IX3 ON SPRING_SESSION(PRINCIPAL_NAME);

CREATE TABLE SPRING_SESSION_ATTRIBUTES (
    SESSION_PRIMARY_ID CHAR(36) NOT NULL,
    ATTRIBUTE_NAME NVARCHAR(200) NOT NULL,
    ATTRIBUTE_BYTES VARBINARY(MAX) NOT NULL,
    CONSTRAINT SPRING_SESSION_ATTRIBUTES_PK PRIMARY KEY (SESSION_PRIMARY_ID, ATTRIBUTE_NAME),
    CONSTRAINT SPRING_SESSION_ATTRIBUTES_FK FOREIGN KEY (SESSION_PRIMARY_ID)
        REFERENCES SPRING_SESSION(PRIMARY_ID) ON DELETE CASCADE
);
