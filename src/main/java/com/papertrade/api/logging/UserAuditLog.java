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

    public void userUpdated(Long userId, Long updatedByAdminId, String updatedFields) {
        log.info(
                "event=user.updated userId={} updatedBy={} fields={}",
                userId,
                updatedByAdminId,
                updatedFields);
    }

    public void userViewed(Long userId, Long requestedByAdminId) {
        log.info("event=user.viewed userId={} requestedBy={}", userId, requestedByAdminId);
    }

    public void usersListed(Long requestedByAdminId, int page, int size, long totalElements, int filterCount) {
        log.info(
                "event=user.list requestedBy={} page={} size={} totalElements={} filterCount={}",
                requestedByAdminId,
                page,
                size,
                totalElements,
                filterCount);
    }
}
