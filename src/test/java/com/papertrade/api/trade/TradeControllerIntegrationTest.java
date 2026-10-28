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
import org.springframework.test.web.servlet.ResultActions;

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
                                  "assetType": "EQUITY"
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
                                  "status": "active",
                                  "brokerageType": "FIXED",
                                  "brokerageValue": 0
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
                                  "assetType": "EQUITY"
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
                                  "status": "active",
                                  "brokerageType": "FIXED",
                                  "brokerageValue": 0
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
                                  "assetType": "EQUITY"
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
                                  "status": "active",
                                  "brokerageType": "FIXED",
                                  "brokerageValue": 0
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
                                  "assetType": "EQUITY"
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

    @Test
    void buyWithDefaultPercentageBrokerageAddsBrokerageToPurchaseAmount() throws Exception {
        String token = adminToken();
        long assetId = createAsset(token, "BRKBUY1");
        long userId = createUser(token, "brk-trade-buy-default", null, null);
        seedPurse(token, "brk-trade-buy-default", "1000.00");

        // 10 x 50 = 500 trade value; default 20% brokerage = 100
        trade(token, userId, assetId, "BUY", "10", "50.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionAmount").value(600.0));

        mockMvc.perform(get("/users/" + userId + "/purse").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalance").value(400.0));

        mockMvc.perform(get("/users/" + userId + "/holdings").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].quantity").value(10))
                .andExpect(jsonPath("$.content[0].purchaseAmount").value(600.0))
                .andExpect(jsonPath("$.content[0].averageUnitPrice").value(60.0));
    }

    @Test
    void buyWithFixedBrokerageAddsFlatAmountPerTrade() throws Exception {
        String token = adminToken();
        long assetId = createAsset(token, "BRKBUY2");
        long userId = createUser(token, "brk-trade-buy-fixed", "FIXED", "25");
        seedPurse(token, "brk-trade-buy-fixed", "1000.00");

        trade(token, userId, assetId, "BUY", "10", "40.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionAmount").value(425.0));

        mockMvc.perform(get("/users/" + userId + "/purse").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalance").value(575.0));
    }

    @Test
    void buyIsRejectedWhenPurseCannotCoverBrokerage() throws Exception {
        String token = adminToken();
        long assetId = createAsset(token, "BRKBUY3");
        long userId = createUser(token, "brk-trade-buy-short", null, null);
        seedPurse(token, "brk-trade-buy-short", "1000.00");

        // 900 trade value fits the purse, but 900 + 20% brokerage = 1080 does not
        trade(token, userId, assetId, "BUY", "10", "90.00")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Insufficient purse balance"));

        mockMvc.perform(get("/users/" + userId + "/purse").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalance").value(1000.0));

        mockMvc.perform(get("/users/" + userId + "/holdings").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void sellDeductsBrokerageAndRealisedPnlIncludesBuyBrokerage() throws Exception {
        String token = adminToken();
        long assetId = createAsset(token, "BRKSELL1");
        long userId = createUser(token, "brk-trade-sell-pct", "PERCENTAGE", "10");
        seedPurse(token, "brk-trade-sell-pct", "1000.00");

        // BUY 10 x 40 = 400 + 10% = 440 cost
        trade(token, userId, assetId, "BUY", "10", "40.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionAmount").value(440.0));

        // SELL 5 x 60 = 300 - 10% = 270 received; cost basis = half of 440 = 220; P&L = 50
        trade(token, userId, assetId, "SELL", "5", "60.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionAmount").value(270.0))
                .andExpect(jsonPath("$.realisedPnl").value(50.0));

        mockMvc.perform(get("/users/" + userId + "/purse").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalance").value(830.0));

        mockMvc.perform(get("/users/" + userId + "/holdings").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].quantity").value(5))
                .andExpect(jsonPath("$.content[0].purchaseAmount").value(220.0))
                .andExpect(jsonPath("$.content[0].averageUnitPrice").value(44.0));
    }

    @Test
    void sellIsRejectedWhenBrokerageExceedsSaleValue() throws Exception {
        String token = adminToken();
        long assetId = createAsset(token, "BRKSELL2");
        long userId = createUser(token, "brk-trade-sell-exceeds", "FIXED", "50");
        seedPurse(token, "brk-trade-sell-exceeds", "1000.00");

        trade(token, userId, assetId, "BUY", "1", "100.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionAmount").value(150.0));

        // Sale value 10 is less than the fixed brokerage of 50
        trade(token, userId, assetId, "SELL", "1", "10.00")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Brokerage exceeds sell amount"));

        mockMvc.perform(get("/users/" + userId + "/purse").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalance").value(850.0));

        mockMvc.perform(get("/users/" + userId + "/holdings").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].quantity").value(1))
                .andExpect(jsonPath("$.content[0].purchaseAmount").value(150.0));
    }

    @Test
    void partialSellsAllocateFullBrokerageInclusiveCostWithoutRoundingLeak() throws Exception {
        String token = adminToken();
        long assetId = createAsset(token, "BRKSELL3");
        long userId = createUser(token, "brk-trade-sell-partial", "FIXED", "1");
        seedPurse(token, "brk-trade-sell-partial", "1000.00");

        // BUY 3 x 10 = 30 + 1 = 31 cost
        trade(token, userId, assetId, "BUY", "3", "10.00").andExpect(status().isCreated());

        // SELL 1 of 3: receives 10 - 1 = 9; cost = 31 / 3 = 10.33; P&L = -1.33
        trade(token, userId, assetId, "SELL", "1", "10.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionAmount").value(9.0))
                .andExpect(jsonPath("$.realisedPnl").value(-1.33));

        mockMvc.perform(get("/users/" + userId + "/holdings").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].quantity").value(2))
                .andExpect(jsonPath("$.content[0].purchaseAmount").value(20.67));

        // SELL remaining 2: receives 20 - 1 = 19; cost = remaining 20.67; P&L = -1.67 (total cost 31 fully used)
        trade(token, userId, assetId, "SELL", "2", "10.00")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionAmount").value(19.0))
                .andExpect(jsonPath("$.realisedPnl").value(-1.67));

        mockMvc.perform(get("/users/" + userId + "/holdings").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/users/" + userId + "/purse").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalance").value(997.0));
    }

    private long createAsset(String token, String symbol) throws Exception {
        MvcResult result = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetIdentifierSymbol": "%s",
                                  "assetName": "%s Co",
                                  "assetType": "EQUITY"
                                }
                                """
                                .formatted(symbol, symbol)))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.assetId")).longValue();
    }

    /** Passing null for both brokerage arguments leaves the user on the default brokerage. */
    private long createUser(String token, String username, String brokerageType, String brokerageValue)
            throws Exception {
        String brokerageFields = brokerageType == null
                ? ""
                : ",\n  \"brokerageType\": \"%s\",\n  \"brokerageValue\": %s".formatted(brokerageType, brokerageValue);
        MvcResult result = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "password123",
                                  "firstName": "B",
                                  "lastName": "U",
                                  "dateOfBirth": "1990-01-01",
                                  "status": "active"%s
                                }
                                """
                                .formatted(username, brokerageFields)))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.userId")).longValue();
    }

    private void seedPurse(String token, String username, String amount) throws Exception {
        MvcResult importResult = mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(
                                        "/users/purse/import")
                                .file(new MockMultipartFile(
                                        "file",
                                        "purse.csv",
                                        "text/csv",
                                        ("username,transaction_type,amount,comment\n" + username + ",CASH_IN," + amount
                                                        + ",seed\n")
                                                .getBytes()))
                                .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andReturn();
        JsonNode importBody = objectMapper.readTree(importResult.getResponse().getContentAsString());
        purseImportWorker.processImport(UUID.fromString(importBody.get("importId").asText()));
    }

    private ResultActions trade(String token, long userId, long assetId, String side, String quantity, String unitPrice)
            throws Exception {
        return mockMvc.perform(post("/users/" + userId + "/trades")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "assetId": %d,
                          "side": "%s",
                          "quantity": "%s",
                          "unitPrice": "%s"
                        }
                        """
                        .formatted(assetId, side, quantity, unitPrice)));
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
