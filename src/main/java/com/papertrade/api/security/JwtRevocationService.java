package com.papertrade.api.security;

import com.papertrade.api.domain.RevokedJwt;
import com.papertrade.api.exception.InvalidLogoutTokenException;
import com.papertrade.api.logging.SecurityAuditLog;
import com.papertrade.api.repository.RevokedJwtRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JwtRevocationService {

    private final JwtService jwtService;
    private final RevokedJwtRepository revokedJwtRepository;
    private final SecurityAuditLog securityAuditLog;

    public JwtRevocationService(
            JwtService jwtService,
            RevokedJwtRepository revokedJwtRepository,
            SecurityAuditLog securityAuditLog) {
        this.jwtService = jwtService;
        this.revokedJwtRepository = revokedJwtRepository;
        this.securityAuditLog = securityAuditLog;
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
            securityAuditLog.logoutRejected("missing_token_id");
            throw new InvalidLogoutTokenException();
        }
        if (revokedJwtRepository.existsById(jti)) {
            return;
        }

        Long userId = jwtService.extractUserId(token);
        String username = jwtService.extractUsername(token);
        Instant expiresAt = jwtService.extractExpiration(token);
        RevokedJwt revoked = new RevokedJwt();
        revoked.setJti(jti);
        revoked.setExpiresAt(expiresAt);
        revoked.setRevokedAt(Instant.now());
        revokedJwtRepository.save(revoked);
        securityAuditLog.logoutSucceeded(userId, username);
    }
}
