-- Keep the database constraint aligned with StatusReservation.
-- The cancellation workflow persists CANCELLATION_PENDING before processing
-- the refund and may persist CANCELLATION_FAILED when processing fails.
ALTER TABLE transacional.booking
    DROP CONSTRAINT IF EXISTS booking_status_reservation_check;

ALTER TABLE transacional.booking
    ADD CONSTRAINT booking_status_reservation_check
    CHECK (status_reservation IN (
        'WAITING_PAYMENT',
        'CONFIRMED',
        'CANCELLATION_PENDING',
        'CANCELLATION_FAILED',
        'CANCELED',
        'RENTED'
    ));
