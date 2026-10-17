package com.papertrade.api.security;

import com.papertrade.api.logging.RequestLogContext;
import com.papertrade.api.logging.SecurityAuditLog;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
public class JsonAccessDeniedHandler implements AccessDeniedHandler {

    private final SecurityAuditLog securityAuditLog;

    public JsonAccessDeniedHandler(SecurityAuditLog securityAuditLog) {
        this.securityAuditLog = securityAuditLog;
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException)
            throws IOException {
        securityAuditLog.accessDenied(
                RequestLogContext.method(request),
                RequestLogContext.path(request),
                resolveUsername());
        SecurityResponseWriter.writeForbidden(response);
    }

    private static String resolveUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return "anonymous";
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof AppUserDetails userDetails) {
            return userDetails.getUsername();
        }
        return "unknown";
    }
}
