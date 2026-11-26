package it.pw22.museum.repository;

import java.time.LocalDateTime;

/**
 * Holds the result of the availability query.
 *
 * @param id the visit identifier
 * @param title the visit title
 * @param description the visit description
 * @param startsAtUtc the visit start time in UTC
 * @param availablePlaces the number of available places
 */
public record VisitAvailability(Long id, String title, String description, LocalDateTime startsAtUtc, Long availablePlaces) {
}
