package br.edu.unipampa.imovato.cadastral.exceptions;

public class ValidateRegisterException extends RuntimeException{
    private static final long serialVersionUID = -1380883678454941587L;

    public ValidateRegisterException(String message) {
        super(message);
    }
}
