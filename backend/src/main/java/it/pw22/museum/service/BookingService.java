package it.pw22.museum.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import it.pw22.museum.dto.BookingResponse;
import it.pw22.museum.dto.VisitResponse;
import it.pw22.museum.entity.Booking;
import it.pw22.museum.entity.VisitSlot;
import it.pw22.museum.exception.BookingException;
import it.pw22.museum.exception.BookingException.Reason;
import it.pw22.museum.repository.BookingRepository;
import it.pw22.museum.repository.VisitRepository;

/** Applies the reservation rules. */
@Service
public class BookingService {

    private final VisitRepository visits;
    private final BookingRepository bookings;
    private final Clock clock;

    /**
     * Create a service with explicit data and time sources.
     *
     * @param visits the visit repository
     * @param bookings the booking repository
     * @param clock the clock for visit and booking times
     */
    public BookingService(VisitRepository visits, BookingRepository bookings, Clock clock) {
        this.visits = visits;
        this.bookings = bookings;
        this.clock = clock;
    }

    /**
     * List future visits with their available places.
     *
     * @return the future visits, including sold-out visits
     */
    @Transactional(readOnly = true)
    public List<VisitResponse> listUpcomingVisits() {
        return visits.findUpcoming(nowUtc()).stream()
                .map(visit -> new VisitResponse(
                        visit.id().toString(), visit.title(),
                        visit.description().isBlank() ? "Scopri il museo con questa visita culturale." : visit.description(),
                        visit.startsAtUtc().toInstant(ZoneOffset.UTC),
                        Math.toIntExact(Math.max(0L, visit.availablePlaces()))))
                .toList();
    }

    /**
     * List the stored reservations.
     *
     * @return the bookings and their visit details
     */
    @Transactional(readOnly = true)
    public List<BookingResponse> listBookings() {
        return bookings.findAll().stream().map(BookingService::toResponse).toList();
    }

    /**
     * Check capacity and insert a booking in the same transaction.
     *
     * @param visitId the identifier of the visit
     * @param participantCount the validated, positive number of participants
     * @param email the validated guest email address
     * @param phone the validated guest telephone number
     * @return the new booking
     * @throws BookingException if the visit is missing, has started, or has insufficient places
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponse createBooking(long visitId, int participantCount, String email, String phone) {
        VisitSlot visit = visits.findForBooking(visitId)
                .orElseThrow(() -> new BookingException(Reason.VISIT_NOT_FOUND));

        LocalDateTime now = nowUtc();
        if (!visit.getStartsAtUtc().isAfter(now)) {
            throw new BookingException(Reason.VISIT_CLOSED);
        }

        long availablePlaces = visit.getCapacity() - bookings.countBookedPlaces(visitId);
        if (participantCount > availablePlaces) {
            throw new BookingException(Reason.INSUFFICIENT_PLACES);
        }

        Booking booking = new Booking(UUID.randomUUID().toString(), visit, participantCount, now, email, phone);
        bookings.insert(booking);
        return toResponse(booking);
    }

    /**
     * Delete a booking while holding the lock used by booking creation.
     *
     * @param reference the canonical lowercase UUID booking reference
     * @throws BookingException if the reference is invalid or no booking exists
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteBooking(String reference) {
        if (reference == null || !reference.matches(
                "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            throw new BookingException(Reason.INVALID_BOOKING_REFERENCE);
        }

        long visitId = bookings.findVisitIdByReference(reference)
                .orElseThrow(() -> new BookingException(Reason.BOOKING_NOT_FOUND));
        visits.findForBooking(visitId)
                .orElseThrow(() -> new BookingException(Reason.BOOKING_NOT_FOUND));

        if (bookings.deleteByReferenceAndVisitId(reference, visitId) == 0) {
            throw new BookingException(Reason.BOOKING_NOT_FOUND);
        }
    }

    /**
     * Get the current time with the precision used by the database.
     *
     * @return the current time in UTC
     */
    private LocalDateTime nowUtc() {
        return LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }

    /**
     * Convert a booking and its visit to the API response.
     *
     * @param booking the booking to convert
     * @return the response data
     */
    private static BookingResponse toResponse(Booking booking) {
        VisitSlot visit = booking.getVisitSlot();
        return new BookingResponse(
                booking.getReference(), visit.getId().toString(), visit.getTitle(),
                visit.getStartsAtUtc().toInstant(ZoneOffset.UTC), booking.getParticipantCount(),
                booking.getCreatedAtUtc().toInstant(ZoneOffset.UTC));
    }
}
