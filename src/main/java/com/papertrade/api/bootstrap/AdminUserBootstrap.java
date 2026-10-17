package com.papertrade.api.bootstrap;

import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.enums.Role;
import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminUserBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminUserBootstrap.class);

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final PaperTradeProperties properties;

    public AdminUserBootstrap(
            UserRepository userRepository,
            UserProfileRepository userProfileRepository,
            PasswordEncoder passwordEncoder,
            PaperTradeProperties properties) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        var adminConfig = properties.getBootstrap().getAdmin();
        User admin = new User();
        admin.setUsername(adminConfig.getUsername());
        admin.setPassword(passwordEncoder.encode(adminConfig.getPassword()));
        admin.setRole(Role.ADMIN);
        admin.setOnboardingDate(Instant.now());
        admin = userRepository.save(admin);

        UserProfile profile = new UserProfile();
        profile.setUser(admin);
        profile.setFirstName("System");
        profile.setLastName("Admin");
        profile.setDateOfBirth(LocalDate.of(1999, 11, 14));
        profile.setStatus(UserStatus.active);
        userProfileRepository.save(profile);
        log.info("event=bootstrap.admin.created userId={} username={}", admin.getUserId(), admin.getUsername());
    }
}
