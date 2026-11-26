package it.pw22.museum.controller;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import it.pw22.museum.dto.BookingResponse;
import it.pw22.museum.dto.CreateBookingRequest;
import it.pw22.museum.dto.VisitResponse;
import it.pw22.museum.service.BookingService;

/** Provides the visit and reservation API. */
@RestController
@RequestMapping("/api")
public class BookingController {

    private final BookingService service;

    /**
     * Create a controller for the booking service.
     *
     * @param service the service for visits and bookings
     */
    public BookingController(BookingService service) {
        this.service = service;
    }

    /**
     * List future visits and their available places.
     *
     * @return the future visits, including sold-out visits
     */
    @GetMapping("/visits")
    public List<VisitResponse> listUpcomingVisits() {
        return service.listUpcomingVisits();
    }

    /**
     * List the recorded reservations.
     *
     * @return the bookings
     */
    @GetMapping("/bookings")
    public List<BookingResponse> listBookings() {
        return service.listBookings();
    }

    /**
     * Record a reservation and return its details.
     *
     * @param request the validated booking fields
     * @return the stored booking
     */
    @PostMapping(value = "/bookings", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse createBooking(@Valid @RequestBody CreateBookingRequest request) {
        return service.createBooking(request.visitSlotId(), request.participantCount(), request.email(), request.phone());
    }

    /**
     * Delete a booking by its canonical UUID reference.
     *
     * @param reference the lowercase UUID booking reference
     */
    @DeleteMapping("/bookings/{reference}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBooking(@PathVariable String reference) {
        service.deleteBooking(reference);
    }
}
