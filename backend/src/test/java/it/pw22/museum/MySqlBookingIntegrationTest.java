package it.pw22.museum;

import java.net.URI;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import it.pw22.museum.entity.Booking;
import it.pw22.museum.repository.BookingRepository;
import it.pw22.museum.repository.VisitRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the running server with a separate MySQL 8.4 database. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "PW22_TEST_DB_URL", matches = ".+")
class MySqlBookingIntegrationTest {

    private static final String VISIT_TITLE = "Visita sintetica di verifica";
    private static final String GUEST_EMAIL = "guest@example.test";
    private static final String GUEST_PHONE = "+39 000 000 0000";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    @LocalServerPort
    private int port;

    @Autowired
    private BookingRepository bookings;

    @Autowired
    private VisitRepository visits;

    @Autowired
    private PlatformTransactionManager transactions;

    private final HttpClient client = HttpClient.newBuilder().connectTimeout(REQUEST_TIMEOUT)
            .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL)).build();
    private String csrfToken;
    private final JsonMapper mapper = JsonMapper.builder().build();

    @BeforeEach
    void authenticateAdministrator() throws Exception {
        csrfToken = readCsrfToken();
        var request = HttpRequest.newBuilder(address("/api/auth/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("X-CSRF-TOKEN", csrfToken)
                .POST(HttpRequest.BodyPublishers.ofString("username=admin&password=IntegrationTest2026"))
                .build();
        assertEquals(204, client.send(request, HttpResponse.BodyHandlers.ofString()).statusCode());
        csrfToken = readCsrfToken();
    }

    private String readCsrfToken() throws Exception {
        var request = HttpRequest.newBuilder(address("/api/auth/csrf")).GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return mapper.readTree(response.body()).path("token").stringValue();
    }

    /**
     * Configure the server to use the isolated test database and application account.
     *
     * @param registry the application property registry
     */
    @DynamicPropertySource
    static void databaseSettings(DynamicPropertyRegistry registry) {
        registry.add("pw22.admin.password", () -> "IntegrationTest2026");
        registry.add("spring.datasource.url", () -> requiredEnvironment("PW22_TEST_DB_URL"));
        registry.add("spring.datasource.username", () -> requiredEnvironment("PW22_TEST_DB_USERNAME"));
        registry.add("spring.datasource.password", () -> requiredEnvironment("PW22_TEST_DB_PASSWORD"));
    }

    /**
     * Store one reservation and read it back through HTTP.
     * Compare the availability and the visit time before and after the change.
     *
     * @throws Exception if fixture creation or an HTTP request fails
     */
    @Test
    void storesBookingAndUpdatesAvailability() throws Exception {
        Instant start = futureStart();
        long visitId = insertVisit(start, 3);
        JsonNode before = findVisit(visitId);
        assertEquals(3, before.path("availablePlaces").intValue());
        assertTrue(!before.path("description").stringValue().isBlank());
        assertEquals(start, Instant.parse(before.path("startsAt").stringValue()));

        var response = client.send(postBooking(visitId, 2), HttpResponse.BodyHandlers.ofString());
        assertEquals(201, response.statusCode());
        JsonNode booking = mapper.readTree(response.body());
        assertEquals(VISIT_TITLE, booking.path("visitTitle").stringValue());
        assertEquals(2, booking.path("participantCount").intValue());
        assertEquals(start, Instant.parse(booking.path("startsAt").stringValue()));
        assertNotNull(UUID.fromString(booking.path("reference").stringValue()));
        assertTrue(booking.path("email").isMissingNode());
        assertTrue(booking.path("phone").isMissingNode());
        assertStoredContacts(booking.path("reference").stringValue());

        assertEquals(1, findVisit(visitId).path("availablePlaces").intValue());
        assertEquals(List.of(booking), findBookings(visitId));

        var deleteResponse = client.send(deleteBooking(booking.path("reference").stringValue()),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(204, deleteResponse.statusCode());
        assertTrue(deleteResponse.body().isEmpty());
        assertTrue(findBookings(visitId).isEmpty());
        assertEquals(3, findVisit(visitId).path("availablePlaces").intValue());

        var missingResponse = client.send(deleteBooking(booking.path("reference").stringValue()),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(404, missingResponse.statusCode());
        assertEquals("BOOKING_NOT_FOUND", mapper.readTree(missingResponse.body()).path("code").stringValue());
    }

    /**
     * Submit two requests for the last place.
     * Require one creation and one conflict.
     *
     * @throws Exception if fixture creation or an HTTP request fails
     */
    @Test
    void protectsLastPlaceBetweenConcurrentRequests() throws Exception {
        long visitId = insertVisit(futureStart(), 1);
        var first = client.sendAsync(postBooking(visitId, 1), HttpResponse.BodyHandlers.ofString());
        var second = client.sendAsync(postBooking(visitId, 1), HttpResponse.BodyHandlers.ofString());
        var firstResponse = first.get(10, TimeUnit.SECONDS);
        var secondResponse = second.get(10, TimeUnit.SECONDS);

        assertEquals(List.of(201, 409), List.of(firstResponse.statusCode(), secondResponse.statusCode())
                .stream().sorted().toList());
        var rejected = firstResponse.statusCode() == 409 ? firstResponse : secondResponse;
        assertEquals("INSUFFICIENT_PLACES", mapper.readTree(rejected.body()).path("code").stringValue());
        var stored = findBookings(visitId);
        assertEquals(1, stored.size());
        assertEquals(1, stored.getFirst().path("participantCount").intValue());
        assertEquals(0, findVisit(visitId).path("availablePlaces").intValue());
    }

    /**
     * Serialize deletion and a competing booking against the same visit lock.
     * A completed deletion frees the place for a new booking.
     *
     * @throws Exception if fixture creation or an HTTP request fails
     */
    @Test
    void deletionFreesLastPlaceForConcurrentBooking() throws Exception {
        long visitId = insertVisit(futureStart(), 1);
        var originalResponse = client.send(postBooking(visitId, 1), HttpResponse.BodyHandlers.ofString());
        assertEquals(201, originalResponse.statusCode());
        String reference = mapper.readTree(originalResponse.body()).path("reference").stringValue();

        var deletion = client.sendAsync(deleteBooking(reference), HttpResponse.BodyHandlers.ofString());
        var replacement = client.sendAsync(postBooking(visitId, 1), HttpResponse.BodyHandlers.ofString());
        var deleteResponse = deletion.get(10, TimeUnit.SECONDS);
        var createResponse = replacement.get(10, TimeUnit.SECONDS);

        assertEquals(204, deleteResponse.statusCode());
        assertTrue(createResponse.statusCode() == 201 || createResponse.statusCode() == 409);
        if (createResponse.statusCode() == 409) {
            var retryResponse = client.send(postBooking(visitId, 1), HttpResponse.BodyHandlers.ofString());
            assertEquals(201, retryResponse.statusCode());
        }
        assertEquals(1, findBookings(visitId).size());
        assertEquals(0, findVisit(visitId).path("availablePlaces").intValue());
    }

    /**
     * Reject a reservation if the visit has started.
     *
     * @throws Exception if fixture creation or an HTTP request fails
     */
    @Test
    void rejectsPastVisitWithoutWriting() throws Exception {
        long visitId = insertVisit(Instant.now().minus(1, ChronoUnit.DAYS), 3);
        var response = client.send(postBooking(visitId, 1), HttpResponse.BodyHandlers.ofString());

        assertEquals(409, response.statusCode());
        assertEquals("VISIT_CLOSED", mapper.readTree(response.body()).path("code").stringValue());
        assertTrue(findBookings(visitId).isEmpty());
    }

    /**
     * Check that a duplicate reference cannot replace a stored reservation.
     * Check that a canceled transaction leaves the register unchanged.
     *
     * @throws Exception if fixture creation or an HTTP request fails
     */
    @Test
    void preservesExistingBookingOnCollisionAndRollback() throws Exception {
        long visitId = insertVisit(futureStart(), 4);
        var response = client.send(postBooking(visitId, 1), HttpResponse.BodyHandlers.ofString());
        assertEquals(201, response.statusCode());
        JsonNode original = mapper.readTree(response.body());
        String existingReference = original.path("reference").stringValue();

        var transaction = new TransactionTemplate(transactions);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);

        assertThrows(DataIntegrityViolationException.class, () -> transaction.executeWithoutResult(status -> {
            var visit = visits.findForBooking(visitId).orElseThrow();
            bookings.insert(new Booking(existingReference, visit, 2, LocalDateTime.now(ZoneOffset.UTC),
                    GUEST_EMAIL, GUEST_PHONE));
        }));
        assertEquals(List.of(original), findBookings(visitId));

        transaction.executeWithoutResult(status -> {
            var visit = visits.findForBooking(visitId).orElseThrow();
            bookings.insert(new Booking(UUID.randomUUID().toString(), visit, 2, LocalDateTime.now(ZoneOffset.UTC),
                    GUEST_EMAIL, GUEST_PHONE));
            status.flush();
            status.setRollbackOnly();
        });
        assertEquals(List.of(original), findBookings(visitId));
        assertEquals(3, findVisit(visitId).path("availablePlaces").intValue());
    }

    /**
     * Check the trimmed guest contacts in the test database.
     *
     * @param reference the confirmed booking reference
     * @throws Exception if the stored contacts cannot be read
     */
    private void assertStoredContacts(String reference) throws Exception {
        try (var connection = DriverManager.getConnection(
                requiredEnvironment("PW22_TEST_DB_URL"),
                requiredEnvironment("PW22_TEST_DB_USERNAME"),
                requiredEnvironment("PW22_TEST_DB_PASSWORD"));
             var statement = connection.prepareStatement("SELECT email, phone FROM booking WHERE reference = ?")) {
            statement.setString(1, reference);
            try (var contacts = statement.executeQuery()) {
                assertTrue(contacts.next());
                assertEquals(GUEST_EMAIL, contacts.getString("email"));
                assertEquals(GUEST_PHONE, contacts.getString("phone"));
            }
        }
    }

    /**
     * Get a future start time at MySQL precision.
     *
     * @return a start time in UTC
     */
    private Instant futureStart() {
        return Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MICROS);
    }

    /**
     * Add an isolated visit with the fixture account.
     *
     * @param start the visit start time
     * @param capacity the total number of places
     * @return the new visit identifier
     * @throws Exception if the test fixture cannot be created
     */
    private long insertVisit(Instant start, int capacity) throws Exception {
        try (var connection = DriverManager.getConnection(
                requiredEnvironment("PW22_TEST_DB_URL"),
                requiredEnvironment("PW22_TEST_FIXTURE_USERNAME"),
                requiredEnvironment("PW22_TEST_FIXTURE_PASSWORD"));
             var statement = connection.prepareStatement("""
                     insert into visit_slot (title, starts_at_utc, capacity)
                     values (?, ?, ?)
                     """, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, VISIT_TITLE);
            statement.setObject(2, LocalDateTime.ofInstant(start, ZoneOffset.UTC));
            statement.setInt(3, capacity);
            statement.executeUpdate();

            try (var keys = statement.getGeneratedKeys()) {
                assertTrue(keys.next());
                return keys.getLong(1);
            }
        }
    }

    /**
     * Build a request for a booking.
     *
     * @param visitId the visit identifier
     * @param participantCount the number of participants
     * @return the HTTP request
     */
    private HttpRequest postBooking(long visitId, int participantCount) {
        return HttpRequest.newBuilder(address("/api/bookings")).timeout(REQUEST_TIMEOUT)
                .header("X-CSRF-TOKEN", csrfToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"visitId":"%d","participantCount":%d,"email":" %s ","phone":" %s "}
                        """.formatted(visitId, participantCount, GUEST_EMAIL, GUEST_PHONE)))
                .build();
    }

    /**
     * Build a DELETE request for a booking.
     *
     * @param reference the booking reference
     * @return the HTTP request
     */
    private HttpRequest deleteBooking(String reference) {
        return HttpRequest.newBuilder(address("/api/bookings/" + reference)).timeout(REQUEST_TIMEOUT)
                .header("X-CSRF-TOKEN", csrfToken)
                .DELETE()
                .build();
    }

    /**
     * Read one future visit from the public collection.
     *
     * @param visitId the visit identifier
     * @return the visit or a missing value if it is not listed
     * @throws Exception if the collection cannot be read
     */
    private JsonNode findVisit(long visitId) throws Exception {
        String expectedId = Long.toString(visitId);
        return getArray("/api/visits").valueStream()
                .filter(visit -> visit.path("id").stringValue().equals(expectedId))
                .findFirst().orElseGet(mapper::missingNode);
    }

    /**
     * Read the bookings for a visit from the local register.
     *
     * @param visitId the visit identifier
     * @return the bookings for the visit
     * @throws Exception if the register cannot be read
     */
    private List<JsonNode> findBookings(long visitId) throws Exception {
        String expectedId = Long.toString(visitId);
        return getArray("/api/bookings").valueStream()
                .filter(booking -> booking.path("visitId").stringValue().equals(expectedId))
                .toList();
    }

    /**
     * Read a collection over HTTP.
     *
     * @param path the resource path
     * @return the returned JSON array
     * @throws Exception if the HTTP request fails
     */
    private JsonNode getArray(String path) throws Exception {
        var request = HttpRequest.newBuilder(address(path)).timeout(REQUEST_TIMEOUT).GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        JsonNode body = mapper.readTree(response.body());
        assertTrue(body.isArray());
        return body;
    }

    /**
     * Build a URL on the local test server.
     *
     * @param path the resource path
     * @return the local URL
     */
    private URI address(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    /**
     * Read a required test setting without printing its value.
     *
     * @param name the environment variable name
     * @return the configured value
     * @throws IllegalStateException if the setting is missing
     */
    private static String requiredEnvironment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing test setting " + name + ".");
        }
        return value;
    }
}
