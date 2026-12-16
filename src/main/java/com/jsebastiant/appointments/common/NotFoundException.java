package com.jsebastiant.appointments.common;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String resource, Long id) {
        super(resource + " " + id + " was not found");
    }
}
