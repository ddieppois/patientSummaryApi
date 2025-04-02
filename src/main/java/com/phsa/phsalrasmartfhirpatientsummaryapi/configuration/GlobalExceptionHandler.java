package com.phsa.phsalrasmartfhirpatientsummaryapi.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions.InvalidEmrResourceRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex) {
        log.error("Invalid value for parameter '{}': {}", ex.getName(), ex.getValue(), ex);

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", "Bad Request");
        errorResponse.put("message", String.format("Invalid value '%s' for parameter '%s'. Expected type: '%s'.",
                ex.getValue(), ex.getName(), ex.getRequiredType().getSimpleName()));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<Map<String, Object>> handleMissingRequestHeaderException(MissingRequestHeaderException ex) {
        log.error("Missing required request header: {}", ex.getHeaderName(), ex);

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", "Bad Request");
        errorResponse.put("message", String.format("The required header '%s' is missing. Please include it in your request.", ex.getHeaderName()));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        log.error("Invalid or missing request body: {}", ex.getMessage(), ex);

        // Customize the error message based on the exception's details
        String detailedMessage;
        if (ex.getMessage().contains("Required request body is missing")) {
            detailedMessage = "The request body is missing. Please provide a valid JSON payload.";
        } else if (ex.getMessage().contains("Could not read document")) {
            detailedMessage = "The request body contains malformed JSON. Please fix the syntax.";
        } else {
            detailedMessage = "The request body is invalid. Ensure the JSON matches the expected structure.";
        }

        // Build the error response
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", "Bad Request");
        errorResponse.put("message", detailedMessage);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    @ExceptionHandler(InvalidEmrResourceRequestException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidEmrResourceRequestException(InvalidEmrResourceRequestException ex) {
        log.error("Invalid EMR Resource Request: {}", ex.getMessage(), ex);

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", "Invalid EMR Resource Request");
        errorResponse.put("message", ex.getMessage());
        errorResponse.put("details", ex.getCause() != null ? ex.getCause().getMessage() : "N/A");

        try {
            ObjectMapper objectMapper = new ObjectMapper();
            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(errorResponse);
            log.error("Returning error response body: \n{}", json);
        } catch (Exception e) {
            log.warn("Failed to log error response as JSON", e);
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralException(Exception ex) {
        log.error("An unexpected error occurred: {}", ex.getMessage(), ex);

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", "Internal Server Error");
        errorResponse.put("message", "An unexpected error occurred. Please contact support if the issue persists.");

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }
}
