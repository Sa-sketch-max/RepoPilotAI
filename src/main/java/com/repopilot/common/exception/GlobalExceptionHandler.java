package com.repopilot.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;
import java.util.Locale;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleInvalidUrl(
            IllegalArgumentException ex) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid GitHub repository URL"
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Repository URL is required"
        );
    }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<ErrorResponse> handleGitHubError(
            RestClientResponseException ex) {

        int status = ex.getStatusCode().value();

        if (status == 404) {
            return buildResponse(
                    HttpStatus.NOT_FOUND,
                    "GitHub repository not found or inaccessible"
            );
        }

        HttpHeaders headers = ex.getResponseHeaders();

        boolean rateLimited = status == 429 ||
                (status == 403 &&
                        ((headers != null &&
                                ("0".equals(headers.getFirst("x-ratelimit-remaining"))
                                        || headers.containsHeader("Retry-After")))
                                || ex.getResponseBodyAsString()
                                .toLowerCase(Locale.ROOT)
                                .contains("rate limit")));

        if (rateLimited) {
            return buildResponse(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "GitHub API rate limit exceeded"
            );
        }

        return buildResponse(
                HttpStatus.BAD_GATEWAY,
                "GitHub API request failed"
        );
    }

    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<ErrorResponse> handleConnectionError(
            RestClientException ex) {

        return buildResponse(
                HttpStatus.BAD_GATEWAY,
                "Unable to communicate with GitHub"
        );
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status, String message) {

        ErrorResponse response = new ErrorResponse(
                status.value(),
                message,
                Instant.now()
        );

        return ResponseEntity.status(status).body(response);
    }
}