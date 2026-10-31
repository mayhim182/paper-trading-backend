package com.papertrade.api.service.asset;

import com.papertrade.api.domain.Asset;
import com.papertrade.api.logging.AssetAuditLog;
import com.papertrade.api.repository.AssetRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Exports the whole asset catalog in the exact layout {@code POST /assets/import} accepts, so admins can download,
 * edit prices/status and re-upload the same file.
 */
@Service
public class AssetExportService {

    /** Same columns and order as the import template; the import matches rows by asset_identifier_symbol. */
    static final List<String> HEADERS =
            List.of("asset_identifier_symbol", "asset_name", "asset_type", "status", "asset_price");

    /** Rows kept in memory while streaming the workbook; the rest are flushed to a temp file. */
    private static final int XLSX_ROW_WINDOW = 100;

    private final AssetRepository assetRepository;
    private final AssetAuditLog assetAuditLog;

    public AssetExportService(AssetRepository assetRepository, AssetAuditLog assetAuditLog) {
        this.assetRepository = assetRepository;
        this.assetAuditLog = assetAuditLog;
    }

    public enum Format {
        XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
        CSV("csv", "text/csv");

        private final String extension;
        private final String contentType;

        Format(String extension, String contentType) {
            this.extension = extension;
            this.contentType = contentType;
        }

        public String extension() {
            return extension;
        }

        public String contentType() {
            return contentType;
        }

        public static Format parse(String raw) {
            String value = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
            for (Format format : values()) {
                if (format.extension.equals(value)) {
                    return format;
                }
            }
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Export format must be xlsx or csv");
        }
    }

    @Transactional(readOnly = true)
    public byte[] export(Format format, Long requestedByAdminId) {
        List<Asset> assets = assetRepository.findAll(Sort.by(Sort.Order.asc("assetIdentifierSymbol")));
        byte[] content = format == Format.XLSX ? toXlsx(assets) : toCsv(assets);
        assetAuditLog.assetsExported(requestedByAdminId, format.extension(), assets.size());
        return content;
    }

    private static byte[] toXlsx(List<Asset> assets) {
        SXSSFWorkbook workbook = new SXSSFWorkbook(XLSX_ROW_WINDOW);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Assets");
            // "0.00##" keeps prices numeric in Excel while the import's DataFormatter reads them back as plain
            // decimals (General format would switch large values to scientific notation).
            CellStyle priceStyle = workbook.createCellStyle();
            priceStyle.setDataFormat(workbook.createDataFormat().getFormat("0.00##"));

            Row header = sheet.createRow(0);
            for (int c = 0; c < HEADERS.size(); c++) {
                header.createCell(c).setCellValue(HEADERS.get(c));
            }
            int rowIndex = 1;
            for (Asset asset : assets) {
                Row row = sheet.createRow(rowIndex++);
                // String cells are never evaluated as formulas, so names/symbols are safe as-is.
                row.createCell(0).setCellValue(asset.getAssetIdentifierSymbol());
                row.createCell(1).setCellValue(asset.getAssetName());
                row.createCell(2).setCellValue(asset.getAssetType().name());
                row.createCell(3).setCellValue(asset.getAssetStatus().name());
                if (asset.getAssetPrice() != null) {
                    var priceCell = row.createCell(4);
                    priceCell.setCellValue(asset.getAssetPrice().doubleValue());
                    priceCell.setCellStyle(priceStyle);
                }
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to write asset export workbook", ex);
        } finally {
            workbook.dispose();
            try {
                workbook.close();
            } catch (IOException ignored) {
                // Nothing left to release once dispose() has removed the temp files.
            }
        }
    }

    private static byte[] toCsv(List<Asset> assets) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(HEADERS.toArray(String[]::new))
                .build();
        try (CSVPrinter printer = new CSVPrinter(new OutputStreamWriter(out, StandardCharsets.UTF_8), format)) {
            for (Asset asset : assets) {
                printer.printRecord(
                        asset.getAssetIdentifierSymbol(),
                        neutraliseFormula(asset.getAssetName()),
                        asset.getAssetType().name(),
                        asset.getAssetStatus().name(),
                        plainPrice(asset.getAssetPrice()));
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to write asset export CSV", ex);
        }
        return out.toByteArray();
    }

    private static String plainPrice(BigDecimal price) {
        return price == null ? "" : price.stripTrailingZeros().toPlainString();
    }

    /**
     * Spreadsheet apps evaluate CSV cells starting with = + - @ as formulas (CSV injection). The name column is
     * ignored when re-importing existing symbols, so prefixing it with an apostrophe is safe for the round trip.
     * The symbol is left untouched because the import matches rows on it.
     */
    static String neutraliseFormula(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        char first = value.charAt(0);
        if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
            return "'" + value;
        }
        return value;
    }
}
