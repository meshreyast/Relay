package com.relay.backend.exception;

import com.relay.backend.entity.ApiErrorResponse;
import com.relay.backend.entity.ErrorDetail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Locale;

// The parent class handles Spring's own exceptions (unknown route, wrong method,
// unreadable body and so on) and keeps the status each one carries.
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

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
        log.error("Unexpected API error occurred", ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(unexpectedError());
    }

    // Every Spring exception handled by the parent class ends up here.
    // Replace Spring's default body with our error shape; keep its status and headers.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode statusCode, WebRequest request) {

        ApiErrorResponse response;
        if (statusCode.is5xxServerError()) {
            log.error("Unexpected API error occurred", ex);
            response = unexpectedError();
        } else {
            // Most Spring exceptions carry their own detail text. The rest arrive with it in body.
            Object problem = ex instanceof ErrorResponse errorResponse ? errorResponse.getBody() : body;
            response = clientError(problem, statusCode);
        }

        return super.handleExceptionInternal(ex, response, headers, statusCode, request);
    }

    private static ApiErrorResponse clientError(Object problem, HttpStatusCode statusCode) {
        HttpStatus status = HttpStatus.resolve(statusCode.value());

        // For example 405 METHOD_NOT_ALLOWED becomes "method_not_allowed".
        String code = status == null ? "request_error" : status.name().toLowerCase(Locale.ROOT);

        // ProblemDetail is Spring's default error body. Its detail text is written for the caller.
        String message = problem instanceof ProblemDetail detail && detail.getDetail() != null
                ? detail.getDetail()
                : "The request could not be processed.";

        return new ApiErrorResponse(new ErrorDetail(message, code));
    }

    private static ApiErrorResponse unexpectedError() {
        return new ApiErrorResponse(
                new ErrorDetail(
                        "An unexpected error occurred. Please try again.",
                        "internal_server_error"
                )
        );
    }
}
