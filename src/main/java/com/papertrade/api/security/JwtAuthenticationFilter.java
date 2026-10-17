package com.papertrade.api.security;

import com.papertrade.api.enums.JwtRejectionReason;
import com.papertrade.api.logging.RequestLogContext;
import com.papertrade.api.logging.SecurityAuditLog;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.SecurityException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final JwtRevocationService jwtRevocationService;
    private final AppUserDetailsService userDetailsService;
    private final AccountStatusVerifier accountStatusVerifier;
    private final AuthenticationEntryPoint authenticationEntryPoint;
    private final RequestMatcher publicEndpointsMatcher;
    private final SecurityAuditLog securityAuditLog;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            JwtRevocationService jwtRevocationService,
            AppUserDetailsService userDetailsService,
            AccountStatusVerifier accountStatusVerifier,
            AuthenticationEntryPoint authenticationEntryPoint,
            @Qualifier("publicEndpointsMatcher") RequestMatcher publicEndpointsMatcher,
            SecurityAuditLog securityAuditLog) {
        this.jwtService = jwtService;
        this.jwtRevocationService = jwtRevocationService;
        this.userDetailsService = userDetailsService;
        this.accountStatusVerifier = accountStatusVerifier;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.publicEndpointsMatcher = publicEndpointsMatcher;
        this.securityAuditLog = securityAuditLog;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String jwt = authHeader.substring(7).trim();
        if (jwt.isEmpty()) {
            rejectBearerToken(request, response, filterChain, JwtRejectionReason.EMPTY_BEARER, null);
            return;
        }

        String username = null;
        try {
            if (SecurityContextHolder.getContext().getAuthentication() != null) {
                filterChain.doFilter(request, response);
                return;
            }

            username = jwtService.extractUsername(jwt);
            AppUserDetails userDetails = (AppUserDetails) userDetailsService.loadUserByUsername(username);
            accountStatusVerifier.verify(userDetails);
            if (!jwtService.isTokenValid(jwt, userDetails) || jwtRevocationService.isTokenRevoked(jwt)) {
                rejectBearerToken(request, response, filterChain, JwtRejectionReason.INVALID_OR_REVOKED, username);
                return;
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (ExpiredJwtException ex) {
            rejectBearerToken(request, response, filterChain, JwtRejectionReason.EXPIRED, username);
        } catch (MalformedJwtException | UnsupportedJwtException ex) {
            rejectBearerToken(request, response, filterChain, JwtRejectionReason.MALFORMED, username);
        } catch (SecurityException ex) {
            rejectBearerToken(request, response, filterChain, JwtRejectionReason.INVALID_SIGNATURE, username);
        } catch (JwtException ex) {
            rejectBearerToken(request, response, filterChain, JwtRejectionReason.INVALID_CLAIMS, username);
        } catch (UsernameNotFoundException ex) {
            rejectBearerToken(request, response, filterChain, JwtRejectionReason.USER_NOT_FOUND, username);
        } catch (DisabledException ex) {
            rejectBearerToken(request, response, filterChain, JwtRejectionReason.ACCOUNT_DISABLED, username);
        } catch (LockedException ex) {
            rejectBearerToken(request, response, filterChain, JwtRejectionReason.ACCOUNT_LOCKED, username);
        } catch (AccountExpiredException | CredentialsExpiredException ex) {
            rejectBearerToken(request, response, filterChain, JwtRejectionReason.ACCOUNT_OR_CREDENTIALS_EXPIRED, username);
        } catch (Exception ex) {
            securityAuditLog.unexpectedJwtAuthenticationError(ex);
            rejectBearerToken(request, response, filterChain, JwtRejectionReason.UNEXPECTED_ERROR, username);
        }
    }

    private void rejectBearerToken(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain,
            JwtRejectionReason reason,
            String username)
            throws IOException, ServletException {
        securityAuditLog.jwtRejected(reason, RequestLogContext.method(request), RequestLogContext.path(request), username);
        SecurityContextHolder.clearContext();
        if (publicEndpointsMatcher.matches(request)) {
            filterChain.doFilter(request, response);
            return;
        }
        authenticationEntryPoint.commence(request, response, new BadCredentialsException("Bearer token authentication failed"));
    }
}
