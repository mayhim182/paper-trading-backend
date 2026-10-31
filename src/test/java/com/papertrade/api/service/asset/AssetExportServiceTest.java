package com.papertrade.api.service.asset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.enums.AssetType;
import com.papertrade.api.logging.AssetAuditLog;
import com.papertrade.api.repository.AssetRepository;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.web.server.ResponseStatusException;

class AssetExportServiceTest {

    private static final String CSV_HEADER = "asset_identifier_symbol,asset_name,asset_type,status,asset_price";

    private final AssetRepository assetRepository = mock(AssetRepository.class);
    private final AssetAuditLog assetAuditLog = mock(AssetAuditLog.class);
    private final AssetExportService service = new AssetExportService(assetRepository, assetAuditLog);

    @Test
    void emptyCatalogExportsHeaderOnlySoItStillWorksAsATemplate() {
        when(assetRepository.findAll(any(Sort.class))).thenReturn(List.of());

        String csv = new String(service.export(AssetExportService.Format.CSV, 1L), StandardCharsets.UTF_8);

        assertThat(csv.split("\r\n")).containsExactly(CSV_HEADER);
        verify(assetAuditLog).assetsExported(1L, "csv", 0);
    }

    @Test
    void csvUsesImportColumnsWithPlainPricesAndBlankForUnpriced() {
        when(assetRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(
                        asset("INFY", "Infosys, Ltd", AssetType.EQUITY, AssetStatus.ACTIVE, "1850.2500"),
                        asset("NIFTYFUT", "Nifty Future", AssetType.FUTURE, AssetStatus.INACTIVE, null)));

        String csv = new String(service.export(AssetExportService.Format.CSV, 1L), StandardCharsets.UTF_8);

        assertThat(csv.split("\r\n"))
                .containsExactly(
                        CSV_HEADER,
                        "INFY,\"Infosys, Ltd\",EQUITY,ACTIVE,1850.25",
                        "NIFTYFUT,Nifty Future,FUTURE,INACTIVE,");
    }

    @Test
    void xlsxHasImportHeaderAndNumericPriceCells() throws Exception {
        when(assetRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(
                        asset("INFY", "Infosys", AssetType.EQUITY, AssetStatus.ACTIVE, "24500.5"),
                        asset("UNPRICED", "No Price", AssetType.OPTION, AssetStatus.ACTIVE, null)));

        byte[] bytes = service.export(AssetExportService.Format.XLSX, 1L);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter(java.util.Locale.ROOT);
            Row header = sheet.getRow(0);
            for (int c = 0; c < AssetExportService.HEADERS.size(); c++) {
                assertThat(header.getCell(c).getStringCellValue()).isEqualTo(AssetExportService.HEADERS.get(c));
            }
            Row priced = sheet.getRow(1);
            assertThat(priced.getCell(0).getStringCellValue()).isEqualTo("INFY");
            assertThat(priced.getCell(4).getNumericCellValue()).isEqualTo(24500.5);
            // What the import's DataFormatter will read back
            assertThat(formatter.formatCellValue(priced.getCell(4))).isEqualTo("24500.50");
            assertThat(sheet.getRow(2).getCell(4)).isNull();
        }
        verify(assetAuditLog).assetsExported(1L, "xlsx", 2);
    }

    @Test
    void csvNeutralisesFormulaLikeNames() {
        assertThat(AssetExportService.neutraliseFormula("=HYPERLINK(\"x\")")).isEqualTo("'=HYPERLINK(\"x\")");
        assertThat(AssetExportService.neutraliseFormula("+1")).isEqualTo("'+1");
        assertThat(AssetExportService.neutraliseFormula("-1")).isEqualTo("'-1");
        assertThat(AssetExportService.neutraliseFormula("@SUM(A1)")).isEqualTo("'@SUM(A1)");
        assertThat(AssetExportService.neutraliseFormula("Reliance")).isEqualTo("Reliance");
        assertThat(AssetExportService.neutraliseFormula("")).isEmpty();
    }

    @Test
    void formatIsCaseInsensitiveAndRejectsUnknownValues() {
        assertThat(AssetExportService.Format.parse("XLSX")).isEqualTo(AssetExportService.Format.XLSX);
        assertThat(AssetExportService.Format.parse(" csv ")).isEqualTo(AssetExportService.Format.CSV);
        assertThatThrownBy(() -> AssetExportService.Format.parse("pdf"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Export format must be xlsx or csv");
    }

    private static Asset asset(String symbol, String name, AssetType type, AssetStatus status, String price) {
        Asset asset = new Asset();
        asset.setAssetIdentifierSymbol(symbol);
        asset.setAssetName(name);
        asset.setAssetType(type);
        asset.setAssetStatus(status);
        if (price != null) {
            asset.updatePrice(new BigDecimal(price), Instant.parse("2026-10-31T00:00:00Z"));
        }
        return asset;
    }
}
