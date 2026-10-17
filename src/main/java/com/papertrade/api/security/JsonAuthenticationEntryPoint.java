package com.papertrade.api.security;

import com.papertrade.api.logging.RequestLogContext;
import com.papertrade.api.logging.SecurityAuditLog;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Component
public class JsonAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final SecurityAuditLog securityAuditLog;

    public JsonAuthenticationEntryPoint(SecurityAuditLog securityAuditLog) {
        this.securityAuditLog = securityAuditLog;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException {
        securityAuditLog.unauthenticatedAccess(RequestLogContext.method(request), RequestLogContext.path(request));
        SecurityResponseWriter.writeUnauthorized(response);
    }
}
