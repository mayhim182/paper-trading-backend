package com.papertrade.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.papertrade.api.repository.AssetRepository;
import com.papertrade.api.service.asset.imports.AssetImportWorker;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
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
class AssetExportIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AssetImportWorker assetImportWorker;

    @Autowired
    private AssetRepository assetRepository;

    @Test
    void exportRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/assets/export")).andExpect(status().isUnauthorized());
    }

    @Test
    void exportRejectsUnknownFormat() throws Exception {
        mockMvc.perform(get("/assets/export").header("Authorization", "Bearer " + adminToken()).param("format", "pdf"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Export format must be xlsx or csv"));
    }

    @Test
    void csvExportListsCatalogInImportLayout() throws Exception {
        String token = adminToken();
        createAsset(token, "EXPCSV-A", "Export Csv A", "EQUITY", "ACTIVE", "2460.50");
        createAsset(token, "EXPCSV-B", "Export Csv B", "FUTURE", "INACTIVE", null);

        MvcResult result = mockMvc.perform(get("/assets/export")
                        .header("Authorization", "Bearer " + token)
                        .param("format", "csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString(".csv")))
                .andReturn();

        List<String> lines = List.of(
                new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8).split("\r\n"));
        assertThat(lines.get(0)).isEqualTo("asset_identifier_symbol,asset_name,asset_type,status,asset_price");
        assertThat(lines).contains("EXPCSV-A,Export Csv A,EQUITY,ACTIVE,2460.5", "EXPCSV-B,Export Csv B,FUTURE,INACTIVE,");
    }

    @Test
    void exportedWorkbookCanBeEditedAndReimported() throws Exception {
        String token = adminToken();
        createAsset(token, "EXPRT-EDIT", "Export Round Trip", "EQUITY", "ACTIVE", "100");

        MvcResult exported = mockMvc.perform(get("/assets/export").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString(".xlsx")))
                .andReturn();

        // Change only this asset's price, exactly as an admin would in Excel, and upload the whole file back.
        byte[] edited;
        try (XSSFWorkbook workbook =
                new XSSFWorkbook(new ByteArrayInputStream(exported.getResponse().getContentAsByteArray()))) {
            Sheet sheet = workbook.getSheetAt(0);
            Row target = null;
            for (Row row : sheet) {
                if ("EXPRT-EDIT".equals(row.getCell(0).getStringCellValue())) {
                    target = row;
                }
            }
            assertThat(target).isNotNull();
            assertThat(target.getCell(4).getNumericCellValue()).isEqualTo(100.0);
            target.getCell(4).setCellValue(125.5);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            edited = out.toByteArray();
        }

        MvcResult accepted = mockMvc.perform(multipart("/assets/import")
                        .file(new MockMultipartFile(
                                "file",
                                "assets-export.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                edited))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andReturn();
        UUID importId = UUID.fromString(
                objectMapper.readTree(accepted.getResponse().getContentAsString()).get("importId").asText());
        assetImportWorker.processImport(importId);

        // Every exported row is a valid update, so the round trip never fails a row.
        mockMvc.perform(get("/assets/imports/" + importId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.summary.failedRows").value(0));

        assertThat(assetRepository.findByAssetIdentifierSymbol("EXPRT-EDIT"))
                .get()
                .satisfies(asset -> assertThat(asset.getAssetPrice()).isEqualByComparingTo("125.5"));
    }

    private void createAsset(String token, String symbol, String name, String type, String status, String price)
            throws Exception {
        String priceField = price == null ? "" : ",\n  \"assetPrice\": " + price;
        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetIdentifierSymbol": "%s",
                                  "assetName": "%s",
                                  "assetType": "%s",
                                  "status": "%s"%s
                                }
                                """
                                .formatted(symbol, name, type, status, priceField)))
                .andExpect(status().isCreated());
    }

    private String adminToken() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"test-admin-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(loginResult.getResponse().getContentAsString(), "$.accessToken");
    }
}
