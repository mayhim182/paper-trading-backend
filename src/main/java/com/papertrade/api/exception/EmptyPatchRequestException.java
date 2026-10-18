package com.papertrade.api.exception;

public class EmptyPatchRequestException extends RuntimeException {

    public EmptyPatchRequestException() {
        super("At least one field must be provided");
    }
}
