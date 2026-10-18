package com.papertrade.api.service;

import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.Role;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.exception.DuplicateUsernameException;
import com.papertrade.api.logging.UserAuditLog;
import com.papertrade.api.model.RegisterUserRequest;
import com.papertrade.api.model.RegisterUserResponse;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserRepository;
import java.time.Instant;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserRegistrationService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserAuditLog userAuditLog;

    public UserRegistrationService(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            PasswordEncoder passwordEncoder,
            UserAuditLog userAuditLog) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.userAuditLog = userAuditLog;
    }

    @Transactional
    public RegisterUserResponse register(RegisterUserRequest request, Long onboardedByAdminId) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            userAuditLog.registrationRejected(username, "username_taken");
            throw new DuplicateUsernameException(username);
        }

        Instant onboardingDate = Instant.now();
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(Role.USER);
        user.setOnboardedBy(onboardedByAdminId);
        user.setOnboardingDate(onboardingDate);
        user = userRepository.save(user);

        UserStatus status = request.status() != null ? request.status() : UserStatus.active;
        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setFirstName(request.firstName().trim());
        profile.setLastName(request.lastName().trim());
        profile.setDateOfBirth(request.dateOfBirth());
        profile.setContactNumber(normalizeOptional(request.contactNumber()));
        profile.setEmail(normalizeOptional(request.email()));
        profile.setStatus(status);
        userProfileRepository.save(profile);

        userAuditLog.userOnboarded(user.getUserId(), user.getUsername(), onboardedByAdminId);

        return new RegisterUserResponse(
                user.getUserId(),
                user.getUsername(),
                user.getRole(),
                user.getOnboardedBy(),
                user.getOnboardingDate(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getDateOfBirth(),
                profile.getContactNumber(),
                profile.getEmail(),
                profile.getStatus());
    }

    private static String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
