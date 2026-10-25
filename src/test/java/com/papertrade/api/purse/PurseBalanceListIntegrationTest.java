package com.papertrade.api.purse;

import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.Role;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
class PurseBalanceListIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserProfileRepository userProfileRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void listBalancesWithPaginationAndBalanceFilter() throws Exception {
        User rich = createActiveUser("balance-list-rich", Role.USER);
        createActiveUser("balance-list-zero", Role.USER);
        String token = adminToken();

        mockMvc.perform(get("/users/purse")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][eq]", "balance-list-zero"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].currentBalance").value(0));

        mockMvc.perform(post("/users/purse")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"userId\":"
                                        + rich.getUserId()
                                        + ",\"transactionType\":\"CASH_IN\",\"amount\":100.00}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/users/purse")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "0")
                        .param("size", "10")
                        .param("filter[username][eq]", "balance-list-rich")
                        .param("filter[currentBalance][gte]", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].userId").value(rich.getUserId()))
                .andExpect(jsonPath("$.content[0].currentBalance", closeTo(100.0, 0.001)));
    }

    @Test
    void listBalancesWithUnknownFilterReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/users/purse")
                        .header("Authorization", "Bearer " + adminToken())
                        .param("filter[unknown][eq]", "x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown filter field: unknown"));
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
