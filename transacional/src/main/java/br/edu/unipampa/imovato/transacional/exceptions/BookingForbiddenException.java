package br.edu.unipampa.imovato.transacional.exceptions;

public class BookingForbiddenException extends RuntimeException {

    public BookingForbiddenException(String message) {
        super(message);
    }
}
