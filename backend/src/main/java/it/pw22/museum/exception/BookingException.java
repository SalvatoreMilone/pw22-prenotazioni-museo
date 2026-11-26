package it.pw22.museum.exception;

/** Indicates why a booking operation cannot continue. */
public class BookingException extends RuntimeException {

    /** Identifies the possible booking errors. */
    public enum Reason {
        VISIT_NOT_FOUND,
        VISIT_CLOSED,
        INSUFFICIENT_PLACES,
        INVALID_BOOKING_REFERENCE,
        BOOKING_NOT_FOUND
    }

    private final Reason reason;

    /**
     * Create an exception for a booking error.
     *
     * @param reason the cause of the error
     */
    public BookingException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    /**
     * Get the cause of the error.
     *
     * @return the cause
     */
    public Reason getReason() {
        return reason;
    }
}
