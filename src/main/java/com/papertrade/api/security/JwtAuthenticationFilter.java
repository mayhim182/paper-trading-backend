package com.papertrade.api.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SecurityException;
import io.jsonwebtoken.UnsupportedJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final JwtRevocationService jwtRevocationService;
    private final AppUserDetailsService userDetailsService;
    private final AccountStatusVerifier accountStatusVerifier;
    private final AuthenticationEntryPoint authenticationEntryPoint;
    private final RequestMatcher publicEndpointsMatcher;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            JwtRevocationService jwtRevocationService,
            AppUserDetailsService userDetailsService,
            AccountStatusVerifier accountStatusVerifier,
            AuthenticationEntryPoint authenticationEntryPoint,
            @Qualifier("publicEndpointsMatcher") RequestMatcher publicEndpointsMatcher) {
        this.jwtService = jwtService;
        this.jwtRevocationService = jwtRevocationService;
        this.userDetailsService = userDetailsService;
        this.accountStatusVerifier = accountStatusVerifier;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.publicEndpointsMatcher = publicEndpointsMatcher;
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
            rejectBearerToken(request, response, filterChain);
            return;
        }

        try {
            if (SecurityContextHolder.getContext().getAuthentication() != null) {
                filterChain.doFilter(request, response);
                return;
            }

            String username = jwtService.extractUsername(jwt);
            AppUserDetails userDetails = (AppUserDetails) userDetailsService.loadUserByUsername(username);
            accountStatusVerifier.verify(userDetails);
            if (!jwtService.isTokenValid(jwt, userDetails) || jwtRevocationService.isTokenRevoked(jwt)) {
                log.debug("JWT rejected for user '{}': invalid, expired, or revoked token", username);
                rejectBearerToken(request, response, filterChain);
                return;
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (ExpiredJwtException ex) {
            log.debug("Expired JWT rejected");
            rejectBearerToken(request, response, filterChain);
        } catch (MalformedJwtException | UnsupportedJwtException ex) {
            log.debug("Malformed JWT rejected");
            rejectBearerToken(request, response, filterChain);
        } catch (SecurityException ex) {
            log.debug("JWT signature validation failed");
            rejectBearerToken(request, response, filterChain);
        } catch (JwtException ex) {
            log.debug("JWT rejected");
            rejectBearerToken(request, response, filterChain);
        } catch (UsernameNotFoundException ex) {
            log.warn("JWT rejected: subject user not found");
            rejectBearerToken(request, response, filterChain);
        } catch (DisabledException ex) {
            log.debug("JWT rejected: account disabled");
            rejectBearerToken(request, response, filterChain);
        } catch (LockedException ex) {
            log.debug("JWT rejected: account locked");
            rejectBearerToken(request, response, filterChain);
        } catch (AccountExpiredException | CredentialsExpiredException ex) {
            log.debug("JWT rejected: account or credentials expired");
            rejectBearerToken(request, response, filterChain);
        } catch (Exception ex) {
            log.error("Unexpected error during JWT authentication", ex);
            rejectBearerToken(request, response, filterChain);
        }
    }

    private void rejectBearerToken(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws IOException, ServletException {
        SecurityContextHolder.clearContext();
        if (publicEndpointsMatcher.matches(request)) {
            filterChain.doFilter(request, response);
            return;
        }
        authenticationEntryPoint.commence(request, response, new BadCredentialsException("Bearer token authentication failed"));
    }
}
