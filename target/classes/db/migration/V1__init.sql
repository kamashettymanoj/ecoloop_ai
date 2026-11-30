-- =====================================================================
-- EcoLoop AI — V1: initial schema
-- MySQL 8.0+ · managed by Flyway · never edit after execution
-- =====================================================================

-- ---------- users ----------
CREATE TABLE users (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(120)        NOT NULL,
    email           VARCHAR(255)        NOT NULL UNIQUE,
    password_hash   VARCHAR(100)        NOT NULL,
    phone           VARCHAR(30),
    company_name    VARCHAR(160),
    location        VARCHAR(255),
    latitude        DECIMAL(10, 7),
    longitude       DECIMAL(10, 7),
    role            VARCHAR(20)         NOT NULL,
    is_active       BOOLEAN             NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_users_role
        CHECK (role IN ('BUYER', 'SELLER', 'ADMIN'))
);

CREATE INDEX idx_users_role ON users (role);


-- ---------- categories ----------
CREATE TABLE categories (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(500),
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);


-- ---------- materials ----------
CREATE TABLE materials (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id     BIGINT,
    name            VARCHAR(160) NOT NULL UNIQUE,

    -- PostgreSQL TEXT[] converted to MySQL JSON
    aliases         JSON NOT NULL,
    typical_uses    JSON NOT NULL,

    description     VARCHAR(600),
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_materials_category
        FOREIGN KEY (category_id)
        REFERENCES categories (id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_materials_name ON materials (name);
CREATE INDEX idx_materials_category ON materials (category_id);


-- ---------- material_alternatives ----------
CREATE TABLE material_alternatives (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    material_id             BIGINT       NOT NULL,
    alternative_material_id BIGINT       NOT NULL,
    reason                  VARCHAR(400),
    `rank`                  INT          NOT NULL DEFAULT 1,
    created_at              TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_material_alternatives
        UNIQUE (material_id, alternative_material_id),

    CONSTRAINT chk_alt_not_self
        CHECK (material_id <> alternative_material_id),

    CONSTRAINT fk_alt_material
        FOREIGN KEY (material_id)
        REFERENCES materials (id)
        ON DELETE CASCADE,

    CONSTRAINT fk_alt_alternative_material
        FOREIGN KEY (alternative_material_id)
        REFERENCES materials (id)
        ON DELETE CASCADE
);


-- ---------- listings ----------
CREATE TABLE listings (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    seller_id               BIGINT           NOT NULL,
    material_id             BIGINT,
    material_name           VARCHAR(160)     NOT NULL,
    category_id             BIGINT,
    description             TEXT,
    quantity                DECIMAL(18, 2)   NOT NULL,
    unit                    VARCHAR(20)      NOT NULL,
    quality                 VARCHAR(50),
    price_per_unit          DECIMAL(18, 2)   NOT NULL,
    currency                VARCHAR(8)       NOT NULL DEFAULT 'INR',
    location                VARCHAR(255),
    latitude                DECIMAL(10, 7),
    longitude               DECIMAL(10, 7),
    availability            VARCHAR(20)      NOT NULL DEFAULT 'AVAILABLE',
    status                  VARCHAR(20)      NOT NULL DEFAULT 'ACTIVE',
    classified_material     VARCHAR(160),
    classified_category     VARCHAR(120),
    classification_method   VARCHAR(50)      NOT NULL DEFAULT 'NONE',

    -- PostgreSQL TEXT[] converted to MySQL JSON
    images                  JSON NOT NULL,

    created_at              TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_listings_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_listings_price
        CHECK (price_per_unit >= 0),

    CONSTRAINT chk_listings_availability
        CHECK (availability IN ('AVAILABLE', 'RESERVED', 'SOLD')),

    CONSTRAINT chk_listings_status
        CHECK (status IN ('ACTIVE', 'INACTIVE')),

    CONSTRAINT fk_listings_seller
        FOREIGN KEY (seller_id)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_listings_material
        FOREIGN KEY (material_id)
        REFERENCES materials (id)
        ON DELETE SET NULL,

    CONSTRAINT fk_listings_category
        FOREIGN KEY (category_id)
        REFERENCES categories (id)
        ON DELETE SET NULL
);

CREATE INDEX idx_listings_status_avail
    ON listings (status, availability);

CREATE INDEX idx_listings_category
    ON listings (category_id);

CREATE INDEX idx_listings_material_name
    ON listings (material_name);

CREATE INDEX idx_listings_seller
    ON listings (seller_id);


-- ---------- procurement_requests ----------
CREATE TABLE procurement_requests (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    buyer_id             BIGINT           NOT NULL,
    material_name        VARCHAR(160)     NOT NULL,
    category_id          BIGINT,
    quantity             DECIMAL(18, 2)   NOT NULL,
    unit                 VARCHAR(20)      NOT NULL,
    max_price_per_unit   DECIMAL(18, 2)   NOT NULL,
    max_distance_km      DECIMAL(10, 2)   NOT NULL DEFAULT 100,
    frequency            VARCHAR(20)      NOT NULL DEFAULT 'ONE_TIME',
    quality              VARCHAR(50),
    location             VARCHAR(255),
    latitude             DECIMAL(10, 7),
    longitude            DECIMAL(10, 7),
    status               VARCHAR(20)      NOT NULL DEFAULT 'ACTIVE',
    notes                VARCHAR(1000),
    created_at           TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_requests_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_requests_price
        CHECK (max_price_per_unit >= 0),

    CONSTRAINT chk_requests_distance
        CHECK (max_distance_km >= 0),

    CONSTRAINT chk_requests_status
        CHECK (status IN ('ACTIVE', 'DEACTIVATED', 'COMPLETED')),

    CONSTRAINT chk_requests_frequency
        CHECK (frequency IN ('ONE_TIME', 'MONTHLY', 'QUARTERLY', 'YEARLY')),

    CONSTRAINT fk_requests_buyer
        FOREIGN KEY (buyer_id)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_requests_category
        FOREIGN KEY (category_id)
        REFERENCES categories (id)
        ON DELETE SET NULL
);

CREATE INDEX idx_requests_status_buyer
    ON procurement_requests (status, buyer_id);

CREATE INDEX idx_requests_material
    ON procurement_requests (material_name);


-- ---------- matches ----------
CREATE TABLE matches (
    id                       BIGINT AUTO_INCREMENT PRIMARY KEY,
    procurement_request_id   BIGINT        NOT NULL,
    listing_id               BIGINT        NOT NULL,
    match_score              DECIMAL(5, 2) NOT NULL,

    -- PostgreSQL JSONB converted to MySQL JSON
    score_breakdown          JSON,

    status                   VARCHAR(20)   NOT NULL DEFAULT 'NEW',
    created_at               TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_matches_request_listing
        UNIQUE (procurement_request_id, listing_id),

    CONSTRAINT chk_matches_status
        CHECK (status IN ('NEW', 'VIEWED', 'ACCEPTED', 'REJECTED', 'EXPIRED')),

    CONSTRAINT chk_matches_score
        CHECK (match_score >= 0 AND match_score <= 100),

    CONSTRAINT fk_matches_request
        FOREIGN KEY (procurement_request_id)
        REFERENCES procurement_requests (id)
        ON DELETE CASCADE,

    CONSTRAINT fk_matches_listing
        FOREIGN KEY (listing_id)
        REFERENCES listings (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_matches_request_score
    ON matches (procurement_request_id, match_score);


-- ---------- notifications ----------
CREATE TABLE notifications (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT        NOT NULL,
    type        VARCHAR(30)   NOT NULL,
    title       VARCHAR(200)  NOT NULL,
    message     TEXT          NOT NULL,
    link        VARCHAR(255),
    is_read     BOOLEAN       NOT NULL DEFAULT FALSE,
    dedupe_key  VARCHAR(255)  UNIQUE,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_notifications_type
        CHECK (type IN (
            'NEW_MATCH',
            'SELLER_MATCH',
            'BUYER_INQUIRY',
            'RELEVANT_LISTING',
            'SYSTEM'
        )),

    CONSTRAINT fk_notifications_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_notifications_user_read
    ON notifications (user_id, is_read);

CREATE INDEX idx_notifications_user_created
    ON notifications (user_id, created_at);


-- ---------- inquiries ----------
CREATE TABLE inquiries (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    listing_id   BIGINT       NOT NULL,
    buyer_id     BIGINT       NOT NULL,
    message      TEXT         NOT NULL,
    seller_reply TEXT,
    status       VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_inquiries_status
        CHECK (status IN ('OPEN', 'REPLIED', 'CLOSED')),

    CONSTRAINT fk_inquiries_listing
        FOREIGN KEY (listing_id)
        REFERENCES listings (id)
        ON DELETE CASCADE,

    CONSTRAINT fk_inquiries_buyer
        FOREIGN KEY (buyer_id)
        REFERENCES users (id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_inquiries_listing
    ON inquiries (listing_id);

CREATE INDEX idx_inquiries_buyer
    ON inquiries (buyer_id);


-- ---------- transactions ----------
CREATE TABLE transactions (
    id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
    listing_id             BIGINT         NOT NULL,
    procurement_request_id BIGINT,
    buyer_id               BIGINT         NOT NULL,
    seller_id              BIGINT         NOT NULL,
    quantity               DECIMAL(18, 2) NOT NULL,
    unit                   VARCHAR(20)    NOT NULL,
    price_per_unit         DECIMAL(18, 2) NOT NULL,
    total_amount           DECIMAL(18, 2) NOT NULL,
    currency               VARCHAR(8)     NOT NULL DEFAULT 'INR',
    status                 VARCHAR(20)    NOT NULL DEFAULT 'CONFIRMED',
    created_at             TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at           TIMESTAMP,

    CONSTRAINT chk_transactions_quantity
        CHECK (quantity > 0),

    CONSTRAINT chk_transactions_price
        CHECK (price_per_unit >= 0),

    CONSTRAINT chk_transactions_total
        CHECK (total_amount >= 0),

    CONSTRAINT chk_transactions_status
        CHECK (status IN (
            'PENDING',
            'CONFIRMED',
            'COMPLETED',
            'CANCELLED'
        )),

    CONSTRAINT fk_transactions_listing
        FOREIGN KEY (listing_id)
        REFERENCES listings (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_transactions_request
        FOREIGN KEY (procurement_request_id)
        REFERENCES procurement_requests (id)
        ON DELETE SET NULL,

    CONSTRAINT fk_transactions_buyer
        FOREIGN KEY (buyer_id)
        REFERENCES users (id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_transactions_seller
        FOREIGN KEY (seller_id)
        REFERENCES users (id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_transactions_buyer
    ON transactions (buyer_id);

CREATE INDEX idx_transactions_seller
    ON transactions (seller_id);

CREATE INDEX idx_transactions_status
    ON transactions (status);


-- ---------- carbon_impacts ----------
CREATE TABLE carbon_impacts (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id        BIGINT         NOT NULL UNIQUE,
    co2_saved_kg          DECIMAL(18, 3) NOT NULL,
    landfill_reduced_kg   DECIMAL(18, 3) NOT NULL,
    trees_equivalent      DECIMAL(12, 3) NOT NULL,
    method_version        VARCHAR(20)    NOT NULL,
    created_at            TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_carbon_impacts_transaction
        FOREIGN KEY (transaction_id)
        REFERENCES transactions (id)
        ON DELETE CASCADE
);


-- ---------- carbon_factors ----------
CREATE TABLE carbon_factors (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id             BIGINT,
    material_id             BIGINT,
    co2_factor_per_kg       DECIMAL(12, 6) NOT NULL,
    landfill_factor_per_kg  DECIMAL(12, 6) NOT NULL,
    trees_per_tonne         DECIMAL(12, 6) NOT NULL,
    source                  VARCHAR(300)   NOT NULL,
    updated_at              TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_carbon_factor_scope
        CHECK (
            category_id IS NOT NULL
            OR material_id IS NOT NULL
        ),

    CONSTRAINT fk_carbon_factors_category
        FOREIGN KEY (category_id)
        REFERENCES categories (id)
        ON DELETE CASCADE,

    CONSTRAINT fk_carbon_factors_material
        FOREIGN KEY (material_id)
        REFERENCES materials (id)
        ON DELETE CASCADE
);


-- ---------- agent_execution_logs ----------
CREATE TABLE agent_execution_logs (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    agent_type          VARCHAR(60)  NOT NULL,
    trigger_type        VARCHAR(30)  NOT NULL,
    status              VARCHAR(20)  NOT NULL,
    requests_considered INT          NOT NULL DEFAULT 0,
    matches_created     INT          NOT NULL DEFAULT 0,
    notifications_sent  INT          NOT NULL DEFAULT 0,

    -- PostgreSQL JSONB converted to MySQL JSON
    details             JSON,

    error_message       TEXT,
    started_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at         TIMESTAMP
);

CREATE INDEX idx_agent_logs_started
    ON agent_execution_logs (started_at);

CREATE INDEX idx_agent_logs_agent
    ON agent_execution_logs (agent_type);


-- ---------- password_reset_tokens ----------
CREATE TABLE password_reset_tokens (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    token_hash VARCHAR(100) NOT NULL UNIQUE,
    expires_at TIMESTAMP    NOT NULL,
    used       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_password_reset_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE CASCADE
);