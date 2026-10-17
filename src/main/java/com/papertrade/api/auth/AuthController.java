package com.papertrade.api.auth;

import com.papertrade.api.constant.ApplicationConstants;
import com.papertrade.api.security.AppUserDetails;
import com.papertrade.api.security.BearerTokenResolver;
import com.papertrade.api.security.JwtRevocationService;
import com.papertrade.api.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtRevocationService jwtRevocationService;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            JwtRevocationService jwtRevocationService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.jwtRevocationService = jwtRevocationService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {

        Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.username(), request.password()));

        AppUserDetails principal = (AppUserDetails) authentication.getPrincipal();
        String token = jwtService.generateToken(principal.getUser().getUserId(), principal.getUsername(), principal.getRole());

        return ResponseEntity.ok(new LoginResponse(
                principal.getUser().getUserId(),
                principal.getUsername(),
                principal.getRole(),
                token,
                ApplicationConstants.BEARER,
                jwtService.getExpirationSeconds()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        String token = BearerTokenResolver.resolveRequired(authorizationHeader);
        jwtRevocationService.revokeToken(token);
        return ResponseEntity.noContent().build();
    }
}
