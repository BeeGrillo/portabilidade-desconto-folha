package com.cielo.portabilidade.service;

public class InvalidOperationRequestException extends RuntimeException {

    public InvalidOperationRequestException(String message) {
        super(message);
    }
}
