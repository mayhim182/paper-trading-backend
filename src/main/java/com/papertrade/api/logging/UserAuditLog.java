package com.papertrade.api.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class UserAuditLog {

    private static final Logger log = LoggerFactory.getLogger(UserAuditLog.class);

    public void userOnboarded(Long userId, String username, Long onboardedByAdminId) {
        log.info(
                "event=user.onboarded userId={} username={} onboardedBy={}",
                userId,
                username,
                onboardedByAdminId);
    }

    public void registrationRejected(String username, String reason) {
        log.warn("event=user.registration.rejected username={} reason={}", username, reason);
    }
}
