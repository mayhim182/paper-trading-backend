package com.papertrade.api.trade;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.papertrade.api.service.purse.imports.PurseImportWorker;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class TradeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PurseImportWorker purseImportWorker;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void buyTradeUpdatesPurseAndHoldings() throws Exception {
        String token = adminToken();

        MvcResult assetResult = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetIdentifierSymbol": "TESTCO",
                                  "assetName": "Test Company",
                                  "assetType": "EQUITY",
                                  "assetPrice": 50.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number assetId = JsonPath.read(assetResult.getResponse().getContentAsString(), "$.assetId");

        MvcResult userResult = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "trade-user-buy",
                                  "password": "password123",
                                  "firstName": "T",
                                  "lastName": "U",
                                  "dateOfBirth": "1990-01-01",
                                  "status": "active"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number userIdNum = JsonPath.read(userResult.getResponse().getContentAsString(), "$.userId");
        long userId = userIdNum.longValue();

        MvcResult importResult = mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(
                                        "/users/purse/import")
                                .file(new MockMultipartFile(
                                        "file",
                                        "purse.csv",
                                        "text/csv",
                                        "username,transaction_type,amount,comment\ntrade-user-buy,CASH_IN,1000.00,seed\n"
                                                .getBytes()))
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andReturn();
        JsonNode importBody = objectMapper.readTree(importResult.getResponse().getContentAsString());
        purseImportWorker.processImport(UUID.fromString(importBody.get("importId").asText()));

        mockMvc.perform(post("/users/" + userId + "/trades")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetId": %d,
                                  "side": "BUY",
                                  "quantity": "10",
                                  "unitPrice": "50.00"
                                }
                                """
                                .formatted(assetId.longValue())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionType").value("BUY"));

        mockMvc.perform(get("/users/" + userId + "/holdings").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].quantity").value(10))
                .andExpect(jsonPath("$.content[0].averageUnitPrice").value(50.0));

        mockMvc.perform(get("/users/" + userId + "/purse").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalance").value(500.0));

        mockMvc.perform(get("/users/" + userId + "/trades")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[transactionType][eq]", "BUY")
                        .param("filter[assetId][eq]", String.valueOf(assetId.longValue())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].transactionType").value("BUY"));

        mockMvc.perform(get("/users/trades")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][contains]", "trade-user-buy")
                        .param("filter[assetName][contains]", "Test Company"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].username").value("trade-user-buy"))
                .andExpect(jsonPath("$.content[0].assetName").value("Test Company"));

        mockMvc.perform(get("/users/trades")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[unknown][eq]", "x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown filter field: unknown"));
    }

    @Test
    void multipleBuysAggregateToSingleHoldingWithAveragePrice() throws Exception {
        String token = adminToken();

        MvcResult assetResult = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetIdentifierSymbol": "AVGCO",
                                  "assetName": "Average Co",
                                  "assetType": "EQUITY",
                                  "assetPrice": 10.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number assetId = JsonPath.read(assetResult.getResponse().getContentAsString(), "$.assetId");

        MvcResult userResult = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "trade-user-avg",
                                  "password": "password123",
                                  "firstName": "T",
                                  "lastName": "U",
                                  "dateOfBirth": "1990-01-01",
                                  "status": "active"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number userIdNum = JsonPath.read(userResult.getResponse().getContentAsString(), "$.userId");
        long userId = userIdNum.longValue();

        MvcResult importResult = mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(
                                        "/users/purse/import")
                                .file(new MockMultipartFile(
                                        "file",
                                        "purse.csv",
                                        "text/csv",
                                        "username,transaction_type,amount,comment\ntrade-user-avg,CASH_IN,1000.00,seed\n"
                                                .getBytes()))
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andReturn();
        JsonNode importBody = objectMapper.readTree(importResult.getResponse().getContentAsString());
        purseImportWorker.processImport(UUID.fromString(importBody.get("importId").asText()));

        long assetIdLong = assetId.longValue();
        mockMvc.perform(post("/users/" + userId + "/trades")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetId": %d,
                                  "side": "BUY",
                                  "quantity": "10",
                                  "unitPrice": "40.00"
                                }
                                """
                                .formatted(assetIdLong)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/users/" + userId + "/trades")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetId": %d,
                                  "side": "BUY",
                                  "quantity": "10",
                                  "unitPrice": "60.00"
                                }
                                """
                                .formatted(assetIdLong)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/users/" + userId + "/holdings").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].quantity").value(20))
                .andExpect(jsonPath("$.content[0].purchaseAmount").value(1000.0))
                .andExpect(jsonPath("$.content[0].averageUnitPrice").value(50.0));
    }

    @Test
    void sellRecordsRealisedPnlFromFifoCostBasis() throws Exception {
        String token = adminToken();

        MvcResult assetResult = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetIdentifierSymbol": "PNLCO",
                                  "assetName": "PnL Co",
                                  "assetType": "EQUITY",
                                  "assetPrice": 10.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long assetId =
                ((Number) JsonPath.read(assetResult.getResponse().getContentAsString(), "$.assetId")).longValue();

        MvcResult userResult = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "trade-user-pnl",
                                  "password": "password123",
                                  "firstName": "T",
                                  "lastName": "U",
                                  "dateOfBirth": "1990-01-01",
                                  "status": "active"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long userId =
                ((Number) JsonPath.read(userResult.getResponse().getContentAsString(), "$.userId")).longValue();

        MvcResult importResult = mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(
                                        "/users/purse/import")
                                .file(new MockMultipartFile(
                                        "file",
                                        "purse.csv",
                                        "text/csv",
                                        "username,transaction_type,amount,comment\ntrade-user-pnl,CASH_IN,1000.00,seed\n"
                                                .getBytes()))
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andReturn();
        JsonNode importBody = objectMapper.readTree(importResult.getResponse().getContentAsString());
        purseImportWorker.processImport(UUID.fromString(importBody.get("importId").asText()));

        mockMvc.perform(post("/users/" + userId + "/trades")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetId": %d,
                                  "side": "BUY",
                                  "quantity": "10",
                                  "unitPrice": "40.00"
                                }
                                """
                                .formatted(assetId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/users/" + userId + "/trades")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetId": %d,
                                  "side": "SELL",
                                  "quantity": "5",
                                  "unitPrice": "60.00"
                                }
                                """
                                .formatted(assetId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.realisedPnl").value(100.0));

        mockMvc.perform(get("/users/" + userId + "/realised-pnl").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.todayRealisedPnl").value(100.0))
                .andExpect(jsonPath("$.last7DaysRealisedPnl").value(100.0))
                .andExpect(jsonPath("$.last30DaysRealisedPnl").value(100.0))
                .andExpect(jsonPath("$.last1YearRealisedPnl").value(100.0));

        mockMvc.perform(get("/users/" + userId + "/reports/realised-pnl")
                        .header("Authorization", "Bearer " + token)
                        .param("from", "2020-01-01T00:00:00Z")
                        .param("to", "2030-01-01T00:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].transactionType").value("SELL"))
                .andExpect(jsonPath("$.content[0].realisedPnl").value(100.0));

        mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "trade-user-pnl-zero",
                                  "password": "password123",
                                  "firstName": "Z",
                                  "lastName": "U",
                                  "dateOfBirth": "1990-01-01",
                                  "status": "active"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/reports/leaderboard")
                        .header("Authorization", "Bearer " + token)
                        .param("from", "2020-01-01T00:00:00Z")
                        .param("to", "2030-01-01T00:00:00Z")
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metric").value("realisedProfit"))
                .andExpect(jsonPath("$.content[0].rank").value(1))
                .andExpect(jsonPath("$.content[0].userId").value(userId))
                .andExpect(jsonPath("$.content[0].value").value(100.0))
                .andExpect(jsonPath("$.content[?(@.username == 'trade-user-pnl-zero')].value")
                        .value(0.0));
    }

    @Test
    void sellWithoutHoldingReturnsClearValidationMessage() throws Exception {
        String token = adminToken();

        MvcResult assetResult = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetIdentifierSymbol": "NOHOLD",
                                  "assetName": "No Holding Co",
                                  "assetType": "EQUITY",
                                  "assetPrice": 10.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number assetIdNum = JsonPath.read(assetResult.getResponse().getContentAsString(), "$.assetId");
        long assetId = assetIdNum.longValue();

        MvcResult userResult = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "trade-user-sell-no-hold",
                                  "password": "password123",
                                  "firstName": "T",
                                  "lastName": "U",
                                  "dateOfBirth": "1990-01-01",
                                  "status": "active"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number userIdNum = JsonPath.read(userResult.getResponse().getContentAsString(), "$.userId");
        long userId = userIdNum.longValue();

        mockMvc.perform(post("/users/" + userId + "/trades")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetId": %d,
                                  "side": "SELL",
                                  "quantity": "1",
                                  "unitPrice": "10.00"
                                }
                                """
                                .formatted(assetId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("No holding for asset"));
    }

    private String adminToken() throws Exception {
        MvcResult login = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");
    }
}
