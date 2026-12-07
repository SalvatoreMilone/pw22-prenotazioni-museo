package it.pw22.museum.controller;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import it.pw22.museum.dto.BookingResponse;
import it.pw22.museum.dto.VisitResponse;
import it.pw22.museum.exception.ApiExceptionHandler;
import it.pw22.museum.exception.BookingException;
import it.pw22.museum.exception.BookingException.Reason;
import it.pw22.museum.service.BookingService;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests the HTTP contract without a database. */
class BookingControllerTest {

    private static final Instant VISIT_START = Instant.parse("2027-02-02T10:00:00Z");
    private static final Instant BOOKING_TIME = Instant.parse("2027-02-01T13:45:00Z");
    private static final String REFERENCE = "e7c36725-620e-48d7-9073-7b21ca5f4eac";
    private static final String TITLE = "Visita alla collezione permanente";
    private static final String DESCRIPTION = "Un percorso tra opere e oggetti del museo.";
    private static final String CONTACT_FIELDS = ",\"email\":\"guest@example.test\",\"phone\":\"+39 000 000 0000\"";

    private MockMvc mvc;

    /** Start MVC with the real controller, validation, error handler, and JSON converter. */
    @BeforeEach
    void setUp() {
        var mapperBuilder = JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY);
        mvc = MockMvcBuilders.standaloneSetup(new BookingController(new StubBookingService()))
                .setControllerAdvice(new ApiExceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(mapperBuilder))
                .build();
    }

    /**
     * Read visits and show an empty local register.
     *
     * @throws Exception if MVC cannot process a request
     */
    @Test
    void readsBothCollections() throws Exception {
        mvc.perform(get("/api/visits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("1"))
                .andExpect(jsonPath("$[0].description").value(DESCRIPTION))
                .andExpect(jsonPath("$[0].startsAt").value(VISIT_START.toString()))
                .andExpect(jsonPath("$[0].availablePlaces").value(8))
                .andExpect(jsonPath("$[1].availablePlaces").value(0));
        mvc.perform(get("/api/bookings"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    /**
     * Delete an existing booking and verify canonical reference validation.
     *
     * @throws Exception if MVC cannot process a request
     */
    @Test
    void deletesBookingWithEmptySuccessAndValidatesReference() throws Exception {
        mvc.perform(delete("/api/bookings/" + REFERENCE))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mvc.perform(delete("/api/bookings/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_BOOKING_REFERENCE"));
        mvc.perform(delete("/api/bookings/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND"));
    }

    /**
     * Return status 201 and the confirmed booking for a valid request.
     *
     * @throws Exception if MVC cannot process the request
     */
    @Test
    void createsBookingWithContractFields() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"visitId":"1","participantCount":2,"email":"guest@example.test","phone":"+39 000 000 0000"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").value(REFERENCE))
                .andExpect(jsonPath("$.visitId").value("1"))
                .andExpect(jsonPath("$.visitTitle").value(TITLE))
                .andExpect(jsonPath("$.startsAt").value(VISIT_START.toString()))
                .andExpect(jsonPath("$.participantCount").value(2))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.createdAt").value(BOOKING_TIME.toString()));
    }

    /**
     * Give malformed and invalid bodies the same public error format.
     *
     * @param body the invalid request body
     * @throws Exception if MVC cannot process the request
     */
    @ParameterizedTest
    @ValueSource(strings = {
            "", "null", "[]", "{", "{}",
            "{\"visitId\":\"1\",\"participantCount\":null" + CONTACT_FIELDS + "}",
            "{\"visitId\":\"1\",\"participantCount\":0" + CONTACT_FIELDS + "}",
            "{\"visitId\":\"01\",\"participantCount\":2" + CONTACT_FIELDS + "}",
            "{\"visitId\":\"9223372036854775808\",\"participantCount\":2" + CONTACT_FIELDS + "}",
            "{\"visitId\":1,\"participantCount\":2" + CONTACT_FIELDS + "}",
            "{\"visitId\":\"1\",\"participantCount\":\"2\"" + CONTACT_FIELDS + "}",
            "{\"visitId\":\"1\",\"participantCount\":2.5" + CONTACT_FIELDS + "}",
            "{\"visitId\":\"1\",\"participantCount\":2147483648" + CONTACT_FIELDS + "}",
            "{\"visitId\":\"1\",\"participantCount\":2,\"extra\":true" + CONTACT_FIELDS + "}",
            "{\"visitId\":\"1\",\"visitId\":\"2\",\"participantCount\":2" + CONTACT_FIELDS + "}",
            "{\"visitId\":\"1\",\"participantCount\":2" + CONTACT_FIELDS + "}{}",
            "{\"visitId\":\"1\",\"participantCount\":2,\"email\":\"guest@example.test\"}",
            "{\"visitId\":\"1\",\"participantCount\":2,\"email\":\"invalid\",\"phone\":\"+39 000 000 0000\"}",
            "{\"visitId\":\"1\",\"participantCount\":2,\"email\":\"guest@example.test\",\"phone\":\"12345\"}",
            "{\"visitId\":\"1\",\"participantCount\":2,\"email\":\"guest@example.test\",\"phone\":390000000000}"
    })
    void rejectsInvalidRequests(String body) throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Richiesta non valida"))
                .andExpect(jsonPath("$.detail").value(
                        "Verifica la visita, il numero di partecipanti, l’indirizzo e-mail e il telefono."))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    /**
     * Report unsupported media, missing visits, conflicts, and unexpected errors.
     *
     * @throws Exception if MVC cannot process a request
     */
    @Test
    void mapsApiErrorsToStatusAndCode() throws Exception {
        mvc.perform(post("/api/bookings").contentType(MediaType.TEXT_PLAIN).content("request"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        expectBookingProblem("2", 404, "VISIT_NOT_FOUND");
        expectBookingProblem("3", 409, "VISIT_CLOSED");
        expectBookingProblem("4", 409, "INSUFFICIENT_PLACES");
        expectBookingProblem("5", 500, "INTERNAL_ERROR");
    }

    /**
     * Verify the status and code for a booking failure.
     *
     * @param id the visit identifier
     * @param expectedStatus the expected HTTP status
     * @param code the expected API code
     * @throws Exception if MVC cannot process the request
     */
    private void expectBookingProblem(String id, int expectedStatus, String code) throws Exception {
        var response = mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"visitId":"%s","participantCount":1,"email":"guest@example.test","phone":"+39 000 000 0000"}
                                """.formatted(id)))
                .andExpect(status().is(expectedStatus))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(expectedStatus))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.trace").doesNotExist());
        if (expectedStatus == 409) {
            response.andExpect(jsonPath("$.type").value(
                    "urn:pw22:error:" + code.toLowerCase(java.util.Locale.ROOT).replace('_', '-')));
        }
    }

    /** Supplies known outcomes for the HTTP contract tests. */
    private static class StubBookingService extends BookingService {

        /** Create a service substitute that does not read or write a database. */
        StubBookingService() {
            super(null, null, Clock.systemUTC());
        }

        /**
         * Return the visit in the HTTP response example.
         *
         * @return a bookable visit and a sold-out visit
         */
        @Override
        public List<VisitResponse> listUpcomingVisits() {
            return List.of(new VisitResponse("1", TITLE, DESCRIPTION, VISIT_START, 8),
                    new VisitResponse("2", TITLE, DESCRIPTION, VISIT_START.plusSeconds(3600), 0));
        }

        /**
         * Return the empty register.
         *
         * @return an empty list
         */
        @Override
        public List<BookingResponse> listBookings() {
            return List.of();
        }

        /**
         * Produce the outcome associated with the fixture identifier.
         *
         * @param visitId the fixture identifier
         * @param participantCount the requested participant count
         * @param email the guest email address
         * @param phone the guest telephone number
         * @return the stored booking example
         * @throws BookingException if the fixture represents a business failure
         */
        @Override
        public BookingResponse createBooking(long visitId, int participantCount, String email, String phone) {
            return switch ((int) visitId) {
                case 1 -> new BookingResponse(REFERENCE, "1", TITLE, VISIT_START, participantCount, BOOKING_TIME);
                case 2 -> throw new BookingException(Reason.VISIT_NOT_FOUND);
                case 3 -> throw new BookingException(Reason.VISIT_CLOSED);
                case 4 -> throw new BookingException(Reason.INSUFFICIENT_PLACES);
                default -> throw new IllegalStateException("Request failed.");
            };
        }

        /**
         * Return success for the known reference and a not-found error otherwise.
         *
         * @param reference the booking reference
         * @throws BookingException if the reference is absent
         */
        @Override
        public void deleteBooking(String reference) {
            if (reference == null || !reference.matches(
                    "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
                throw new BookingException(Reason.INVALID_BOOKING_REFERENCE);
            }
            if (!REFERENCE.equals(reference)) {
                throw new BookingException(Reason.BOOKING_NOT_FOUND);
            }
        }
    }
}
