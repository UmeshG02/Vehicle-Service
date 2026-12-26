-- AutoCare360 Initial Schema (MySQL 8 / InnoDB)
-- Normalized relational design with 25 core tables, foreign keys, unique constraints, and indexes.

-- 1. users
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    mobile_number VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    terms_accepted BOOLEAN NOT NULL DEFAULT FALSE,
    terms_accepted_at TIMESTAMP NULL,
    address VARCHAR(300) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role (role),
    INDEX idx_users_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. refresh_tokens
CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(128) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    revoked_at TIMESTAMP NULL,
    replaced_by_hash VARCHAR(128) NULL,
    device_info VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_refresh_tokens_user (user_id),
    INDEX idx_refresh_tokens_expires (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. mechanic_profiles
CREATE TABLE mechanic_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    employee_id VARCHAR(40) NOT NULL,
    specialization VARCHAR(50) NOT NULL,
    experience_years INT NOT NULL DEFAULT 0,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    max_active_jobs INT NOT NULL DEFAULT 4,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_mechanic_user UNIQUE (user_id),
    CONSTRAINT uk_mechanic_employee_id UNIQUE (employee_id),
    CONSTRAINT fk_mechanic_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX idx_mechanic_specialization (specialization),
    INDEX idx_mechanic_available (available)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. vehicles
CREATE TABLE vehicles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    registration_number VARCHAR(30) NOT NULL,
    vehicle_type VARCHAR(30) NOT NULL,
    manufacturer VARCHAR(80) NOT NULL,
    model VARCHAR(80) NOT NULL,
    manufacturing_year INT NOT NULL,
    fuel_type VARCHAR(25) NOT NULL,
    transmission_type VARCHAR(25) NOT NULL,
    color VARCHAR(40) NOT NULL,
    odometer_reading INT NOT NULL DEFAULT 0,
    vin VARCHAR(40) NULL,
    last_service_date DATE NULL,
    image_url VARCHAR(500) NULL,
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_vehicles_reg UNIQUE (registration_number),
    CONSTRAINT fk_vehicles_owner FOREIGN KEY (owner_id) REFERENCES users (id),
    INDEX idx_vehicles_owner (owner_id),
    INDEX idx_vehicles_archived (archived),
    INDEX idx_vehicles_type (vehicle_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. service_types
CREATE TABLE service_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    estimated_duration_minutes INT NOT NULL,
    base_price DECIMAL(12,2) NOT NULL,
    default_interval_days INT NOT NULL DEFAULT 180,
    default_interval_km INT NOT NULL DEFAULT 10000,
    tax_rate DECIMAL(5,2) NULL,
    recommended_specialization VARCHAR(50) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_service_types_name UNIQUE (name),
    INDEX idx_service_types_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. appointment_slots
CREATE TABLE appointment_slots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    slot_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    max_capacity INT NOT NULL DEFAULT 3,
    booked_count INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_slot_date_time UNIQUE (slot_date, start_time),
    INDEX idx_slot_date (slot_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. appointments
CREATE TABLE appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_reference VARCHAR(40) NOT NULL,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    service_type_id BIGINT NOT NULL,
    slot_id BIGINT NOT NULL,
    appointment_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    status VARCHAR(30) NOT NULL,
    issue_description VARCHAR(1000) NULL,
    additional_requirements VARCHAR(500) NULL,
    advisor_remarks VARCHAR(500) NULL,
    rejection_reason VARCHAR(500) NULL,
    checked_in_at TIMESTAMP NULL,
    check_in_mileage INT NULL,
    vehicle_condition VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_appointments_ref UNIQUE (booking_reference),
    CONSTRAINT fk_appointments_customer FOREIGN KEY (customer_id) REFERENCES users (id),
    CONSTRAINT fk_appointments_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT fk_appointments_service_type FOREIGN KEY (service_type_id) REFERENCES service_types (id),
    CONSTRAINT fk_appointments_slot FOREIGN KEY (slot_id) REFERENCES appointment_slots (id),
    INDEX idx_appointments_customer (customer_id),
    INDEX idx_appointments_vehicle (vehicle_id),
    INDEX idx_appointments_date (appointment_date),
    INDEX idx_appointments_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. service_requests
CREATE TABLE service_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_number VARCHAR(40) NOT NULL,
    appointment_id BIGINT NULL,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    service_type_id BIGINT NOT NULL,
    advisor_id BIGINT NULL,
    mechanic_id BIGINT NULL,
    status VARCHAR(40) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    current_mileage INT NOT NULL DEFAULT 0,
    customer_complaints VARCHAR(1000) NULL,
    inspection_findings VARCHAR(1000) NULL,
    estimated_completion_time TIMESTAMP NULL,
    estimated_labor_charges DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    estimated_parts_charges DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    estimated_total_cost DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    approval_status VARCHAR(30) NOT NULL DEFAULT 'NOT_REQUIRED',
    actual_start_time TIMESTAMP NULL,
    actual_completion_time TIMESTAMP NULL,
    delivered_at TIMESTAMP NULL,
    quality_check_passed BOOLEAN NULL,
    quality_check_notes VARCHAR(1000) NULL,
    quality_checked_by BIGINT NULL,
    quality_checked_at TIMESTAMP NULL,
    final_service_notes VARCHAR(1000) NULL,
    technical_findings VARCHAR(1000) NULL,
    next_service_date DATE NULL,
    next_service_odometer INT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_sr_number UNIQUE (request_number),
    CONSTRAINT uk_sr_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_sr_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id),
    CONSTRAINT fk_sr_customer FOREIGN KEY (customer_id) REFERENCES users (id),
    CONSTRAINT fk_sr_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT fk_sr_service_type FOREIGN KEY (service_type_id) REFERENCES service_types (id),
    CONSTRAINT fk_sr_advisor FOREIGN KEY (advisor_id) REFERENCES users (id),
    CONSTRAINT fk_sr_mechanic FOREIGN KEY (mechanic_id) REFERENCES users (id),
    CONSTRAINT fk_sr_qc_by FOREIGN KEY (quality_checked_by) REFERENCES users (id),
    INDEX idx_sr_customer (customer_id),
    INDEX idx_sr_vehicle (vehicle_id),
    INDEX idx_sr_mechanic (mechanic_id),
    INDEX idx_sr_advisor (advisor_id),
    INDEX idx_sr_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. job_cards
CREATE TABLE job_cards (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_card_number VARCHAR(40) NOT NULL,
    service_request_id BIGINT NOT NULL,
    required_repairs VARCHAR(1500) NULL,
    required_parts_notes VARCHAR(1000) NULL,
    checklist_summary VARCHAR(1000) NULL,
    vehicle_condition_notes VARCHAR(1000) NULL,
    qr_payload VARCHAR(200) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_job_card_number UNIQUE (job_card_number),
    CONSTRAINT uk_job_card_sr UNIQUE (service_request_id),
    CONSTRAINT fk_job_card_sr FOREIGN KEY (service_request_id) REFERENCES service_requests (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. service_estimates
CREATE TABLE service_estimates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_request_id BIGINT NOT NULL,
    revision_number INT NOT NULL,
    status VARCHAR(30) NOT NULL,
    labor_total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    parts_total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    additional_charges DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    tax_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    grand_total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    notes VARCHAR(1000) NULL,
    customer_remarks VARCHAR(500) NULL,
    created_by BIGINT NOT NULL,
    decided_by BIGINT NULL,
    decided_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_estimate_revision UNIQUE (service_request_id, revision_number),
    CONSTRAINT fk_estimate_sr FOREIGN KEY (service_request_id) REFERENCES service_requests (id) ON DELETE CASCADE,
    CONSTRAINT fk_estimate_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT fk_estimate_decided_by FOREIGN KEY (decided_by) REFERENCES users (id),
    INDEX idx_estimate_sr (service_request_id),
    INDEX idx_estimate_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. estimate_items
CREATE TABLE estimate_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    estimate_id BIGINT NOT NULL,
    item_type VARCHAR(20) NOT NULL,
    description VARCHAR(255) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    unit_price DECIMAL(12,2) NOT NULL,
    tax_rate DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    line_total DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_est_item_estimate FOREIGN KEY (estimate_id) REFERENCES service_estimates (id) ON DELETE CASCADE,
    INDEX idx_est_item_estimate (estimate_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. service_tasks
CREATE TABLE service_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_request_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(500) NULL,
    mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    completed_by BIGINT NULL,
    completed_at TIMESTAMP NULL,
    notes VARCHAR(500) NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_task_sr FOREIGN KEY (service_request_id) REFERENCES service_requests (id) ON DELETE CASCADE,
    CONSTRAINT fk_task_completed_by FOREIGN KEY (completed_by) REFERENCES users (id),
    INDEX idx_task_sr (service_request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. suppliers
CREATE TABLE suppliers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    contact_person VARCHAR(120) NULL,
    phone VARCHAR(30) NULL,
    email VARCHAR(160) NULL,
    address VARCHAR(300) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_suppliers_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. spare_parts
CREATE TABLE spare_parts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(60) NOT NULL,
    name VARCHAR(150) NOT NULL,
    category VARCHAR(60) NOT NULL,
    manufacturer VARCHAR(100) NULL,
    supplier_id BIGINT NULL,
    compatible_vehicle_types VARCHAR(255) NULL,
    purchase_price DECIMAL(12,2) NOT NULL,
    selling_price DECIMAL(12,2) NOT NULL,
    tax_rate DECIMAL(5,2) NULL,
    available_quantity INT NOT NULL DEFAULT 0,
    reserved_quantity INT NOT NULL DEFAULT 0,
    reorder_level INT NOT NULL DEFAULT 5,
    storage_location VARCHAR(80) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_spare_parts_sku UNIQUE (sku),
    CONSTRAINT fk_spare_parts_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id),
    INDEX idx_spare_parts_category (category),
    INDEX idx_spare_parts_active (active),
    INDEX idx_spare_parts_qty (available_quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. parts_usage
CREATE TABLE parts_usage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_request_id BIGINT NOT NULL,
    spare_part_id BIGINT NOT NULL,
    status VARCHAR(25) NOT NULL,
    quantity INT NOT NULL,
    returned_quantity INT NOT NULL DEFAULT 0,
    unit_price_snapshot DECIMAL(12,2) NOT NULL,
    tax_rate_snapshot DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    idempotency_key VARCHAR(100) NULL,
    requested_by BIGINT NOT NULL,
    remarks VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_parts_usage_idem UNIQUE (idempotency_key),
    CONSTRAINT fk_parts_usage_sr FOREIGN KEY (service_request_id) REFERENCES service_requests (id) ON DELETE CASCADE,
    CONSTRAINT fk_parts_usage_part FOREIGN KEY (spare_part_id) REFERENCES spare_parts (id),
    CONSTRAINT fk_parts_usage_user FOREIGN KEY (requested_by) REFERENCES users (id),
    INDEX idx_parts_usage_sr (service_request_id),
    INDEX idx_parts_usage_part (spare_part_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. inventory_transactions
CREATE TABLE inventory_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    spare_part_id BIGINT NOT NULL,
    service_request_id BIGINT NULL,
    transaction_type VARCHAR(30) NOT NULL,
    quantity_delta INT NOT NULL,
    previous_available INT NOT NULL,
    new_available INT NOT NULL,
    previous_reserved INT NOT NULL,
    new_reserved INT NOT NULL,
    unit_price DECIMAL(12,2) NULL,
    reference_key VARCHAR(120) NULL,
    performed_by BIGINT NOT NULL,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_inv_tx_part FOREIGN KEY (spare_part_id) REFERENCES spare_parts (id),
    CONSTRAINT fk_inv_tx_sr FOREIGN KEY (service_request_id) REFERENCES service_requests (id),
    CONSTRAINT fk_inv_tx_user FOREIGN KEY (performed_by) REFERENCES users (id),
    INDEX idx_inv_tx_part (spare_part_id),
    INDEX idx_inv_tx_type (transaction_type),
    INDEX idx_inv_tx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 17. service_status_history
CREATE TABLE service_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_request_id BIGINT NOT NULL,
    previous_status VARCHAR(40) NULL,
    new_status VARCHAR(40) NOT NULL,
    updated_by BIGINT NOT NULL,
    remarks VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_status_hist_sr FOREIGN KEY (service_request_id) REFERENCES service_requests (id) ON DELETE CASCADE,
    CONSTRAINT fk_status_hist_user FOREIGN KEY (updated_by) REFERENCES users (id),
    INDEX idx_status_hist_sr (service_request_id),
    INDEX idx_status_hist_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 18. invoices
CREATE TABLE invoices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_number VARCHAR(40) NOT NULL,
    service_request_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    invoice_date DATE NOT NULL,
    finalized BOOLEAN NOT NULL DEFAULT TRUE,
    labor_charges DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    parts_charges DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    additional_charges DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    subtotal DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    tax_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    grand_total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    amount_paid DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    outstanding_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    payment_status VARCHAR(25) NOT NULL DEFAULT 'UNPAID',
    notes VARCHAR(500) NULL,
    service_center_name VARCHAR(150) NOT NULL,
    service_center_address VARCHAR(300) NOT NULL,
    service_center_phone VARCHAR(40) NOT NULL,
    service_center_tax_id VARCHAR(60) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_invoices_number UNIQUE (invoice_number),
    CONSTRAINT uk_invoices_sr UNIQUE (service_request_id),
    CONSTRAINT fk_invoices_sr FOREIGN KEY (service_request_id) REFERENCES service_requests (id),
    CONSTRAINT fk_invoices_customer FOREIGN KEY (customer_id) REFERENCES users (id),
    CONSTRAINT fk_invoices_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    INDEX idx_invoices_customer (customer_id),
    INDEX idx_invoices_status (payment_status),
    INDEX idx_invoices_date (invoice_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 19. invoice_items
CREATE TABLE invoice_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id BIGINT NOT NULL,
    item_type VARCHAR(25) NOT NULL,
    description VARCHAR(255) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    unit_price DECIMAL(12,2) NOT NULL,
    tax_rate DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    tax_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    line_total DECIMAL(12,2) NOT NULL,
    CONSTRAINT fk_inv_item_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id) ON DELETE CASCADE,
    INDEX idx_inv_item_invoice (invoice_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 20. payments
CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_reference VARCHAR(50) NOT NULL,
    invoice_id BIGINT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'COMPLETED',
    simulated BOOLEAN NOT NULL DEFAULT TRUE,
    idempotency_key VARCHAR(100) NULL,
    transaction_note VARCHAR(500) NULL,
    recorded_by BIGINT NOT NULL,
    paid_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_payments_ref UNIQUE (payment_reference),
    CONSTRAINT uk_payments_idem UNIQUE (idempotency_key),
    CONSTRAINT fk_payments_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id),
    CONSTRAINT fk_payments_user FOREIGN KEY (recorded_by) REFERENCES users (id),
    INDEX idx_payments_invoice (invoice_id),
    INDEX idx_payments_paid_at (paid_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 21. maintenance_reminders
CREATE TABLE maintenance_reminders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    service_type_id BIGINT NULL,
    reminder_type VARCHAR(80) NOT NULL,
    due_date DATE NOT NULL,
    due_odometer INT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'UPCOMING',
    source_service_request_id BIGINT NULL,
    notified_upcoming BOOLEAN NOT NULL DEFAULT FALSE,
    notified_due BOOLEAN NOT NULL DEFAULT FALSE,
    notified_overdue BOOLEAN NOT NULL DEFAULT FALSE,
    last_notified_at TIMESTAMP NULL,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_reminder_unique UNIQUE (vehicle_id, reminder_type, due_date),
    CONSTRAINT fk_reminder_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT fk_reminder_customer FOREIGN KEY (customer_id) REFERENCES users (id),
    CONSTRAINT fk_reminder_service_type FOREIGN KEY (service_type_id) REFERENCES service_types (id),
    CONSTRAINT fk_reminder_sr FOREIGN KEY (source_service_request_id) REFERENCES service_requests (id),
    INDEX idx_reminder_customer (customer_id),
    INDEX idx_reminder_status (status),
    INDEX idx_reminder_due_date (due_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 22. notifications
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(600) NOT NULL,
    entity_type VARCHAR(40) NULL,
    entity_id BIGINT NULL,
    link_url VARCHAR(255) NULL,
    read_flag BOOLEAN NOT NULL DEFAULT FALSE,
    read_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_notifications_user_read (user_id, read_flag),
    INDEX idx_notifications_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 23. feedback
CREATE TABLE feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_request_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    overall_rating INT NOT NULL,
    service_quality_rating INT NOT NULL,
    staff_behavior_rating INT NOT NULL,
    timeliness_rating INT NOT NULL,
    comments VARCHAR(1000) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_feedback_sr UNIQUE (service_request_id),
    CONSTRAINT fk_feedback_sr FOREIGN KEY (service_request_id) REFERENCES service_requests (id),
    CONSTRAINT fk_feedback_customer FOREIGN KEY (customer_id) REFERENCES users (id),
    INDEX idx_feedback_customer (customer_id),
    INDEX idx_feedback_rating (overall_rating)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 24. audit_logs
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_id BIGINT NULL,
    actor_email VARCHAR(160) NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id BIGINT NULL,
    details VARCHAR(1500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_audit_action (action),
    INDEX idx_audit_entity (entity_type, entity_id),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 25. system_settings
CREATE TABLE system_settings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    setting_key VARCHAR(100) NOT NULL,
    setting_value VARCHAR(500) NOT NULL,
    description VARCHAR(300) NULL,
    updated_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_settings_key UNIQUE (setting_key),
    CONSTRAINT fk_settings_updated_by FOREIGN KEY (updated_by) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
