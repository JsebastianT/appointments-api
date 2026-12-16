package com.jsebastiant.appointments.common;

/** The request breaks a scheduling rule, for example booking outside clinic hours. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
