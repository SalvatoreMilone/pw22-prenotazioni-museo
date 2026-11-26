package it.pw22.museum.dto;

import java.time.Instant;

/**
 * Describes a stored reservation.
 *
 * @param reference the booking reference
 * @param visitId the visit identifier in decimal form
 * @param visitTitle the visit title
 * @param startsAt the visit start time in UTC
 * @param participantCount the number of participants
 * @param createdAt the booking time in UTC
 */
public record BookingResponse(
        String reference, String visitId, String visitTitle, Instant startsAt,
        int participantCount, Instant createdAt) {
}
