package com.papertrade.api.exception;

public class InvalidBrokerageException extends RuntimeException {

    public InvalidBrokerageException(String message) {
        super(message);
    }
}
