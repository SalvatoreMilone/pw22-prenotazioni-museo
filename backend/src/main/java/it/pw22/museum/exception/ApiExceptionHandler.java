package it.pw22.museum.exception;

import java.net.URI;
import java.util.Locale;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Creates a safe, consistent response for booking API errors. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /**
     * Describe a booking rule violation.
     *
     * @param exception the booking error
     * @return the HTTP problem details
     */
    @ExceptionHandler(BookingException.class)
    public ProblemDetail handleBookingException(BookingException exception) {
        return switch (exception.getReason()) {
            case VISIT_NOT_FOUND -> problem(
                    HttpStatus.NOT_FOUND, "Visita non trovata",
                    "La visita selezionata non esiste.", "VISIT_NOT_FOUND");
            case VISIT_CLOSED -> problem(
                    HttpStatus.CONFLICT, "Visita già iniziata",
                    "La visita selezionata è già iniziata.", "VISIT_CLOSED");
            case INSUFFICIENT_PLACES -> problem(
                    HttpStatus.CONFLICT, "Posti insufficienti",
                    "I posti disponibili sono insufficienti.", "INSUFFICIENT_PLACES");
            case INVALID_BOOKING_REFERENCE -> problem(
                    HttpStatus.BAD_REQUEST, "Riferimento non valido",
                    "Il riferimento della prenotazione deve essere un UUID minuscolo canonico.",
                    "INVALID_BOOKING_REFERENCE");
            case BOOKING_NOT_FOUND -> problem(
                    HttpStatus.NOT_FOUND, "Prenotazione non trovata",
                    "La prenotazione richiesta non esiste.", "BOOKING_NOT_FOUND");
        };
    }

    /**
     * Report an invalid or unreadable request body.
     *
     * @param exception the body read error
     * @param headers the response headers
     * @param status the HTTP status
     * @param request the web request
     * @return the error response, or null if the response is committed
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception, invalidRequest(), headers, status, request);
    }

    /**
     * Report request validation errors without exposing the submitted values.
     *
     * @param exception the validation error
     * @param headers the response headers
     * @param status the HTTP status
     * @param request the web request
     * @return the error response, or null if the response is committed
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception, invalidRequest(), headers, status, request);
    }

    /**
     * Report an unsupported request format.
     *
     * @param exception the media type error
     * @param headers the response headers
     * @param status the HTTP status
     * @param request the web request
     * @return the error response, or null if the response is committed
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleHttpMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail details = problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Formato non supportato",
                "Invia il corpo della richiesta nel formato application/json.", "UNSUPPORTED_MEDIA_TYPE");
        return handleExceptionInternal(exception, details, headers, status, request);
    }

    /**
     * Report an unexpected failure and log only its code and type.
     *
     * @param exception the unexpected error
     * @return the HTTP problem details
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpectedException(Exception exception) {
        LOGGER.error("Request failed: INTERNAL_ERROR ({})", exception.getClass().getName());
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Errore interno",
                "Il servizio non è riuscito a completare la richiesta.", "INTERNAL_ERROR");
    }

    /**
     * Create the shared response for invalid input.
     *
     * @return the HTTP problem details
     */
    private static ProblemDetail invalidRequest() {
        return problem(HttpStatus.BAD_REQUEST, "Richiesta non valida",
                "Verifica la visita, il numero di partecipanti, l’indirizzo e-mail e il telefono.",
                "INVALID_REQUEST");
    }

    /**
     * Set the standard fields and the API error code.
     *
     * @param status the HTTP status
     * @param title the brief error title
     * @param detail the user-facing explanation
     * @param code the stable API error code
     * @return the HTTP problem details
     */
    private static ProblemDetail problem(HttpStatus status, String title, String detail, String code) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        if (status == HttpStatus.CONFLICT) {
            problem.setType(URI.create("urn:pw22:error:" + code.toLowerCase(Locale.ROOT).replace('_', '-')));
        }
        problem.setTitle(title);
        problem.setProperty("code", code);
        return problem;
    }
}
