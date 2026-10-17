package com.papertrade.api.logging;

import jakarta.servlet.http.HttpServletRequest;

public final class RequestLogContext {

    private RequestLogContext() {}

    public static String method(HttpServletRequest request) {
        return request.getMethod();
    }

    public static String path(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
