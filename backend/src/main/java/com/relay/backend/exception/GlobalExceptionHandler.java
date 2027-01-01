package com.relay.backend.exception;

import com.relay.backend.entity.ApiErrorResponse;
import com.relay.backend.entity.ErrorDetail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // handle all custom API exceptions
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiErrorResponse> handleApiException(ApiException ex) {
        ApiErrorResponse response = new ApiErrorResponse(new ErrorDetail(ex.getMessage(), ex.getCode()));

        return ResponseEntity.status(ex.getStatus()).body(response);
    }

    // Fallback for unexpected exceptions
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedExceptions(Exception ex) {

        // log the actual exception internally
        logger.error("Unexpected API error occurred", ex);

        ApiErrorResponse response = new ApiErrorResponse(
                new ErrorDetail(
                        "An unexpected error occurred. Please try again.",
                        "internal_server_error"
                )
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
