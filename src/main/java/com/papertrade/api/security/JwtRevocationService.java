package com.papertrade.api.security;

import com.papertrade.api.domain.RevokedJwt;
import com.papertrade.api.exception.InvalidLogoutTokenException;
import com.papertrade.api.repository.RevokedJwtRepository;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JwtRevocationService {

    private static final Logger log = LoggerFactory.getLogger(JwtRevocationService.class);

    private final JwtService jwtService;
    private final RevokedJwtRepository revokedJwtRepository;

    public JwtRevocationService(JwtService jwtService, RevokedJwtRepository revokedJwtRepository) {
        this.jwtService = jwtService;
        this.revokedJwtRepository = revokedJwtRepository;
    }

    public boolean isTokenRevoked(String token) {
        String jti = jwtService.extractTokenId(token);
        if (jti == null || jti.isBlank()) {
            return true;
        }
        return revokedJwtRepository.existsById(jti);
    }

    @Transactional
    public void revokeToken(String token) {
        String jti = jwtService.extractTokenId(token);
        if (jti == null || jti.isBlank()) {
            log.warn("Logout rejected: token is missing a token id");
            throw new InvalidLogoutTokenException();
        }
        if (revokedJwtRepository.existsById(jti)) {
            return;
        }

        Instant expiresAt = jwtService.extractExpiration(token);
        RevokedJwt revoked = new RevokedJwt();
        revoked.setJti(jti);
        revoked.setExpiresAt(expiresAt);
        revoked.setRevokedAt(Instant.now());
        revokedJwtRepository.save(revoked);
        log.info("JWT revoked");
    }
}
