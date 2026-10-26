package com.papertrade.api.imports;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
public class TabularImportFileReader {

    private final DataFormatter dataFormatter = new DataFormatter();

    public TabularImportData read(Path file) throws IOException {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".csv")) {
            return readCsv(Files.newBufferedReader(file));
        }
        if (name.endsWith(".xlsx")) {
            return readExcel(Files.newInputStream(file), true);
        }
        if (name.endsWith(".xls")) {
            return readExcel(Files.newInputStream(file), false);
        }
        throw new IOException("Unsupported file format");
    }

    public TabularImportData read(InputStream inputStream, String fileName) throws IOException {
        String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        if (name.endsWith(".csv")) {
            return readCsv(new java.io.InputStreamReader(inputStream, java.nio.charset.StandardCharsets.UTF_8));
        }
        if (name.endsWith(".xlsx")) {
            return readExcel(inputStream, true);
        }
        if (name.endsWith(".xls")) {
            return readExcel(inputStream, false);
        }
        throw new IOException("Unsupported file format");
    }

    private TabularImportData readCsv(Reader reader) throws IOException {
        try (CSVParser parser = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .build()
                .parse(reader)) {
            Map<String, String> headerToOriginal = new HashMap<>();
            parser.getHeaderMap()
                    .keySet()
                    .forEach(h -> headerToOriginal.put(h.trim().toLowerCase(Locale.ROOT), h));
            Set<String> headers = new HashSet<>(headerToOriginal.keySet());
            List<TabularImportRow> rows = new ArrayList<>();
            for (CSVRecord record : parser) {
                int lineNumber = (int) record.getRecordNumber() + 1;
                Map<String, String> values = new HashMap<>();
                for (Map.Entry<String, String> entry : headerToOriginal.entrySet()) {
                    String original = entry.getValue();
                    if (record.isMapped(original)) {
                        String cell = record.get(original);
                        values.put(entry.getKey(), cell != null ? cell.trim() : "");
                    } else {
                        values.put(entry.getKey(), "");
                    }
                }
                rows.add(new TabularImportRow(lineNumber, values));
            }
            return new TabularImportData(headers, rows);
        }
    }

    private TabularImportData readExcel(InputStream inputStream, boolean ooxml) throws IOException {
        try (Workbook workbook = ooxml ? new XSSFWorkbook(inputStream) : new HSSFWorkbook(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null || sheet.getPhysicalNumberOfRows() == 0) {
                return new TabularImportData(Set.of(), List.of());
            }
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            Map<String, Integer> headerIndex = readExcelHeaders(headerRow);
            Set<String> headers = new HashSet<>(headerIndex.keySet());
            List<TabularImportRow> rows = new ArrayList<>();
            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                Map<String, String> values = new HashMap<>();
                boolean anyValue = false;
                for (Map.Entry<String, Integer> entry : headerIndex.entrySet()) {
                    String cell = cellValue(row, entry.getValue());
                    values.put(entry.getKey(), cell);
                    if (!cell.isBlank()) {
                        anyValue = true;
                    }
                }
                if (!anyValue) {
                    continue;
                }
                rows.add(new TabularImportRow(i + 1, values));
            }
            return new TabularImportData(headers, rows);
        }
    }

    private Map<String, Integer> readExcelHeaders(Row headerRow) {
        Map<String, Integer> headerIndex = new HashMap<>();
        if (headerRow == null) {
            return headerIndex;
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

    private String cellValue(Row row, int columnIndex) {
        if (columnIndex < 0) {
            return "";
        }
        return dataFormatter.formatCellValue(row.getCell(columnIndex)).trim();
    }
}
