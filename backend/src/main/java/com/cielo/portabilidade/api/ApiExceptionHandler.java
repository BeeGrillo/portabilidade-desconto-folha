package com.cielo.portabilidade.api;

import com.cielo.portabilidade.service.AuthorizationServiceException;
import com.cielo.portabilidade.service.InvalidOperationRequestException;
import com.cielo.portabilidade.service.ResourceConflictException;
import com.cielo.portabilidade.service.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InvalidOperationRequestException.class)
    public ResponseEntity<ApiError> handleInvalidOperationRequestException(
            InvalidOperationRequestException exception
    ) {
        return ResponseEntity.badRequest().body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(AuthorizationServiceException.class)
    public ResponseEntity<ApiError> handleAuthorizationServiceException(
            AuthorizationServiceException exception
    ) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleResourceNotFoundException(
            ResourceNotFoundException exception
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(ResourceConflictException.class)
    public ResponseEntity<ApiError> handleResourceConflictException(
            ResourceConflictException exception
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError(exception.getMessage()));
    }

    public record ApiError(String erro) {
    }
}
