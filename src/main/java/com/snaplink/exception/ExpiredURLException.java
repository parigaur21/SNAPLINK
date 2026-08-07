package com.snaplink.exception;

public class ExpiredURLException extends RuntimeException {
    public ExpiredURLException(String message) {
        super(message);
    }
}
