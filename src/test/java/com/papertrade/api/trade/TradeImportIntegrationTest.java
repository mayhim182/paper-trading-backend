package com.papertrade.api.trade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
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
class TradeImportIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void listTradeImportHistoryReturnsSummaryWithoutRows() throws Exception {
        String token = adminToken();
        String csvHeader = "username,user_id,asset_id,side,quantity,price_per_asset\n";

        mockMvc.perform(multipart("/users/trades/import")
                        .file(new MockMultipartFile(
                                "file", "trades-a.csv", "text/csv", csvHeader.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted());

        mockMvc.perform(multipart("/users/trades/import")
                        .file(new MockMultipartFile(
                                "file", "trades-b.csv", "text/csv", csvHeader.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted());

        MvcResult listResult = mockMvc.perform(get("/users/trades/imports")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "0")
                        .param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andReturn();

        var content = objectMapper.readTree(listResult.getResponse().getContentAsString()).get("content");
        assertThat(content.size()).isGreaterThanOrEqualTo(2);
        assertThat(content.get(0).has("rows")).isFalse();
        assertThat(content.get(0).has("summary")).isTrue();
        assertThat(content.get(0).get("importId").asText()).isNotBlank();

        String importId = content.get(0).get("importId").asText();
        mockMvc.perform(get("/users/trades/imports/" + importId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importId").value(importId))
                .andExpect(jsonPath("$.rows").isArray());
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
