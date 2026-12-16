package com.jsebastiant.appointments.common;

/** The request is valid but clashes with existing data, for example a double booking. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
