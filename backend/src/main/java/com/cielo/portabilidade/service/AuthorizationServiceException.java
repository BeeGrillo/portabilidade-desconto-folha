package com.cielo.portabilidade.service;

public class AuthorizationServiceException extends RuntimeException {

    public AuthorizationServiceException(String message) {
        super(message);
    }

    public AuthorizationServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
