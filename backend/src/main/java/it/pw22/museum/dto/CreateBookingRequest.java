package it.pw22.museum.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

/**
 * Holds the data necessary to book a visit.
 *
 * @param visitId the visit identifier in decimal form
 * @param participantCount the number of participants
 * @param email the guest email address
 * @param phone the guest telephone number
 */
public record CreateBookingRequest(
        @NotBlank
        @Pattern(regexp = "^[1-9][0-9]{0,18}$")
        @DecimalMax("9223372036854775807")
        String visitId,
        @NotNull @Positive Integer participantCount,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 32) @Pattern(regexp = "^(?=(?:[^0-9]*[0-9]){6})\\+?[0-9(). -]+$") String phone) {

    /**
     * Read the four fields and trim the contact values.
     *
     * @param body the request body as a JSON value
     * @return the request fields
     * @throws IllegalArgumentException if the body has an invalid structure or field type
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CreateBookingRequest fromJson(JsonNode body) {
        if (!body.isObject() || body.size() != 4) {
            throw new IllegalArgumentException("Invalid booking body.");
        }

        JsonNode id = body.path("visitId");
        JsonNode count = body.path("participantCount");
        JsonNode email = body.path("email");
        JsonNode phone = body.path("phone");
        if (!id.isString() || !count.isIntegralNumber() || !count.canConvertToInt()
                || !email.isString() || !phone.isString()) {
            throw new IllegalArgumentException("Invalid booking field type.");
        }

        return new CreateBookingRequest(id.stringValue(), count.intValue(), email.stringValue().strip(),
                phone.stringValue().strip());
    }

    /**
     * Convert the validated visit identifier to its database type.
     *
     * @return the visit identifier
     * @throws NumberFormatException if validation has not rejected an invalid identifier
     */
    public long visitSlotId() {
        return Long.parseLong(visitId);
    }
}
