package br.edu.unipampa.imovato.transacional.handler;

import br.edu.unipampa.imovato.transacional.exceptions.BadRequestException;
import br.edu.unipampa.imovato.transacional.exceptions.BadRequestExceptionDetails;
import br.edu.unipampa.imovato.transacional.exceptions.ValidationExceptionDetails;
import br.edu.unipampa.imovato.transacional.exceptions.InviteBadRequestException;
import br.edu.unipampa.imovato.transacional.exceptions.InviteNotFoundException;
import br.edu.unipampa.imovato.transacional.exceptions.InviteConflictException;
import br.edu.unipampa.imovato.transacional.exceptions.InviteForbiddenException;
import br.edu.unipampa.imovato.transacional.exceptions.BookingConflictException;
import br.edu.unipampa.imovato.transacional.exceptions.BookingForbiddenException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ControllerAdvice
public class RestExceptionHandler {
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<BadRequestExceptionDetails> handlerBadRequestExceptionDetails(BadRequestException exception) {
        return new ResponseEntity<>(
                BadRequestExceptionDetails.builder()
                        .timestamp(LocalDateTime.now())
                        .status(HttpStatus.BAD_REQUEST.value())
                        .title("Bad Request Exception, Check the Documentation")
                        .details(exception.getMessage())
                        .developerMessage(exception.getClass().getName())
                        .build(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationExceptionDetails> handlerMethodArgumentNotValidException(
            MethodArgumentNotValidException exception) {
        List<FieldError> fieldErrors = exception.getBindingResult().getFieldErrors();
        String fields = fieldErrors.stream().map(error -> error.getField()).collect(Collectors.joining(", "));
        String fieldsMessage = fieldErrors.stream().map(error -> error.getField()).collect(Collectors.joining(", "));

        return new ResponseEntity<>(
                ValidationExceptionDetails.builder()
                        .timestamp(LocalDateTime.now())
                        .status(HttpStatus.BAD_REQUEST.value())
                        .title("Bad Request Exception, Invalid Fields")
                        .details("Check the field(s) error")
                        .developerMessage(exception.getClass().getName())
                        .fields(fields)
                        .fieldsMessage(fieldsMessage)
                        .build(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(InviteBadRequestException.class)
    public ResponseEntity<Map<String, String>> handleInviteBadRequestException(InviteBadRequestException exception) {
        return new ResponseEntity<>(Map.of("message", exception.getMessage()), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(InviteNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleInviteNotFoundException(InviteNotFoundException exception) {
        return new ResponseEntity<>(Map.of("message", exception.getMessage()), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(InviteConflictException.class)
    public ResponseEntity<Map<String, String>> handleInviteConflictException(InviteConflictException exception) {
        return new ResponseEntity<>(Map.of("message", exception.getMessage()), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(InviteForbiddenException.class)
    public ResponseEntity<Map<String, String>> handleInviteForbiddenException(InviteForbiddenException exception) {
        return new ResponseEntity<>(Map.of("message", exception.getMessage()), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(BookingConflictException.class)
    public ResponseEntity<Map<String, String>> handleBookingConflictException(BookingConflictException exception) {
        return new ResponseEntity<>(Map.of("message", exception.getMessage()), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(BookingForbiddenException.class)
    public ResponseEntity<Map<String, String>> handleBookingForbiddenException(BookingForbiddenException exception) {
        return new ResponseEntity<>(Map.of("message", exception.getMessage()), HttpStatus.FORBIDDEN);
    }
}
