CREATE TABLE workshops (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    learning_outcomes TEXT,
    duration_days INT,
    workshop_mode VARCHAR(20) NOT NULL DEFAULT 'ONLINE',
    start_at DATETIME NULL,
    end_at DATETIME NULL,
    registration_deadline DATETIME NULL,
    venue VARCHAR(300),
    city VARCHAR(150),
    online_platform VARCHAR(200),
    instructor_name VARCHAR(150) NOT NULL,
    language VARCHAR(100),
    target_audience TEXT,
    prerequisites TEXT,
    fee_amount DECIMAL(10,2) NOT NULL DEFAULT 1499.00,
    capacity INT,
    cover_image_url VARCHAR(1000),
    published BOOLEAN NOT NULL DEFAULT FALSE,
    show_on_landing BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_workshops_published_landing_created (published, show_on_landing, created_at)
);

CREATE TABLE workshop_registrations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    workshop_id BIGINT NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(254) NOT NULL,
    mobile VARCHAR(30) NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    payment_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    payment_reference VARCHAR(80) NOT NULL UNIQUE,
    gateway_payment_link_id VARCHAR(100),
    checkout_url VARCHAR(1000),
    gateway_payment_id VARCHAR(100),
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_workshop_registration_workshop
        FOREIGN KEY (workshop_id) REFERENCES workshops(id),
    INDEX idx_workshop_registration_workshop (workshop_id),
    INDEX idx_workshop_registration_gateway_link (gateway_payment_link_id)
);

INSERT INTO system_settings (setting_key, setting_value, category)
VALUES ('workshopsEnabled', 'true', 'WORKSHOPS'),
       ('workshopPaymentsEnabled', 'false', 'WORKSHOPS')
ON DUPLICATE KEY UPDATE setting_key = VALUES(setting_key);
