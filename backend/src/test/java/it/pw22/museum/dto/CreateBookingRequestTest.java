package it.pw22.museum.dto;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests the conversion of booking request fields. */
class CreateBookingRequestTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    /** Accept the largest identifier without losing precision. */
    @Test
    void readsIdentifierInLongRange() {
        var request = mapper.readValue(
                """
                {"visitId":"9223372036854775807","participantCount":1,"email":" guest@example.test ","phone":" +39 000 000 0000 "}
                """, CreateBookingRequest.class);

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertTrue(factory.getValidator().validate(request).isEmpty());
        }
        assertEquals(Long.MAX_VALUE, request.visitSlotId());
        assertEquals(1, request.participantCount());
        assertEquals("guest@example.test", request.email());
        assertEquals("+39 000 000 0000", request.phone());
    }

    /** Reject an identifier larger than the database type. */
    @Test
    void rejectsIdentifierOutsideLongRange() {
        var request = new CreateBookingRequest("9223372036854775808", 1, "guest@example.test", "+39 000 000 0000");

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var violations = factory.getValidator().validate(request);
            assertEquals(1, violations.size());
            assertEquals("visitId", violations.iterator().next().getPropertyPath().toString());
        }
    }
}
