package com.codingonapotato.illuminactivity.rest;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import com.codingonapotato.illuminactivity.rest.exception.InvalidRequestException;

/**
 * Parsing and validation shared by the REST endpoints
 */
public final class RequestParser {
    private RequestParser() {}

    /**
     * Parse an ISO-8601 UTC date-time such as 2007-12-03T10:15:30.00Z
     * @param fieldName name of the field or query parameter the value belongs to
     * @param value
     * @return the parsed instant
     * @throws InvalidRequestException if value is not an ISO-8601 UTC date-time
     */
    public static Instant parseInstant(String fieldName, String value) {
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            throw new InvalidRequestException(String.format(
                "'%s' must be an ISO-8601 UTC date-time. For example: 2007-12-03T10:15:30.00Z", fieldName));
        }
    }
}
