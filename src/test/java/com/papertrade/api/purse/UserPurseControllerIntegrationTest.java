package com.papertrade.api.purse;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.papertrade.api.enums.Role;
import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserPurseRepository;
import com.papertrade.api.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
class UserPurseControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserProfileRepository userProfileRepository;

    @Autowired
    private UserPurseRepository userPurseRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void getPurseSummaryAndTransactions() throws Exception {
        User client = createActiveUser("purse-api-client", Role.USER);
        seedPurseEntry(client.getUserId(), new BigDecimal("100.00"), new BigDecimal("100.00"));

        String token = adminToken();

        mockMvc.perform(get("/users/" + client.getUserId() + "/purse").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(client.getUserId()))
                .andExpect(jsonPath("$.username").value("purse-api-client"))
                .andExpect(jsonPath("$.currentBalance").value(100.00))
                .andExpect(jsonPath("$.transactionCount").value(1));

        mockMvc.perform(get("/users/" + client.getUserId() + "/purse/transactions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].transactionType").value("CASH_IN"))
                .andExpect(jsonPath("$[0].balance").value(100.00));
    }

    @Test
    void getPurseForUnknownUserReturnsNotFound() throws Exception {
        mockMvc.perform(get("/users/999999/purse").header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isNotFound());
    }

    @Test
    void postPurseTransactionCashInAndCashOut() throws Exception {
        User client = createActiveUser("purse-post-client", Role.USER);
        String token = adminToken();

        mockMvc.perform(post("/users/purse")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"userId\":"
                                        + client.getUserId()
                                        + ",\"transactionType\":\"CASH_IN\",\"amount\":50.00,\"comment\":\"seed\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(client.getUserId()))
                .andExpect(jsonPath("$.transactionType").value("CASH_IN"))
                .andExpect(jsonPath("$.balance").value(50.00))
                .andExpect(jsonPath("$.status").value("POSTED"));

        mockMvc.perform(post("/users/purse")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"userId\":"
                                        + client.getUserId()
                                        + ",\"transactionType\":\"CASH_OUT\",\"amount\":20.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(30.00));

        mockMvc.perform(get("/users/" + client.getUserId() + "/purse").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalance", closeTo(30.00, 0.001)))
                .andExpect(jsonPath("$.transactionCount").value(2));

        mockMvc.perform(get("/users/" + client.getUserId() + "/trades").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].transactionType").value("CASH_OUT"))
                .andExpect(jsonPath("$.content[1].transactionType").value("CASH_IN"));
    }

    @Test
    void postPurseTransactionRejectsInsufficientBalance() throws Exception {
        User client = createActiveUser("purse-post-insufficient", Role.USER);
        String token = adminToken();

        mockMvc.perform(post("/users/purse")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"userId\":"
                                        + client.getUserId()
                                        + ",\"transactionType\":\"CASH_OUT\",\"amount\":10.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Insufficient purse balance"));
    }

    private void seedPurseEntry(Long userId, BigDecimal amount, BigDecimal balance) {
        transactionTemplate.executeWithoutResult(status -> {
            var entry = new com.papertrade.api.domain.UserPurse();
            entry.setUserId(userId);
            entry.setInitiatorId(1L);
            entry.setTransactionId(UUID.randomUUID());
            entry.setTransactionType(com.papertrade.api.enums.PurseTransactionType.CASH_IN);
            entry.setAmount(amount);
            entry.setBalance(balance);
            entry.setComment("test");
            entry.setStatus(com.papertrade.api.enums.PurseEntryStatus.POSTED);
            entry.setUpdatedAt(Instant.now());
            userPurseRepository.save(entry);
        });
    }

    private String adminToken() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(loginResult.getResponse().getContentAsString(), "$.accessToken");
    }

    private User createActiveUser(String username, Role role) {
        return transactionTemplate.execute(status -> {
            User user = new User();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode("password"));
            user.setRole(role);
            user.setOnboardingDate(Instant.now());
            user = userRepository.save(user);

            UserProfile profile = new UserProfile();
            profile.setUser(user);
            profile.setFirstName("Test");
            profile.setLastName("User");
            profile.setDateOfBirth(LocalDate.of(1990, 1, 1));
            profile.setStatus(UserStatus.active);
            userProfileRepository.save(profile);
            return user;
        });
    }
}
