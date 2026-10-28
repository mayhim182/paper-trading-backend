package com.papertrade.api.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
    void listUsersWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanListUsersWithPagination() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/users").header("Authorization", "Bearer " + token).param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    void listUsersWithUnknownFilterFieldReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[age][eq]", "18"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown filter field: age"));
    }

    @Test
    void listUsersWithUnsupportedOperatorReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[firstName][gt]", "Raghav"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Operator gt is not allowed for field: firstName"));
    }

    @Test
    void listUsersWithSortDirectionCommaSyntax() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("sort", "lastName,asc")
                        .param("size", "5"))
                .andExpect(status().isOk());
    }

    @Test
    void listUsersWithContainsFilterReturnsMatchingUsers() throws Exception {
        String token = adminAccessToken();
        // A first name no other test uses, so the match can't be pushed off the first page by shared test data.
        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "filter-target-user",
                                  "password": "trader-password",
                                  "firstName": "Zephyrine",
                                  "lastName": "Doe",
                                  "dateOfBirth": "1995-06-15"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[firstName][contains]", "phyri"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].username", contains("filter-target-user")));
    }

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
    void registerUserWithoutBrokerageAppliesDefaults() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationBody("trader-brokerage-default")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.brokerageType").value("PERCENTAGE"))
                .andExpect(jsonPath("$.brokerageValue").value(20.0));
    }

    @Test
    void registerUserWithFixedBrokerageAboveHundredIsAccepted() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody(
                                "trader-brokerage-fixed",
                                "\"brokerageType\": \"FIXED\", \"brokerageValue\": 150.75")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.brokerageType").value("FIXED"))
                .andExpect(jsonPath("$.brokerageValue").value(150.75));
    }

    @Test
    void registerUserWithPercentageOfExactlyHundredIsAccepted() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody(
                                "trader-brokerage-pct-max",
                                "\"brokerageType\": \"PERCENTAGE\", \"brokerageValue\": 100")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.brokerageType").value("PERCENTAGE"))
                .andExpect(jsonPath("$.brokerageValue").value(100.0));
    }

    @Test
    void registerUserWithOnlyBrokerageValueUsesDefaultType() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody("trader-brokerage-value-only", "\"brokerageValue\": 12.5")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.brokerageType").value("PERCENTAGE"))
                .andExpect(jsonPath("$.brokerageValue").value(12.5));
    }

    @Test
    void registerUserWithOnlyFixedTypeUsesDefaultValue() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody("trader-brokerage-type-only", "\"brokerageType\": \"FIXED\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.brokerageType").value("FIXED"))
                .andExpect(jsonPath("$.brokerageValue").value(20.0));
    }

    @Test
    void registerUserWithPercentageAboveHundredReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody(
                                "trader-brokerage-pct-over",
                                "\"brokerageType\": \"PERCENTAGE\", \"brokerageValue\": 100.01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("brokerageValue must not exceed 100 when brokerageType is PERCENTAGE"));
    }

    @Test
    void registerUserWithDefaultTypeAndValueAboveHundredReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody("trader-brokerage-default-over", "\"brokerageValue\": 150")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("brokerageValue must not exceed 100 when brokerageType is PERCENTAGE"));
    }

    @Test
    void registerUserWithNegativeBrokerageReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody(
                                "trader-brokerage-negative",
                                "\"brokerageType\": \"FIXED\", \"brokerageValue\": -1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith("brokerageValue:")));
    }

    @Test
    void registerUserWithUnknownBrokerageTypeReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody("trader-brokerage-bad-type", "\"brokerageType\": \"FLAT\"")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectedBrokerageDoesNotCreateUser() throws Exception {
        String token = adminAccessToken();
        String invalidBody = registrationBody(
                "trader-brokerage-retry", "\"brokerageType\": \"PERCENTAGE\", \"brokerageValue\": 120");

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationBody("trader-brokerage-retry")))
                .andExpect(status().isCreated());
    }

    @Test
    void getUserByIdReturnsBrokerage() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody(
                                "trader-brokerage-get",
                                "\"brokerageType\": \"FIXED\", \"brokerageValue\": 35.5")))
                .andExpect(status().isCreated())
                .andReturn();

        long userId = userIdFrom(created);

        mockMvc.perform(get("/users/" + userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brokerageType").value("FIXED"))
                .andExpect(jsonPath("$.brokerageValue").value(35.5));
    }

    @Test
    void getUserByIdWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/users/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanGetUserById() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistrationBody("trader-get-by-id")))
                .andExpect(status().isCreated())
                .andReturn();

        long userId = userIdFrom(created);

        mockMvc.perform(get("/users/" + userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.username").value("trader-get-by-id"))
                .andExpect(jsonPath("$.firstName").value("Jane"))
                .andExpect(jsonPath("$.phoneNumber").value("+1-555-0100"));
    }

    @Test
    void getUserByIdNotFoundReturnsNotFound() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/users/999999").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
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

        long userId = userIdFrom(created);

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
    void adminCanPatchBrokerageTypeAndValue() throws Exception {
        String token = adminAccessToken();
        long userId = createUser(token, validRegistrationBody("trader-patch-brokerage-both"));

        mockMvc.perform(patch("/users/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"brokerageType\": \"FIXED\", \"brokerageValue\": 150}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brokerageType").value("FIXED"))
                .andExpect(jsonPath("$.brokerageValue").value(150.0));

        mockMvc.perform(get("/users/" + userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brokerageType").value("FIXED"))
                .andExpect(jsonPath("$.brokerageValue").value(150.0));
    }

    @Test
    void patchOnlyBrokerageTypeKeepsStoredValue() throws Exception {
        String token = adminAccessToken();
        long userId = createUser(token, validRegistrationBody("trader-patch-brokerage-type"));

        mockMvc.perform(patch("/users/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"brokerageType\": \"FIXED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brokerageType").value("FIXED"))
                .andExpect(jsonPath("$.brokerageValue").value(20.0));
    }

    @Test
    void patchOnlyBrokerageValueKeepsStoredType() throws Exception {
        String token = adminAccessToken();
        long userId = createUser(token, validRegistrationBody("trader-patch-brokerage-value"));

        mockMvc.perform(patch("/users/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"brokerageValue\": 7.25}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brokerageType").value("PERCENTAGE"))
                .andExpect(jsonPath("$.brokerageValue").value(7.25));
    }

    @Test
    void patchOnlyBrokerageValueAboveHundredOnPercentageUserReturnsBadRequest() throws Exception {
        String token = adminAccessToken();
        long userId = createUser(token, validRegistrationBody("trader-patch-brokerage-pct-over"));

        mockMvc.perform(patch("/users/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"brokerageValue\": 101}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("brokerageValue must not exceed 100 when brokerageType is PERCENTAGE"));
    }

    @Test
    void patchTypeToPercentageWhenStoredFixedValueAboveHundredReturnsBadRequest() throws Exception {
        String token = adminAccessToken();
        long userId = createUser(
                token,
                registrationBody(
                        "trader-patch-brokerage-switch",
                        "\"brokerageType\": \"FIXED\", \"brokerageValue\": 150"));

        mockMvc.perform(patch("/users/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"brokerageType\": \"PERCENTAGE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("brokerageValue must not exceed 100 when brokerageType is PERCENTAGE"));
    }

    @Test
    void patchTypeToPercentageWithValidValueInSameRequestIsAccepted() throws Exception {
        String token = adminAccessToken();
        long userId = createUser(
                token,
                registrationBody(
                        "trader-patch-brokerage-switch-ok",
                        "\"brokerageType\": \"FIXED\", \"brokerageValue\": 150"));

        mockMvc.perform(patch("/users/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"brokerageType\": \"PERCENTAGE\", \"brokerageValue\": 15}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brokerageType").value("PERCENTAGE"))
                .andExpect(jsonPath("$.brokerageValue").value(15.0));
    }

    @Test
    void patchNegativeBrokerageValueReturnsBadRequest() throws Exception {
        String token = adminAccessToken();
        long userId = createUser(token, validRegistrationBody("trader-patch-brokerage-negative"));

        mockMvc.perform(patch("/users/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"brokerageType\": \"FIXED\", \"brokerageValue\": -5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith("brokerageValue:")));
    }

    @Test
    void rejectedBrokeragePatchLeavesUserUnchanged() throws Exception {
        String token = adminAccessToken();
        long userId = createUser(token, validRegistrationBody("trader-patch-brokerage-unchanged"));

        mockMvc.perform(patch("/users/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"Changed\", \"brokerageValue\": 500}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/users/" + userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Jane"))
                .andExpect(jsonPath("$.brokerageType").value("PERCENTAGE"))
                .andExpect(jsonPath("$.brokerageValue").value(20.0));
    }

    @Test
    void listUsersReturnsBrokerage() throws Exception {
        String token = adminAccessToken();
        createUser(
                token,
                registrationBody(
                        "trader-list-brokerage",
                        "\"brokerageType\": \"FIXED\", \"brokerageValue\": 42.5"));

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][eq]", "trader-list-brokerage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("trader-list-brokerage"))
                .andExpect(jsonPath("$.content[0].brokerageType").value("FIXED"))
                .andExpect(jsonPath("$.content[0].brokerageValue").value(42.5));
    }

    @Test
    void listUsersFiltersByBrokerageTypeEq() throws Exception {
        String token = adminAccessToken();
        createBrokerageUsers(token, "brk-eq-");

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][startsWith]", "brk-eq-")
                        .param("filter[brokerageType][eq]", "FIXED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].username", contains("brk-eq-fixed150")));
    }

    @Test
    void listUsersFiltersByBrokerageTypeNe() throws Exception {
        String token = adminAccessToken();
        createBrokerageUsers(token, "brk-ne-");

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][startsWith]", "brk-ne-")
                        .param("filter[brokerageType][ne]", "FIXED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].username", containsInAnyOrder("brk-ne-pct5", "brk-ne-pct20")));
    }

    @Test
    void listUsersFiltersByBrokerageTypeInIsCaseInsensitive() throws Exception {
        String token = adminAccessToken();
        createBrokerageUsers(token, "brk-in-");

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][startsWith]", "brk-in-")
                        .param("filter[brokerageType][in]", "fixed, Percentage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.content[*].username",
                        containsInAnyOrder("brk-in-fixed150", "brk-in-pct5", "brk-in-pct20")));
    }

    @Test
    void listUsersFiltersByBrokerageValueRange() throws Exception {
        String token = adminAccessToken();
        createBrokerageUsers(token, "brk-range-");

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][startsWith]", "brk-range-")
                        .param("filter[brokerageValue][gte]", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.content[*].username", containsInAnyOrder("brk-range-fixed150", "brk-range-pct20")));

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][startsWith]", "brk-range-")
                        .param("filter[brokerageValue][lt]", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].username", contains("brk-range-pct5")));
    }

    @Test
    void listUsersFiltersByBrokerageValueEqIgnoresScale() throws Exception {
        String token = adminAccessToken();
        createBrokerageUsers(token, "brk-veq-");

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][startsWith]", "brk-veq-")
                        .param("filter[brokerageValue][eq]", "150.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].username", contains("brk-veq-fixed150")));
    }

    @Test
    void listUsersCombinesBrokerageTypeAndValueFilters() throws Exception {
        String token = adminAccessToken();
        createBrokerageUsers(token, "brk-combo-");

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][startsWith]", "brk-combo-")
                        .param("filter[brokerageType][eq]", "PERCENTAGE")
                        .param("filter[brokerageValue][gt]", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].username", contains("brk-combo-pct20")));
    }

    @Test
    void listUsersSortsByBrokerageValueDescending() throws Exception {
        String token = adminAccessToken();
        createBrokerageUsers(token, "brk-sortv-");

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][startsWith]", "brk-sortv-")
                        .param("sort", "-brokerageValue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.content[*].username",
                        contains("brk-sortv-fixed150", "brk-sortv-pct20", "brk-sortv-pct5")));
    }

    @Test
    void listUsersSortsByBrokerageTypeThenValue() throws Exception {
        String token = adminAccessToken();
        createBrokerageUsers(token, "brk-sortt-");

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][startsWith]", "brk-sortt-")
                        .param("sort", "brokerageType,asc", "brokerageValue,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.content[*].username",
                        contains("brk-sortt-fixed150", "brk-sortt-pct5", "brk-sortt-pct20")));
    }

    @Test
    void listUsersWithInvalidBrokerageTypeFilterReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[brokerageType][eq]", "FLAT"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid brokerage type value for field brokerageType: FLAT"));
    }

    @Test
    void listUsersWithNonNumericBrokerageValueFilterReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[brokerageValue][gt]", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid numeric value for field brokerageValue: abc"));
    }

    @Test
    void listUsersWithUnsupportedBrokerageOperatorsReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[brokerageValue][contains]", "5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Operator contains is not allowed for field: brokerageValue"));

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[brokerageType][gt]", "FIXED"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Operator gt is not allowed for field: brokerageType"));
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

        long userId = userIdFrom(created);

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

    private long createUser(String token, String body) throws Exception {
        MvcResult created = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return userIdFrom(created);
    }

    /** Creates {prefix}fixed150 (FIXED 150), {prefix}pct5 (PERCENTAGE 5) and {prefix}pct20 (defaults). */
    private void createBrokerageUsers(String token, String prefix) throws Exception {
        createUser(token, registrationBody(
                prefix + "fixed150", "\"brokerageType\": \"FIXED\", \"brokerageValue\": 150"));
        createUser(token, registrationBody(
                prefix + "pct5", "\"brokerageType\": \"PERCENTAGE\", \"brokerageValue\": 5"));
        createUser(token, validRegistrationBody(prefix + "pct20"));
    }

    private static long userIdFrom(MvcResult result) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.userId")).longValue();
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

    private static String registrationBody(String username, String extraFields) {
        return """
                {
                  "username": "%s",
                  "password": "trader-password",
                  "firstName": "Jane",
                  "lastName": "Doe",
                  "dateOfBirth": "1995-06-15",
                  %s
                }
                """
                .formatted(username, extraFields);
    }
}
