package com.papertrade.api.controller;

import static org.hamcrest.Matchers.hasItem;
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
class AssetControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createAssetWithoutTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/assets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("RELIANCE", "Reliance Industries Ltd", "EQUITY", "2450.50")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanCreateAsset() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("INFY", "Infosys Limited", "EQUITY", "1500.25")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assetId").isNumber())
                .andExpect(jsonPath("$.assetIdentifierSymbol").value("INFY"))
                .andExpect(jsonPath("$.assetName").value("Infosys Limited"))
                .andExpect(jsonPath("$.assetType").value("EQUITY"))
                .andExpect(jsonPath("$.assetPrice").value(1500.25))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void adminCanCreateAssetWithExplicitStatus() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("WIPRO", "Wipro Limited", "EQUITY", "500.00", "INACTIVE")))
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
                        .content(validCreateBody("LIST-FILTER", "Unique Asset Name For List", "EQUITY", "99.99")))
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
                        .content(validCreateBody("HDFCBANK", "HDFC Bank Limited", "EQUITY", "1650.00")))
                .andExpect(status().isCreated())
                .andReturn();

        long assetId = assetIdFrom(created);

        mockMvc.perform(get("/assets/" + assetId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetId").value(assetId))
                .andExpect(jsonPath("$.assetIdentifierSymbol").value("HDFCBANK"))
                .andExpect(jsonPath("$.assetName").value("HDFC Bank Limited"))
                .andExpect(jsonPath("$.assetType").value("EQUITY"))
                .andExpect(jsonPath("$.assetPrice").value(1650.0))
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
    void adminCanPatchAssetPriceAndStatus() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("SBIN", "State Bank of India", "EQUITY", "600.00")))
                .andExpect(status().isCreated())
                .andReturn();

        long assetId = assetIdFrom(created);

        mockMvc.perform(patch("/assets/" + assetId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetPrice": 625.50,
                                  "status": "INACTIVE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assetId").value(assetId))
                .andExpect(jsonPath("$.assetIdentifierSymbol").value("SBIN"))
                .andExpect(jsonPath("$.assetPrice").value(625.5))
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void patchAssetNotFoundReturnsNotFound() throws Exception {
        String token = adminAccessToken();

        mockMvc.perform(patch("/assets/999999")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assetPrice\": 100.00}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Asset not found"));
    }

    @Test
    void patchAssetWithEmptyBodyReturnsBadRequest() throws Exception {
        String token = adminAccessToken();
        MvcResult created = mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody("AXISBANK", "Axis Bank Limited", "EQUITY", "1100.00")))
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
        String body = validCreateBody("TCS", "Tata Consultancy Services", "EQUITY", "3200.00");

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

    private static String validCreateBody(String symbol, String name, String assetType, String assetPrice) {
        return validCreateBody(symbol, name, assetType, assetPrice, null);
    }

    private static String validCreateBody(
            String symbol, String name, String assetType, String assetPrice, String status) {
        String statusField = status == null ? "" : ",\n  \"status\": \"" + status + "\"";
        return """
                {
                  "assetIdentifierSymbol": "%s",
                  "assetName": "%s",
                  "assetType": "%s",
                  "assetPrice": %s%s
                }
                """
                .formatted(symbol, name, assetType, assetPrice, statusField);
    }
}
