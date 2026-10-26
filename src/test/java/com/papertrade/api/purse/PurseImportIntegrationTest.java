package com.papertrade.api.purse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.papertrade.api.enums.Role;
import com.papertrade.api.domain.User;
import com.papertrade.api.domain.UserProfile;
import com.papertrade.api.enums.UserStatus;
import com.papertrade.api.repository.UserProfileRepository;
import com.papertrade.api.repository.UserPurseRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.imports.TabularImportTestSupport;
import com.papertrade.api.service.purse.imports.PurseImportWorker;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.MvcResult;
@SpringBootTest
@AutoConfigureMockMvc
class PurseImportIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PurseImportWorker purseImportWorker;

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
    void asyncImportProcessesRows() throws Exception {
        User client = createActiveUser("client-import", Role.USER);

        String csv =
                "username,transaction_type,amount,comment\n"
                        + "client-import,CASH_IN,1000.00,Opening\n"
                        + "missing-user,CASH_IN,50.00,Bad row\n";

        String token = adminToken();

        MvcResult accepted = mockMvc.perform(multipart("/users/purse/import")
                        .file(new MockMultipartFile(
                                "file", "purse.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("QUEUED"))
                .andReturn();

        JsonNode body = objectMapper.readTree(accepted.getResponse().getContentAsString());
        UUID importId = UUID.fromString(body.get("importId").asText());

        purseImportWorker.processImport(importId);

        mockMvc.perform(get("/users/purse/imports/" + importId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIAL"))
                .andExpect(jsonPath("$.summary.successRows").value(1))
                .andExpect(jsonPath("$.summary.failedRows").value(1));

        assertThat(userPurseRepository.findFirstByUserIdOrderByPurseEntryIdDesc(client.getUserId()))
                .isPresent();
        assertThat(userPurseRepository
                        .findFirstByUserIdOrderByPurseEntryIdDesc(client.getUserId())
                        .get()
                        .getBalance())
                .isEqualByComparingTo("1000.00");
    }

    @Test
    void asyncImportProcessesXlsxRows() throws Exception {
        User client = createActiveUser("client-xlsx", Role.USER);

        byte[] xlsx = TabularImportTestSupport.xlsxBytes(
                List.of("username", "transaction_type", "amount", "comment"),
                List.of(List.of("client-xlsx", "CASH_IN", "750.25", "From spreadsheet")));

        String token = adminToken();

        MvcResult accepted = mockMvc.perform(multipart("/users/purse/import")
                        .file(new MockMultipartFile(
                                "file",
                                "purse.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                xlsx))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andReturn();

        UUID importId = UUID.fromString(
                objectMapper.readTree(accepted.getResponse().getContentAsString()).get("importId").asText());

        purseImportWorker.processImport(importId);

        mockMvc.perform(get("/users/purse/imports/" + importId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.summary.successRows").value(1));

        assertThat(userPurseRepository
                        .findFirstByUserIdOrderByPurseEntryIdDesc(client.getUserId())
                        .get()
                        .getBalance())
                .isEqualByComparingTo("750.25");
    }

    @Test
    void rejectsUnsupportedPurseImportExtension() throws Exception {
        String token = adminToken();
        mockMvc.perform(multipart("/users/purse/import")
                        .file(new MockMultipartFile("file", "purse.txt", "text/plain", "x".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only CSV, XLS, and XLSX files are supported"));
    }

    @Test
    void adminCanListPurseImportHistoryNewestFirst() throws Exception {
        String token = adminToken();
        String csvHeader = "username,transaction_type,amount,comment\n";

        mockMvc.perform(multipart("/users/purse/import")
                        .file(new MockMultipartFile(
                                "file", "older-purse.csv", "text/csv", csvHeader.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted());

        mockMvc.perform(multipart("/users/purse/import")
                        .file(new MockMultipartFile(
                                "file", "newer-purse.csv", "text/csv", csvHeader.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted());

        MvcResult listResult = mockMvc.perform(get("/users/purse/imports")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "0")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andReturn();

        var content = objectMapper.readTree(listResult.getResponse().getContentAsString()).get("content");
        int newerIndex = -1;
        int olderIndex = -1;
        for (int i = 0; i < content.size(); i++) {
            String fileName = content.get(i).get("fileName").asText();
            if ("newer-purse.csv".equals(fileName)) {
                newerIndex = i;
            }
            if ("older-purse.csv".equals(fileName)) {
                olderIndex = i;
            }
        }
        assertThat(newerIndex).isGreaterThanOrEqualTo(0);
        assertThat(olderIndex).isGreaterThanOrEqualTo(0);
        assertThat(newerIndex).isLessThan(olderIndex);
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
