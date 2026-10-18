package com.papertrade.api.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registerUserWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationBody("trader1")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanRegisterTradingUser() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationBody("trader-new")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").isNumber())
                .andExpect(jsonPath("$.username").value("trader-new"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.onboardedBy").isNumber())
                .andExpect(jsonPath("$.onboardingDate").isNotEmpty())
                .andExpect(jsonPath("$.firstName").value("Jane"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.status").value("active"));
    }

    @Test
    void adminCanPatchUserFields() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationBody("trader-patch")))
                .andExpect(status().isCreated())
                .andReturn();

        Long userId = JsonPath.read(created.getResponse().getContentAsString(), "$.userId", Long.class);

        mockMvc.perform(patch("/users/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Janet",
                                  "status": "inactive"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.firstName").value("Janet"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.status").value("inactive"));
    }

    @Test
    void patchUserNotFoundReturnsNotFound() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(patch("/users/999999")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"X\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    void patchUserWithEmptyBodyReturnsBadRequest() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationBody("trader-empty-patch")))
                .andExpect(status().isCreated())
                .andReturn();

        Long userId = JsonPath.read(created.getResponse().getContentAsString(), "$.userId", Long.class);

        mockMvc.perform(patch("/users/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("At least one field must be provided"));
    }

    @Test
    void registerDuplicateUsernameReturnsConflict() throws Exception {
        String token = adminAccessToken();
        String body = validRegistrationBody("trader-dup");

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Username already exists"));
    }

    private String adminAccessToken() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(loginResult.getResponse().getContentAsString(), "$.accessToken");
    }

    private static String validRegistrationBody(String username) {
        return """
                {
                  "username": "%s",
                  "password": "trader-password",
                  "firstName": "Jane",
                  "lastName": "Doe",
                  "dateOfBirth": "1995-06-15",
                  "contactNumber": "+1-555-0100",
                  "email": "jane.doe@example.com"
                }
                """
                .formatted(username);
    }
}
