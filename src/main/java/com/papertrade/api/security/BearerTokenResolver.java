package com.papertrade.api.security;

import com.papertrade.api.exception.MissingBearerTokenException;

public final class BearerTokenResolver {

    private BearerTokenResolver() {}

    public static String resolveRequired(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new MissingBearerTokenException();
        }
        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new MissingBearerTokenException();
        }
        return token;
    }
}
