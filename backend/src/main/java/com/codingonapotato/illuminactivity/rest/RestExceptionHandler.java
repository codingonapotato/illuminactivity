package com.codingonapotato.illuminactivity.rest;

import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import com.codingonapotato.illuminactivity.application.exception.DuplicateApplicationCategoryException;
import com.codingonapotato.illuminactivity.application.exception.DuplicateApplicationException;
import com.codingonapotato.illuminactivity.application.exception.InactiveApplicationCategoryException;
import com.codingonapotato.illuminactivity.category.exception.DuplicateCategoryException;
import com.codingonapotato.illuminactivity.category.exception.InactiveCategoryException;
import com.codingonapotato.illuminactivity.category.exception.InvalidColourException;
import com.codingonapotato.illuminactivity.category.exception.InvalidNameException;
import com.codingonapotato.illuminactivity.rest.dto.ErrorDTO;
import com.codingonapotato.illuminactivity.rest.exception.InvalidRequestException;
import com.codingonapotato.illuminactivity.rest.exception.ResourceNotFoundException;
import com.codingonapotato.illuminactivity.usage.exception.DuplicateUsageException;
import com.codingonapotato.illuminactivity.usage.exception.UsageDateTimeException;

/**
 * Translates exceptions into {"error": message} responses without exposing implementation details
 */
@RestControllerAdvice
public class RestExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(RestExceptionHandler.class);
    private static final String UNEXPECTED_ERROR_MESSAGE = "An unexpected error occurred";
    private static final String MALFORMED_BODY_MESSAGE = "Malformed request body";
    private static final String UNKNOWN_ID_MESSAGE = "No resource exists with the supplied id";

    @ExceptionHandler({
        InvalidRequestException.class,
        DuplicateApplicationException.class,
        DuplicateApplicationCategoryException.class,
        InactiveApplicationCategoryException.class,
        DuplicateCategoryException.class,
        InactiveCategoryException.class,
        InvalidColourException.class,
        InvalidNameException.class,
        DuplicateUsageException.class,
        UsageDateTimeException.class
    })
    public ResponseEntity<Object> handleInvalidRequest(RuntimeException exception) {
        return createResponse(HttpStatus.BAD_REQUEST, HttpHeaders.EMPTY, exception.getMessage());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Object> handleResourceNotFound(ResourceNotFoundException exception) {
        return createResponse(HttpStatus.NOT_FOUND, HttpHeaders.EMPTY, exception.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedException(Exception exception) {
        LOGGER.error("Unexpected exception while handling a request", exception);
        return createResponse(HttpStatus.INTERNAL_SERVER_ERROR, HttpHeaders.EMPTY, UNEXPECTED_ERROR_MESSAGE);
    }

    /**
     * Reached when a request body cannot be converted to its DTO. The cause names internal classes, so it is only logged
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        LOGGER.warn("Could not read request body: {}", exception.getMostSpecificCause().getMessage());
        return createResponse(status, headers, MALFORMED_BODY_MESSAGE);
    }

    /**
     * Reached when a request body violates the Bean Validation constraints of its DTO
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return createResponse(status, headers, describeViolations(exception.getAllErrors()));
    }

    /**
     * Reached when an element of a request body array is null or violates the Bean Validation constraints of its DTO
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return createResponse(status, headers, describeViolations(exception.getAllErrors()));
    }

    /**
     * An id in the URL that is not a valid id cannot belong to any resource
     */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (exception instanceof MethodArgumentTypeMismatchException mismatch
                && mismatch.getParameter().hasParameterAnnotation(PathVariable.class))
            return createResponse(HttpStatus.NOT_FOUND, headers, UNKNOWN_ID_MESSAGE);
        return createResponse(status, headers, String.format("'%s' has an invalid value", exception.getPropertyName()));
    }

    /**
     * All remaining Spring MVC exceptions (unsupported method, unknown URL, etc.) end up here
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        if (statusCode.is5xxServerError())
            LOGGER.error("Unexpected exception while handling a request", exception);

        HttpStatus status = HttpStatus.resolve(statusCode.value());
        String message = status == null || status.is5xxServerError() ? UNEXPECTED_ERROR_MESSAGE : status.getReasonPhrase();
        return createResponse(statusCode, headers, message);
    }

    private static String describeViolations(List<? extends MessageSourceResolvable> errors) {
        return errors.stream()
            .map(error -> error instanceof FieldError fieldError
                ? String.format("'%s' %s", fieldError.getField(), error.getDefaultMessage())
                : String.format("Array element %s", error.getDefaultMessage()))
            .distinct()
            .sorted()
            .collect(Collectors.joining(", "));
    }

    private static ResponseEntity<Object> createResponse(HttpStatusCode status, HttpHeaders headers, String message) {
        return ResponseEntity.status(status)
            .headers(headers)
            .contentType(MediaType.APPLICATION_JSON)
            .body(new ErrorDTO(message));
    }
}
