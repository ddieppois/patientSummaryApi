package com.phsa.phsalrasmartfhirpatientsummaryapi.exceptions;

public class InvalidEmrResourceRequestException extends RuntimeException {

    public InvalidEmrResourceRequestException(String message) {
        super(message);
    }

    public InvalidEmrResourceRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}
