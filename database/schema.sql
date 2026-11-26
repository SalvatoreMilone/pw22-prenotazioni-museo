-- Create the tables for visit bookings.
CREATE TABLE IF NOT EXISTS visit_slot (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(320) NOT NULL DEFAULT '',
    starts_at_utc DATETIME(6) NOT NULL,
    capacity INT NOT NULL,
    PRIMARY KEY (id),
    INDEX ix_visit_slot_starts_at (starts_at_utc),
    CONSTRAINT ck_visit_slot_title CHECK (CHAR_LENGTH(TRIM(title)) > 0),
    CONSTRAINT ck_visit_slot_capacity CHECK (capacity > 0)
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS booking (
    reference VARCHAR(36) NOT NULL,
    visit_slot_id BIGINT NOT NULL,
    participant_count INT NOT NULL,
    created_at_utc DATETIME(6) NOT NULL,
    email VARCHAR(254) NULL,
    phone VARCHAR(32) NULL,
    PRIMARY KEY (reference),
    INDEX ix_booking_visit_slot (visit_slot_id),
    CONSTRAINT fk_booking_visit_slot FOREIGN KEY (visit_slot_id)
        REFERENCES visit_slot (id) ON DELETE RESTRICT,
    CONSTRAINT ck_booking_participant_count CHECK (participant_count > 0)
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
