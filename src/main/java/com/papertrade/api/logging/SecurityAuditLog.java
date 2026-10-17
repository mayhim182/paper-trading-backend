package com.papertrade.api.logging;

import com.papertrade.api.enums.JwtRejectionReason;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Component;

@Component
public class SecurityAuditLog {

    private static final Logger log = LoggerFactory.getLogger(SecurityAuditLog.class);

    public void loginSucceeded(Long userId, String username) {
        log.info("event=auth.login.succeeded userId={} username={}", userId, username);
    }

    public void loginFailed(String username, String reason) {
        log.warn("event=auth.login.failed username={} reason={}", username, reason);
    }

    public void logoutSucceeded(Long userId, String username) {
        log.info("event=auth.logout.succeeded userId={} username={}", userId, username);
    }

    public void logoutRejected(String reason) {
        log.warn("event=auth.logout.rejected reason={}", reason);
    }

    public void jwtRejected(JwtRejectionReason reason, String httpMethod, String path, String username) {
        if (reason == JwtRejectionReason.UNEXPECTED_ERROR) {
            return;
        }
        if (reason == JwtRejectionReason.USER_NOT_FOUND) {
            if (username == null) {
                log.warn("event=auth.jwt.rejected reason={} method={} path={}", reason, httpMethod, path);
            } else {
                log.warn(
                        "event=auth.jwt.rejected reason={} method={} path={} username={}",
                        reason,
                        httpMethod,
                        path,
                        username);
            }
            return;
        }
        if (username == null) {
            log.debug("event=auth.jwt.rejected reason={} method={} path={}", reason, httpMethod, path);
            return;
        }
        log.debug(
                "event=auth.jwt.rejected reason={} method={} path={} username={}",
                reason,
                httpMethod,
                path,
                username);
    }

    public void unauthenticatedAccess(String httpMethod, String path) {
        log.debug("event=auth.unauthenticated method={} path={}", httpMethod, path);
    }

    public void accessDenied(String httpMethod, String path, String username) {
        log.warn("event=auth.access.denied method={} path={} username={}", httpMethod, path, username);
    }

    public void unexpectedJwtAuthenticationError(Throwable cause) {
        log.error("event=auth.jwt.error reason=unexpected_error", cause);
    }

    public static String loginFailureReason(AuthenticationException exception) {
        if (exception instanceof BadCredentialsException) {
            return "invalid_credentials";
        }
        if (exception instanceof DisabledException) {
            return "account_disabled";
        }
        if (exception instanceof LockedException) {
            return "account_locked";
        }
        if (exception instanceof AccountExpiredException) {
            return "account_expired";
        }
        if (exception instanceof CredentialsExpiredException) {
            return "credentials_expired";
        }
        return "authentication_failed";
    }
}
