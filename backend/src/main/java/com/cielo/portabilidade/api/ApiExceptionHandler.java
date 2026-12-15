package com.cielo.portabilidade.api;

import com.cielo.portabilidade.service.AuthorizationServiceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(AuthorizationServiceException.class)
    public ResponseEntity<ApiError> handleAuthorizationServiceException(
            AuthorizationServiceException exception
    ) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ApiError(exception.getMessage()));
    }

    public record ApiError(String erro) {
    }
}
