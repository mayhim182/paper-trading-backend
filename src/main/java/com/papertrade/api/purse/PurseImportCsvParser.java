package com.papertrade.api.purse;

import com.papertrade.api.enums.PurseTransactionType;
import com.papertrade.api.exception.PurseImportException;
import com.papertrade.api.purse.model.PurseImportParsedRow;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

@Component
public class PurseImportCsvParser {

    private static final Set<String> REQUIRED = Set.of("transaction_type", "amount");

    public List<PurseImportParsedRow> parse(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file);
                CSVParser parser = CSVFormat.DEFAULT.builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .setIgnoreEmptyLines(true)
                        .setTrim(true)
                        .build()
                        .parse(reader)) {
            validateHeaders(parser.getHeaderMap().keySet());
            List<PurseImportParsedRow> rows = new ArrayList<>();
            for (CSVRecord record : parser) {
                int lineNumber = (int) record.getRecordNumber() + 1;
                rows.add(parseRecord(record, lineNumber));
            }
            return rows;
        }
    }

    private void validateHeaders(Set<String> headers) {
        for (String required : REQUIRED) {
            if (!headers.contains(required)) {
                throw new PurseImportException("Missing required CSV column: " + required);
            }
        }
        if (!headers.contains("username") && !headers.contains("user_id")) {
            throw new PurseImportException("CSV must include username or user_id column");
        }
    }

    private PurseImportParsedRow parseRecord(CSVRecord record, int lineNumber) {
        String typeRaw = record.get("transaction_type");
        PurseTransactionType type;
        try {
            type = PurseTransactionType.valueOf(typeRaw.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new PurseImportException("Line " + lineNumber + ": invalid transaction_type");
        }
        if (type != PurseTransactionType.CASH_IN && type != PurseTransactionType.CASH_OUT) {
            throw new PurseImportException("Line " + lineNumber + ": only CASH_IN and CASH_OUT are allowed");
        }

        BigDecimal amount = new BigDecimal(record.get("amount").trim());
        if (amount.signum() <= 0) {
            throw new PurseImportException("Line " + lineNumber + ": amount must be positive");
        }

        Long userId = null;
        String username = null;
        if (record.isMapped("user_id") && !record.get("user_id").isBlank()) {
            userId = Long.parseLong(record.get("user_id").trim());
        }
        if (record.isMapped("username") && !record.get("username").isBlank()) {
            username = record.get("username").trim();
        }
        if (userId == null && username == null) {
            throw new PurseImportException("Line " + lineNumber + ": username or user_id is required");
        }

        String comment = record.isMapped("comment") ? record.get("comment") : null;
        return new PurseImportParsedRow(lineNumber, userId, username, type, amount, comment);
    }
}
