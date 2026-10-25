package com.papertrade.api.exception;

public class InvalidLeaderboardQueryException extends RuntimeException {

    public InvalidLeaderboardQueryException(String message) {
        super(message);
    }
}
