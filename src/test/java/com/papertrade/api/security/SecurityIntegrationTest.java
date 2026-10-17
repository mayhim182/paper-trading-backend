package com.papertrade.api.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.papertrade.api.enums.Role;
import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserProfileRepository userProfileRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void protectedEndpointWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/example"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Unauthorized"));
    }

    @Test
    void protectedEndpointWithMalformedBearerReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/example").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Unauthorized"));
    }

    @Test
    @Transactional
    void protectedEndpointWithUserRoleReturnsForbidden() throws Exception {
        User user = new User();
        user.setUsername("trader");
        user.setPassword(passwordEncoder.encode("password"));
        user.setRole(Role.USER);
        user.setOnboardingDate(Instant.now());
        user = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setStatus(UserStatus.active);
        profile.setFirstName("Trader");
        profile.setLastName("User");
        profile.setDateOfBirth(LocalDate.of(1990, 1, 1));
        userProfileRepository.save(profile);

        String token = jwtService.generateToken(user.getUserId(), user.getUsername(), user.getRole());

        mockMvc.perform(get("/api/example").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Forbidden"));
    }

    @Test
    void loginWithInvalidBearerStillSucceedsWhenCredentialsValid() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .header("Authorization", "Bearer not-a-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }
}
