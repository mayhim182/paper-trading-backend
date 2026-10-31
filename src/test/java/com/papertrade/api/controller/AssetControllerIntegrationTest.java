package com.papertrade.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class AssetControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createAssetWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("RELIANCE", "Reliance Industries Ltd", "EQUITY")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanCreateAsset() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("INFY", "Infosys Limited", "EQUITY")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assetId").isNumber())
                .andExpect(jsonPath("$.assetIdentifierSymbol").value("INFY"))
                .andExpect(jsonPath("$.assetName").value("Infosys Limited"))
                .andExpect(jsonPath("$.assetType").value("EQUITY"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.assetPrice").doesNotExist())
                .andExpect(jsonPath("$.priceUpdatedAt").doesNotExist());
    }

    @Test
    void adminCanCreateAssetWithPrice() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBodyWithPrice("PRICED1", "Priced One", "1500.25")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assetPrice").value(1500.25))
                .andExpect(jsonPath("$.priceUpdatedAt").isNotEmpty());
    }

    @Test
    void createAssetWithInvalidPriceReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        for (String invalidPrice : new String[] {"0", "-5", "1.23456"}) {
            mockMvc.perform(post("/assets")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createBodyWithPrice("BADPRICE", "Bad Price", invalidPrice)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message", startsWith("assetPrice:")));
        }
    }

    @Test
    void patchAssetPriceUpdatesPriceAndTimestamp() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBodyWithPrice("PRICEPATCH", "Price Patch", "100")))
                .andExpect(status().isCreated())
                .andReturn();
        long assetId = assetIdFrom(created);
        Instant createdPriceAt = Instant.parse(
                JsonPath.read(created.getResponse().getContentAsString(), "$.priceUpdatedAt"));

        MvcResult patched = mockMvc.perform(patch("/assets/" + assetId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetPrice\": 110.5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetPrice").value(110.5))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();
        Instant patchedPriceAt = Instant.parse(
                JsonPath.read(patched.getResponse().getContentAsString(), "$.priceUpdatedAt"));
        assertThat(patchedPriceAt).isAfterOrEqualTo(createdPriceAt);

        mockMvc.perform(get("/assets/" + assetId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetPrice").value(110.5))
                .andExpect(jsonPath("$.priceUpdatedAt").isNotEmpty());
    }

    @Test
    void patchAssetStatusOnlyLeavesPriceUnchanged() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBodyWithPrice("PRICEKEEP", "Price Keep", "42")))
                .andExpect(status().isCreated())
                .andReturn();
        long assetId = assetIdFrom(created);
        // Read back from the DB so the timestamp has the stored precision, like the PATCH response will.
        MvcResult stored = mockMvc.perform(get("/assets/" + assetId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String storedPriceAt = JsonPath.read(stored.getResponse().getContentAsString(), "$.priceUpdatedAt");

        mockMvc.perform(patch("/assets/" + assetId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"INACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"))
                .andExpect(jsonPath("$.assetPrice").value(42.0))
                .andExpect(jsonPath("$.priceUpdatedAt").value(storedPriceAt));
    }

    @Test
    void patchAssetWithNonPositivePriceReturnsBadRequest() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("PRICEZERO", "Price Zero", "EQUITY")))
                .andExpect(status().isCreated())
                .andReturn();

        mockMvc.perform(patch("/assets/" + assetIdFrom(created))
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetPrice\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith("assetPrice:")));
    }

    @Test
    void listAssetsFiltersAndSortsByPrice() throws Exception {
        String token = adminAccessToken();
        for (String[] asset : new String[][] {{"PFLT-A", "10"}, {"PFLT-B", "25"}, {"PFLT-C", "40"}}) {
            mockMvc.perform(post("/assets")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createBodyWithPrice(asset[0], "PriceFilter " + asset[0], asset[1])))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(get("/assets")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[assetName][startsWith]", "PriceFilter")
                        .param("filter[assetPrice][gte]", "25")
                        .param("sort", "-assetPrice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].assetIdentifierSymbol", contains("PFLT-C", "PFLT-B")));
    }

    @Test
    void adminCanCreateAssetWithExplicitStatus() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("WIPRO", "Wipro Limited", "EQUITY", "INACTIVE")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void createAssetWithMissingFieldsReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetName\":\"Foo\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listAssetsWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/assets")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanListAssetsWithPagination() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/assets").header("Authorization", "Bearer " + token).param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    void listAssetsWithUnknownFilterFieldReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/assets")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[isin][eq]", "INE123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown filter field: isin"));
    }

    @Test
    void listAssetsWithUnsupportedOperatorReturnsBadRequest() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/assets")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[assetName][gt]", "Infosys"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Operator gt is not allowed for field: assetName"));
    }

    @Test
    void listAssetsWithContainsFilterReturnsMatchingAssets() throws Exception {
        String token = adminAccessToken();
        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("LIST-FILTER", "Unique Asset Name For List", "EQUITY")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/assets")
                        .header("Authorization", "Bearer " + token)
                        .param("filter[assetName][contains]", "Unique Asset"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].assetIdentifierSymbol", hasItem("LIST-FILTER")));
    }

    @Test
    void listAssetsWithSortDirectionCommaSyntax() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/assets")
                        .header("Authorization", "Bearer " + token)
                        .param("sort", "assetName,asc")
                        .param("size", "5"))
                .andExpect(status().isOk());
    }

    @Test
    void getAssetByIdWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/assets/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanGetAssetById() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("HDFCBANK", "HDFC Bank Limited", "EQUITY")))
                .andExpect(status().isCreated())
                .andReturn();

        long assetId = assetIdFrom(created);

        mockMvc.perform(get("/assets/" + assetId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetId").value(assetId))
                .andExpect(jsonPath("$.assetIdentifierSymbol").value("HDFCBANK"))
                .andExpect(jsonPath("$.assetName").value("HDFC Bank Limited"))
                .andExpect(jsonPath("$.assetType").value("EQUITY"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void getAssetByIdNotFoundReturnsNotFound() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(get("/assets/999999").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Asset not found"));
    }

    @Test
    void adminCanPatchAssetStatus() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("SBIN", "State Bank of India", "EQUITY")))
                .andExpect(status().isCreated())
                .andReturn();

        long assetId = assetIdFrom(created);

        mockMvc.perform(patch("/assets/" + assetId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "INACTIVE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetId").value(assetId))
                .andExpect(jsonPath("$.assetIdentifierSymbol").value("SBIN"))
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void patchAssetNotFoundReturnsNotFound() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(patch("/assets/999999")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"INACTIVE\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Asset not found"));
    }

    @Test
    void patchAssetWithEmptyBodyReturnsBadRequest() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("AXISBANK", "Axis Bank Limited", "EQUITY")))
                .andExpect(status().isCreated())
                .andReturn();

        long assetId = assetIdFrom(created);

        mockMvc.perform(patch("/assets/" + assetId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("At least one field must be provided"));
    }

    @Test
    void createDuplicateAssetIdentifierReturnsConflict() throws Exception {
        String token = adminAccessToken();
        String body = validCreateBody("TCS", "Tata Consultancy Services", "EQUITY");

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Asset identifier already exists"));
    }

    private static long assetIdFrom(MvcResult result) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.assetId")).longValue();
    }

    private String adminAccessToken() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(loginResult.getResponse().getContentAsString(), "$.accessToken");
    }

    private static String createBodyWithPrice(String symbol, String name, String assetPrice) {
        return """
                {
                  "assetIdentifierSymbol": "%s",
                  "assetName": "%s",
                  "assetType": "EQUITY",
                  "assetPrice": %s
                }
                """
                .formatted(symbol, name, assetPrice);
    }

    private static String validCreateBody(String symbol, String name, String assetType) {
        return validCreateBody(symbol, name, assetType, null);
    }

    private static String validCreateBody(String symbol, String name, String assetType, String status) {
        String statusField = status == null ? "" : ",\n  \"status\": \"" + status + "\"";
        return """
                {
                  "assetIdentifierSymbol": "%s",
                  "assetName": "%s",
                  "assetType": "%s"%s
                }
                """
                .formatted(symbol, name, assetType, statusField);
    }
}
