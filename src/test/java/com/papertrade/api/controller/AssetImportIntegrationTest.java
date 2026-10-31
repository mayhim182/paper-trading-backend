package com.papertrade.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.papertrade.api.service.asset.imports.AssetImportWorker;
import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.repository.AssetRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
class AssetImportIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AssetImportWorker assetImportWorker;

    @Autowired
    private AssetRepository assetRepository;

    @Test
    void asyncImportCreatesUpdatesAndReportsDuplicateRowFailure() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetIdentifierSymbol": "EXISTING",
                                  "assetName": "Existing Asset",
                                  "assetType": "EQUITY"
                                }
                                """))
                .andExpect(status().isCreated());

        String csv =
                """
                asset_identifier_symbol,asset_name,asset_type,status
                NEWONE,New Asset,EQUITY,ACTIVE
                EXISTING,Ignored Name,EQUITY,INACTIVE
                NEWONE,Duplicate Row,EQUITY,ACTIVE
                BADROW,,EQUITY,ACTIVE
                """;

        MvcResult accepted = mockMvc.perform(multipart("/assets/import")
                        .file(new MockMultipartFile(
                                "file", "assets.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("QUEUED"))
                .andReturn();

        UUID importId = UUID.fromString(
                objectMapper.readTree(accepted.getResponse().getContentAsString()).get("importId").asText());

        assetImportWorker.processImport(importId);

        mockMvc.perform(get("/assets/imports/" + importId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIAL"))
                .andExpect(jsonPath("$.summary.successRows").value(2))
                .andExpect(jsonPath("$.summary.failedRows").value(2))
                .andExpect(jsonPath("$.rows[0].rowStatus").value("CREATED"))
                .andExpect(jsonPath("$.rows[1].rowStatus").value("UPDATED"))
                .andExpect(jsonPath("$.rows[2].error").value("Duplicate asset_identifier_symbol in file; first row wins"));

        assertThat(assetRepository.findByAssetIdentifierSymbol("NEWONE")).isPresent();
        assertThat(assetRepository.findByAssetIdentifierSymbol("EXISTING"))
                .isPresent()
                .get()
                .satisfies(asset -> {
                    assertThat(asset.getAssetStatus()).isEqualTo(AssetStatus.INACTIVE);
                    assertThat(asset.getAssetName()).isEqualTo("Existing Asset");
                });
    }

    @Test
    void importSetsAndRefreshesAssetPrice() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetIdentifierSymbol": "IMPPRICE-UPD",
                                  "assetName": "Import Price Update",
                                  "assetType": "EQUITY"
                                }
                                """))
                .andExpect(status().isCreated());

        String csv =
                """
                asset_identifier_symbol,asset_name,asset_type,status,asset_price
                IMPPRICE-NEW,Import Price New,EQUITY,ACTIVE,123.45
                IMPPRICE-UPD,,,,99.5
                IMPPRICE-BAD,Import Price Bad,EQUITY,ACTIVE,-1
                IMPPRICE-NONE,Import Price None,EQUITY,ACTIVE,
                IMPPRICE-NUM,Import Price Num,EQUITY,ACTIVE,abc
                IMPPRICE-DEC,Import Price Dec,EQUITY,ACTIVE,1.23456
                """;

        MvcResult accepted = mockMvc.perform(multipart("/assets/import")
                        .file(new MockMultipartFile(
                                "file", "prices.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andReturn();
        UUID importId = UUID.fromString(
                objectMapper.readTree(accepted.getResponse().getContentAsString()).get("importId").asText());

        assetImportWorker.processImport(importId);

        mockMvc.perform(get("/assets/imports/" + importId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIAL"))
                .andExpect(jsonPath("$.rows[0].rowStatus").value("CREATED"))
                .andExpect(jsonPath("$.rows[1].rowStatus").value("UPDATED"))
                .andExpect(jsonPath("$.rows[2].error").value("Line 4: asset_price must be positive"))
                .andExpect(jsonPath("$.rows[3].rowStatus").value("CREATED"))
                .andExpect(jsonPath("$.rows[4].error").value("Line 6: invalid asset_price"))
                .andExpect(jsonPath("$.rows[5].error")
                        .value("Line 7: asset_price allows at most 15 integer digits and 4 decimal places"));

        assertThat(assetRepository.findByAssetIdentifierSymbol("IMPPRICE-NEW")).get().satisfies(asset -> {
            assertThat(asset.getAssetPrice()).isEqualByComparingTo("123.45");
            assertThat(asset.getPriceUpdatedAt()).isNotNull();
        });
        assertThat(assetRepository.findByAssetIdentifierSymbol("IMPPRICE-UPD")).get().satisfies(asset -> {
            assertThat(asset.getAssetPrice()).isEqualByComparingTo("99.5");
            assertThat(asset.getPriceUpdatedAt()).isNotNull();
            assertThat(asset.getAssetStatus()).isEqualTo(AssetStatus.ACTIVE);
            assertThat(asset.getAssetName()).isEqualTo("Import Price Update");
        });
        assertThat(assetRepository.findByAssetIdentifierSymbol("IMPPRICE-NONE")).get().satisfies(asset -> {
            assertThat(asset.getAssetPrice()).isNull();
            assertThat(asset.getPriceUpdatedAt()).isNull();
        });
        assertThat(assetRepository.findByAssetIdentifierSymbol("IMPPRICE-BAD")).isEmpty();
    }

    @Test
    void importUpdateRowWithoutStatusOrPriceFails() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assetIdentifierSymbol": "IMPPRICE-EMPTY",
                                  "assetName": "Import Empty Update",
                                  "assetType": "EQUITY"
                                }
                                """))
                .andExpect(status().isCreated());

        String csv = "asset_identifier_symbol,asset_name,asset_type,status,asset_price\nIMPPRICE-EMPTY,,,,\n";
        MvcResult accepted = mockMvc.perform(multipart("/assets/import")
                        .file(new MockMultipartFile(
                                "file", "empty-update.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andReturn();
        UUID importId = UUID.fromString(
                objectMapper.readTree(accepted.getResponse().getContentAsString()).get("importId").asText());

        assetImportWorker.processImport(importId);

        mockMvc.perform(get("/assets/imports/" + importId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.rows[0].error")
                        .value("At least one of status or asset_price must be provided for updates"));
    }

    @Test
    void adminCanListAssetImportHistoryNewestFirst() throws Exception {
        String token = adminToken();
        String csvHeader = "asset_identifier_symbol,asset_name,asset_type,status\n";

        mockMvc.perform(multipart("/assets/import")
                        .file(new MockMultipartFile(
                                "file", "older-import.csv", "text/csv", csvHeader.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted());

        mockMvc.perform(multipart("/assets/import")
                        .file(new MockMultipartFile(
                                "file", "newer-import.csv", "text/csv", csvHeader.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted());

        MvcResult listResult = mockMvc.perform(get("/assets/imports")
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
            if ("newer-import.csv".equals(fileName)) {
                newerIndex = i;
            }
            if ("older-import.csv".equals(fileName)) {
                olderIndex = i;
            }
        }
        assertThat(newerIndex).isGreaterThanOrEqualTo(0);
        assertThat(olderIndex).isGreaterThanOrEqualTo(0);
        assertThat(newerIndex).isLessThan(olderIndex);
    }

    @Test
    void poiExcelLibrariesAreOnClasspath() throws Exception {
        Class.forName("org.apache.commons.io.output.UnsynchronizedByteArrayOutputStream");
        Class.forName("org.apache.commons.io.input.UnsynchronizedBufferedReader");
        Class.forName("org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream");
        Class.forName("org.apache.commons.collections4.ListValuedMap");
        Class.forName("org.apache.xmlbeans.XmlObject");
        Class.forName("org.openxmlformats.schemas.spreadsheetml.x2006.main.StyleSheetDocument");
    }

    @Test
    void xlsxImportCompletesSuccessfully() throws Exception {
        String token = adminToken();
        Path sample = Path.of("samples/asset-import-sample.xlsx");
        byte[] bytes = Files.readAllBytes(sample);

        MvcResult accepted = mockMvc.perform(multipart("/assets/import")
                        .file(new MockMultipartFile(
                                "file",
                                "asset-import-sample.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                bytes))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted())
                .andReturn();

        UUID importId = UUID.fromString(
                objectMapper.readTree(accepted.getResponse().getContentAsString()).get("importId").asText());
        assetImportWorker.processImport(importId);

        mockMvc.perform(get("/assets/imports/" + importId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.summary.successRows").value(5));

        assertThat(assetRepository.findByAssetIdentifierSymbol("INFY")).isPresent();
    }

    @Test
    void importRejectsUnsupportedExtension() throws Exception {
        String token = adminToken();

        mockMvc.perform(multipart("/assets/import")
                        .file(new MockMultipartFile("file", "assets.txt", "text/plain", "x".getBytes()))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only CSV, XLS, and XLSX files are supported"));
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
