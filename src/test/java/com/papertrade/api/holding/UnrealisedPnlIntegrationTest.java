package com.papertrade.api.holding;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.papertrade.api.service.purse.imports.PurseImportWorker;
import java.nio.charset.StandardCharsets;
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
class UnrealisedPnlIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PurseImportWorker purseImportWorker;

    @Test
    void holdingsAndUserShowUnrealisedPnlAsPerAssetPrice() throws Exception {
        String token = adminToken();
        long pricedAssetId = createAsset(token, "UPNL-PRICED", "50");
        long unpricedAssetId = createAsset(token, "UPNL-UNPRICED", null);
        long userId = createUser(token, "upnl-trader");
        seedPurse(token, "upnl-trader", "1000.00");

        // 10% brokerage: cost = 10 x 40 + 40 = 440; value at 50 = 500; P&L = +60
        buy(token, userId, pricedAssetId, "10", "40.00");
        // cost = 2 x 10 + 2 = 22; no price yet
        buy(token, userId, unpricedAssetId, "2", "10.00");

        mockMvc.perform(get("/users/" + userId + "/holdings")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[assetId][eq]", String.valueOf(pricedAssetId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].purchaseAmount").value(440.0))
                .andExpect(jsonPath("$.content[0].currentPrice").value(50.0))
                .andExpect(jsonPath("$.content[0].currentValue").value(500.0))
                .andExpect(jsonPath("$.content[0].unrealisedPnl").value(60.0))
                .andExpect(jsonPath("$.content[0].priceAsOf").isNotEmpty());

        mockMvc.perform(get("/users/" + userId + "/holdings")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[assetId][eq]", String.valueOf(unpricedAssetId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].purchaseAmount").value(22.0))
                .andExpect(jsonPath("$.content[0].currentPrice").doesNotExist())
                .andExpect(jsonPath("$.content[0].currentValue").doesNotExist())
                .andExpect(jsonPath("$.content[0].unrealisedPnl").doesNotExist())
                .andExpect(jsonPath("$.content[0].priceAsOf").doesNotExist());

        mockMvc.perform(get("/users/" + userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("upnl-trader"))
                .andExpect(jsonPath("$.brokerageType").value("PERCENTAGE"))
                .andExpect(jsonPath("$.unrealisedPnlSummary.investedAmount").value(440.0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.currentValue").value(500.0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.unrealisedPnl").value(60.0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.priceAsOf").isNotEmpty())
                .andExpect(jsonPath("$.unrealisedPnlSummary.pricedHoldingCount").value(1))
                .andExpect(jsonPath("$.unrealisedPnlSummary.unpricedHoldingCount").value(1));

        // Price drops to 35: value 350, P&L = 350 - 440 = -90
        patchPrice(token, pricedAssetId, "35");

        mockMvc.perform(get("/users/" + userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unrealisedPnlSummary.currentValue").value(350.0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.unrealisedPnl").value(-90.0));

        // Filters and sorts on the new holding fields; the unpriced holding never matches and sorts last.
        mockMvc.perform(get("/users/" + userId + "/holdings")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[unrealisedPnl][lt]", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].assetId", contains((int) pricedAssetId)));

        for (String sort : new String[] {"unrealisedPnl,asc", "-unrealisedPnl"}) {
            mockMvc.perform(get("/users/" + userId + "/holdings")
                            .header("Authorization", "Bearer " + token)
                            .param("sort", sort))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath(
                            "$.content[*].assetId", contains((int) pricedAssetId, (int) unpricedAssetId)));
        }

        // Pricing the second asset at 15: value 30, P&L +8; totals now cover both holdings
        patchPrice(token, unpricedAssetId, "15");

        mockMvc.perform(get("/users/" + userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unrealisedPnlSummary.investedAmount").value(462.0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.currentValue").value(380.0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.unrealisedPnl").value(-82.0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.pricedHoldingCount").value(2))
                .andExpect(jsonPath("$.unrealisedPnlSummary.unpricedHoldingCount").value(0));
    }

    @Test
    void userWithoutHoldingsHasZeroUnrealisedPnl() throws Exception {
        String token = adminToken();
        long userId = createUser(token, "upnl-no-holdings");

        mockMvc.perform(get("/users/" + userId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unrealisedPnlSummary.investedAmount").value(0.0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.currentValue").value(0.0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.unrealisedPnl").value(0.0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.priceAsOf").doesNotExist())
                .andExpect(jsonPath("$.unrealisedPnlSummary.pricedHoldingCount").value(0))
                .andExpect(jsonPath("$.unrealisedPnlSummary.unpricedHoldingCount").value(0));
    }

    @Test
    void userListDoesNotIncludeUnrealisedPnl() throws Exception {
        String token = adminToken();
        createUser(token, "upnl-list-user");

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[username][eq]", "upnl-list-user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("upnl-list-user"))
                .andExpect(jsonPath("$.content[0].unrealisedPnlSummary").doesNotExist());
    }

    private long createAsset(String token, String symbol, String price) throws Exception {
        String priceField = price == null ? "" : ",\n  \"assetPrice\": " + price;
        MvcResult result = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetIdentifierSymbol": "%s",
                                  "assetName": "%s Co",
                                  "assetType": "EQUITY"%s
                                }
                                """
                                .formatted(symbol, symbol, priceField)))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.assetId")).longValue();
    }

    private void patchPrice(String token, long assetId, String price) throws Exception {
        mockMvc.perform(patch("/assets/" + assetId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetPrice\": " + price + "}"))
                .andExpect(status().isOk());
    }

    private long createUser(String token, String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "password123",
                                  "firstName": "U",
                                  "lastName": "P",
                                  "dateOfBirth": "1990-01-01",
                                  "status": "active",
                                  "brokerageType": "PERCENTAGE",
                                  "brokerageValue": 10
                                }
                                """
                                .formatted(username)))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.userId")).longValue();
    }

    private void seedPurse(String token, String username, String amount) throws Exception {
        String csv = "username,transaction_type,amount,comment\n" + username + ",CASH_IN," + amount + ",seed\n";
        MvcResult result = mockMvc.perform(multipart("/users/purse/import")
                        .file(new MockMultipartFile(
                                "file", "purse.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andReturn();
        purseImportWorker.processImport(UUID.fromString(
                objectMapper.readTree(result.getResponse().getContentAsString()).get("importId").asText()));
    }

    private void buy(String token, long userId, long assetId, String quantity, String unitPrice) throws Exception {
        mockMvc.perform(post("/users/" + userId + "/trades")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetId": %d,
                                  "side": "BUY",
                                  "quantity": "%s",
                                  "unitPrice": "%s"
                                }
                                """
                                .formatted(assetId, quantity, unitPrice)))
                .andExpect(status().isCreated());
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
