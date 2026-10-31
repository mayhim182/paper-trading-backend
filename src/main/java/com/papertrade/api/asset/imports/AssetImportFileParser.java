package com.papertrade.api.asset.imports;

import com.papertrade.api.asset.imports.model.AssetImportRawRow;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.papertrade.api.exception.AssetImportException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class AssetImportFileParser {

    private static final Set<String> REQUIRED_HEADERS = Set.of(
            "asset_identifier_symbol", "asset_name", "asset_type", "status");

    private static final String OPTIONAL_PRICE_HEADER = "asset_price";

    // Locale.ROOT so numeric cells (e.g. asset_price) always format with '.' decimals, whatever the server locale.
    private final DataFormatter dataFormatter = new DataFormatter(Locale.ROOT);

    public List<AssetImportRawRow> parse(Path file) throws IOException {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".csv")) {
            return parseCsv(file);
        }
        if (name.endsWith(".xlsx")) {
            return parseExcel(file, true);
        }
        if (name.endsWith(".xls")) {
            return parseExcel(file, false);
        }
        throw new AssetImportException("Unsupported file format");
    }

    private List<AssetImportRawRow> parseCsv(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file);
                CSVParser parser = CSVFormat.DEFAULT.builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .setIgnoreEmptyLines(true)
                        .setTrim(true)
                        .build()
                        .parse(reader)) {
            Map<String, String> headerToOriginal = new HashMap<>();
            parser.getHeaderMap().keySet().forEach(h -> headerToOriginal.put(h.trim().toLowerCase(Locale.ROOT), h));
            validateHeaders(headerToOriginal.keySet());
            List<AssetImportRawRow> rows = new ArrayList<>();
            for (CSVRecord record : parser) {
                int lineNumber = (int) record.getRecordNumber() + 1;
                rows.add(new AssetImportRawRow(
                        lineNumber,
                        readCsv(record, headerToOriginal, "asset_identifier_symbol"),
                        readCsv(record, headerToOriginal, "asset_name"),
                        readCsv(record, headerToOriginal, "asset_type"),
                        readCsv(record, headerToOriginal, "status"),
                        readCsv(record, headerToOriginal, OPTIONAL_PRICE_HEADER)));
            }
            return rows;
        }
    }

    private static String readCsv(CSVRecord record, Map<String, String> headerToOriginal, String column) {
        String original = headerToOriginal.get(column);
        if (original == null || !record.isMapped(original)) {
            return "";
        }
        return record.get(original).trim();
    }

    private List<AssetImportRawRow> parseExcel(Path file, boolean ooxml) throws IOException {
        try (InputStream in = Files.newInputStream(file);
                Workbook workbook = ooxml ? new XSSFWorkbook(in) : new HSSFWorkbook(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null || sheet.getPhysicalNumberOfRows() == 0) {
                throw new AssetImportException("Spreadsheet is empty");
            }
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            Map<String, Integer> headerIndex = readExcelHeaders(headerRow);
            validateHeaders(headerIndex.keySet());
            List<AssetImportRawRow> rows = new ArrayList<>();
            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isExcelRowEmpty(row, headerIndex)) {
                    continue;
                }
                int lineNumber = i + 1;
                rows.add(new AssetImportRawRow(
                        lineNumber,
                        cellValue(row, headerIndex.get("asset_identifier_symbol")),
                        cellValue(row, headerIndex.get("asset_name")),
                        cellValue(row, headerIndex.get("asset_type")),
                        cellValue(row, headerIndex.get("status")),
                        cellValue(row, headerIndex.get(OPTIONAL_PRICE_HEADER))));
            }
            return rows;
        }
    }

    private Map<String, Integer> readExcelHeaders(Row headerRow) {
        Map<String, Integer> headerIndex = new HashMap<>();
        if (headerRow == null) {
            throw new AssetImportException("Missing header row");
        }
        short first = headerRow.getFirstCellNum();
        short last = headerRow.getLastCellNum();
        if (first < 0) {
            return headerIndex;
        }
        for (int c = first; c < last; c++) {
            String value = cellValue(headerRow, c).trim();
            if (!value.isEmpty()) {
                headerIndex.put(value.toLowerCase(Locale.ROOT), c);
            }
        }
        return headerIndex;
    }

    private boolean isExcelRowEmpty(Row row, Map<String, Integer> headerIndex) {
        for (String column : REQUIRED_HEADERS) {
            Integer idx = headerIndex.get(column);
            if (idx != null && !cellValue(row, idx).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String cellValue(Row row, Integer columnIndex) {
        if (columnIndex == null || columnIndex < 0) {
            return "";
        }
        return dataFormatter.formatCellValue(row.getCell(columnIndex)).trim();
    }

    private void validateHeaders(Set<String> headers) {
        for (String required : REQUIRED_HEADERS) {
            if (!headers.contains(required)) {
                throw new AssetImportException("Missing required column: " + required);
            }
        }
    }
}
