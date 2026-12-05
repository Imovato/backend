-- Cadastral versioning and cancellation state
ALTER TABLE cadastral.accommodations
    ADD COLUMN IF NOT EXISTS status_version BIGINT,
    ADD COLUMN IF NOT EXISTS administratively_unavailable BOOLEAN,
    ADD COLUMN IF NOT EXISTS version BIGINT;

UPDATE cadastral.accommodations
SET status_version = COALESCE(status_version, 0),
    administratively_unavailable = COALESCE(administratively_unavailable, FALSE),
    version = COALESCE(version, 0)
WHERE status_version IS NULL
   OR administratively_unavailable IS NULL
   OR version IS NULL;

ALTER TABLE cadastral.accommodations
    ALTER COLUMN status_version SET DEFAULT 0,
    ALTER COLUMN status_version SET NOT NULL,
    ALTER COLUMN administratively_unavailable SET DEFAULT FALSE,
    ALTER COLUMN administratively_unavailable SET NOT NULL,
    ALTER COLUMN version SET DEFAULT 0,
    ALTER COLUMN version SET NOT NULL;

ALTER TABLE cadastral.users
    ADD COLUMN IF NOT EXISTS event_version BIGINT,
    ADD COLUMN IF NOT EXISTS version BIGINT;

UPDATE cadastral.users
SET event_version = COALESCE(event_version, 0),
    version = COALESCE(version, 0)
WHERE event_version IS NULL
   OR version IS NULL;

ALTER TABLE cadastral.users
    ALTER COLUMN event_version SET DEFAULT 0,
    ALTER COLUMN event_version SET NOT NULL,
    ALTER COLUMN version SET DEFAULT 0,
    ALTER COLUMN version SET NOT NULL;

-- Transactional versioning and refund state
ALTER TABLE transacional.accommodation
    ADD COLUMN IF NOT EXISTS source_version BIGINT,
    ADD COLUMN IF NOT EXISTS status_version BIGINT;

UPDATE transacional.accommodation
SET source_version = COALESCE(source_version, 0),
    status_version = COALESCE(status_version, 0)
WHERE source_version IS NULL
   OR status_version IS NULL;

ALTER TABLE transacional.accommodation
    ALTER COLUMN source_version SET DEFAULT 0,
    ALTER COLUMN source_version SET NOT NULL,
    ALTER COLUMN status_version SET DEFAULT 0,
    ALTER COLUMN status_version SET NOT NULL;

ALTER TABLE transacional.users
    ADD COLUMN IF NOT EXISTS source_version BIGINT;

UPDATE transacional.users
SET source_version = COALESCE(source_version, 0)
WHERE source_version IS NULL;

ALTER TABLE transacional.users
    ALTER COLUMN source_version SET DEFAULT 0,
    ALTER COLUMN source_version SET NOT NULL;

ALTER TABLE transacional.guest_booking
    ADD COLUMN IF NOT EXISTS payment_amount DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS refund_date TIMESTAMP,
    ADD COLUMN IF NOT EXISTS refund_transaction_id VARCHAR(255),
    ADD COLUMN IF NOT EXISTS refund_provider VARCHAR(255),
    ADD COLUMN IF NOT EXISTS refund_amount DOUBLE PRECISION;

-- Durable outbox tables
CREATE TABLE IF NOT EXISTS cadastral.outbox_events (
    id UUID NOT NULL,
    event_type VARCHAR(255),
    aggregate_id VARCHAR(255),
    payload TEXT NOT NULL,
    exchange_name VARCHAR(255),
    routing_key VARCHAR(255),
    status VARCHAR(255) NOT NULL DEFAULT 'PENDING',
    attempts INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP,
    locked_until TIMESTAMP,
    created_at TIMESTAMP,
    last_error TEXT,
    CONSTRAINT pk_cadastral_outbox_events PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS ix_cadastral_outbox_claim
    ON cadastral.outbox_events (status, next_attempt_at, locked_until, created_at);

CREATE TABLE IF NOT EXISTS transacional.outbox_events (
    id UUID NOT NULL,
    event_type VARCHAR(255),
    aggregate_id VARCHAR(255),
    payload TEXT NOT NULL,
    exchange_name VARCHAR(255),
    routing_key VARCHAR(255),
    status VARCHAR(255) NOT NULL DEFAULT 'PENDING',
    attempts INTEGER NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP,
    locked_until TIMESTAMP,
    created_at TIMESTAMP,
    last_error TEXT,
    CONSTRAINT pk_transacional_outbox_events PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS ix_transacional_outbox_claim
    ON transacional.outbox_events (status, next_attempt_at, locked_until, created_at);

-- Protect invitation and guest-booking idempotency invariants.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM transacional.booking_invite
        GROUP BY booking_id, guest_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION
            'Cannot add uk_booking_invite_booking_guest: duplicate booking_id/guest_id rows exist';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'uk_booking_invite_booking_guest'
          AND conrelid = 'transacional.booking_invite'::regclass
    ) THEN
        ALTER TABLE transacional.booking_invite
            ADD CONSTRAINT uk_booking_invite_booking_guest
            UNIQUE (booking_id, guest_id);
    END IF;

    IF EXISTS (
        SELECT 1
        FROM transacional.guest_booking
        GROUP BY reservation_id, guest_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION
            'Cannot add uk_guest_booking_reservation_guest: duplicate reservation_id/guest_id rows exist';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'uk_guest_booking_reservation_guest'
          AND conrelid = 'transacional.guest_booking'::regclass
    ) THEN
        ALTER TABLE transacional.guest_booking
            ADD CONSTRAINT uk_guest_booking_reservation_guest
            UNIQUE (reservation_id, guest_id);
    END IF;

    IF EXISTS (
        SELECT 1
        FROM transacional.rent
        WHERE reservation_id IS NULL
    ) THEN
        RAISE EXCEPTION
            'Cannot make transacional.rent.reservation_id non-null: null relationships exist';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM transacional.rent
        GROUP BY reservation_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION
            'Cannot add unique rent reservation relationship: duplicate reservation_id rows exist';
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'uk_rent_reservation'
          AND conrelid = 'transacional.rent'::regclass
    ) THEN
        ALTER TABLE transacional.rent
            ADD CONSTRAINT uk_rent_reservation UNIQUE (reservation_id);
    END IF;
END $$;

ALTER TABLE transacional.rent
    ALTER COLUMN reservation_id SET NOT NULL;
