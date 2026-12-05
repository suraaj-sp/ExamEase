package com.examease.exception;

public class CapacityOverflowException extends RuntimeException {
    public CapacityOverflowException(String message) {
        super(message);
    }
}
