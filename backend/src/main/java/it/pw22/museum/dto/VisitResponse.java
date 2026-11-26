package it.pw22.museum.dto;

import java.time.Instant;

/**
 * Describes a future visit and its availability.
 *
 * @param id the visit identifier in decimal form
 * @param title the visit title
 * @param description a short description of the visit
 * @param startsAt the visit start time in UTC
 * @param availablePlaces the number of places available at the time of the query
 */
public record VisitResponse(String id, String title, String description, Instant startsAt, int availablePlaces) {
}
