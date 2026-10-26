package com.papertrade.api.purse;

import com.papertrade.api.enums.TransactionType;
import com.papertrade.api.exception.PurseImportException;
import com.papertrade.api.imports.TabularImportData;
import com.papertrade.api.imports.TabularImportFileReader;
import com.papertrade.api.imports.TabularImportRow;
import com.papertrade.api.purse.model.PurseImportParsedRow;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class PurseImportFileParser {

    private static final Set<String> REQUIRED = Set.of("transaction_type", "amount");

    private final TabularImportFileReader fileReader;

    public PurseImportFileParser(TabularImportFileReader fileReader) {
        this.fileReader = fileReader;
    }

    public List<PurseImportParsedRow> parse(Path file) throws IOException {
        TabularImportData data = fileReader.read(file);
        validateHeaders(data.headers());
        List<PurseImportParsedRow> rows = new ArrayList<>();
        for (TabularImportRow row : data.rows()) {
            rows.add(parseRecord(row.values(), row.lineNumber()));
        }
        return rows;
    }

    private void validateHeaders(Set<String> headers) {
        for (String required : REQUIRED) {
            if (!headers.contains(required)) {
                throw new PurseImportException("Missing required column: " + required);
            }
        }
        if (!headers.contains("username") && !headers.contains("user_id")) {
            throw new PurseImportException("File must include username or user_id column");
        }
    }

    private PurseImportParsedRow parseRecord(Map<String, String> record, int lineNumber) {
        String typeRaw = record.get("transaction_type");
        if (typeRaw == null || typeRaw.isBlank()) {
            throw new PurseImportException("Line " + lineNumber + ": transaction_type is required");
        }
        TransactionType type;
        try {
            type = TransactionType.valueOf(typeRaw.trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new PurseImportException("Line " + lineNumber + ": invalid transaction_type");
        }
        if (type != TransactionType.CASH_IN && type != TransactionType.CASH_OUT) {
            throw new PurseImportException("Line " + lineNumber + ": only CASH_IN and CASH_OUT are allowed");
        }

        String amountRaw = record.get("amount");
        if (amountRaw == null || amountRaw.isBlank()) {
            throw new PurseImportException("Line " + lineNumber + ": amount is required");
        }
        BigDecimal amount = new BigDecimal(amountRaw.trim());
        if (amount.signum() <= 0) {
            throw new PurseImportException("Line " + lineNumber + ": amount must be positive");
        }

        Long userId = null;
        String username = null;
        String userIdRaw = record.get("user_id");
        if (userIdRaw != null && !userIdRaw.isBlank()) {
            userId = Long.parseLong(userIdRaw.trim());
        }
        String usernameRaw = record.get("username");
        if (usernameRaw != null && !usernameRaw.isBlank()) {
            username = usernameRaw.trim();
        }
        if (userId == null && username == null) {
            throw new PurseImportException("Line " + lineNumber + ": username or user_id is required");
        }

        String comment = record.get("comment");
        return new PurseImportParsedRow(lineNumber, userId, username, type, amount, comment);
    }
}
