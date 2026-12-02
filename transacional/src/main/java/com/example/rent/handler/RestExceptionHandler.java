package com.example.rent.handler;

import com.example.rent.exceptions.BadRequestException;
import com.example.rent.exceptions.BadRequestExceptionDetails;
import com.example.rent.exceptions.ValidationExceptionDetails;
import com.example.rent.exceptions.InviteBadRequestException;
import com.example.rent.exceptions.InviteNotFoundException;
import com.example.rent.exceptions.InviteConflictException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import com.example.rent.dto.ErrorResponse;
import com.example.rent.exceptions.AccommodationUnavailableException;
import com.example.rent.exceptions.BusinessException;
import com.example.rent.exceptions.ResourceNotFoundException;
import com.example.rent.exceptions.ValidateRegisterException;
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
        String fields = fieldErrors.stream().map(FieldError::getField).collect(Collectors.joining(", "));
        String fieldsMessage = fieldErrors.stream().map(FieldError::getField).collect(Collectors.joining(", "));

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

    @ExceptionHandler(ValidateRegisterException.class)
    public ResponseEntity<ErrorResponse> handleValidateRegisterException(ValidateRegisterException exception) {
        return erro(exception.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(AccommodationUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleAccommodationUnavailableException(AccommodationUnavailableException exception) {
        return erro(exception.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException exception) {
        return erro(exception.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFoundException(ResourceNotFoundException exception) {
        return erro(exception.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException exception) {
        return erro(exception.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<ErrorResponse> handleSecurityException(SecurityException exception) {
        return erro(exception.getMessage(), HttpStatus.FORBIDDEN);
    }

    private ResponseEntity<ErrorResponse> erro(String mensagem, HttpStatus status) {
        return new ResponseEntity<>(new ErrorResponse(mensagem, LocalDateTime.now()), status);
    }
}
