package com.papertrade.api.service.trade;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.papertrade.api.domain.TradeImport;
import com.papertrade.api.domain.User;
import com.papertrade.api.enums.TradeTransactionType;
import com.papertrade.api.repository.TradeImportRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.model.response.TradeImportResponse;
import com.papertrade.api.exception.TradeValidationException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TradeImportService {

    private final TradeImportRepository tradeImportRepository;
    private final TradeExecutionService tradeExecutionService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public TradeImportService(
            TradeImportRepository tradeImportRepository,
            TradeExecutionService tradeExecutionService,
            UserRepository userRepository,
            ObjectMapper objectMapper) {
        this.tradeImportRepository = tradeImportRepository;
        this.tradeExecutionService = tradeExecutionService;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public TradeImportResponse importCsv(MultipartFile file, Long initiatorId) {
        if (file == null || file.isEmpty()) {
            throw new TradeValidationException("File is required");
        }
        UUID importId = UUID.randomUUID();
        List<TradeImportResponse.TradeImportRowResult> rows = new ArrayList<>();
        int success = 0;
        int failed = 0;

        try (BufferedReader reader =
                new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader);
            int line = 1;
            for (CSVRecord record : parser) {
                line++;
                try {
                    ParsedRow parsed = parseRow(record);
                    User user = resolveUser(parsed.username, parsed.userId);
                    tradeExecutionService.executeTrade(
                            user.getUserId(),
                            parsed.assetId,
                            parsed.side,
                            parsed.quantity,
                            parsed.transactionAmount,
                            initiatorId,
                            parsed.timestamp);
                    rows.add(new TradeImportResponse.TradeImportRowResult(
                            line, user.getUsername(), user.getUserId(), "SUCCESS", null));
                    success++;
                } catch (Exception ex) {
                    failed++;
                    rows.add(new TradeImportResponse.TradeImportRowResult(
                            line, null, null, "FAILED", ex.getMessage()));
                }
            }
        } catch (IOException ex) {
            throw new TradeValidationException("Failed to read CSV");
        }

        TradeImportResponse response =
                new TradeImportResponse(importId, "COMPLETED", success + failed, success, failed, rows);
        persist(importId, response);
        return response;
    }

    @Transactional(readOnly = true)
    public TradeImportResponse getImport(UUID importId) {
        TradeImport job = tradeImportRepository
                .findById(importId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import not found"));
        try {
            return objectMapper.readValue(job.getResultJson(), TradeImportResponse.class);
        } catch (JsonProcessingException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Corrupt import record");
        }
    }

    private void persist(UUID importId, TradeImportResponse response) {
        TradeImport job = new TradeImport();
        job.setImportId(importId);
        try {
            job.setResultJson(objectMapper.writeValueAsString(response));
        } catch (JsonProcessingException ex) {
            throw new TradeValidationException("Failed to store import result");
        }
        tradeImportRepository.save(job);
    }

    private User resolveUser(String username, Long userId) {
        if (userId != null) {
            return userRepository.findById(userId).orElseThrow(() -> new TradeValidationException("User not found"));
        }
        if (username == null || username.isBlank()) {
            throw new TradeValidationException("username or user_id required");
        }
        return userRepository
                .findByUsername(username.trim())
                .orElseThrow(() -> new TradeValidationException("User not found: " + username));
    }

    private ParsedRow parseRow(CSVRecord record) {
        Map<String, String> map = new HashMap<>();
        record.toMap().forEach((k, v) -> map.put(k.toLowerCase(Locale.ROOT).trim(), v != null ? v.trim() : ""));
        Long userId = parseLong(map.get("user_id"));
        String username = map.get("username");
        Long assetId = parseLong(map.get("asset_id"));
        if (assetId == null) {
            throw new TradeValidationException("asset_id required");
        }
        String sideRaw = map.get("side");
        if (sideRaw == null) {
            throw new TradeValidationException("side required");
        }
        TradeTransactionType side = TradeTransactionType.valueOf(sideRaw.toUpperCase(Locale.ROOT));
        BigDecimal quantity = new BigDecimal(map.get("quantity"));
        String amountRaw = map.get("transaction_amount");
        if (amountRaw == null || amountRaw.isBlank()) {
            amountRaw = map.get("unit_price");
        }
        BigDecimal amount = new BigDecimal(amountRaw);
        if (map.containsKey("unit_price") && !map.containsKey("transaction_amount")) {
            amount = amount.multiply(quantity);
        }
        Instant timestamp = map.get("timestamp") != null && !map.get("timestamp").isBlank()
                ? Instant.parse(map.get("timestamp"))
                : null;
        return new ParsedRow(username, userId, assetId, side, quantity, amount, timestamp);
    }

    private static Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Long.parseLong(value);
    }

    private record ParsedRow(
            String username,
            Long userId,
            Long assetId,
            TradeTransactionType side,
            BigDecimal quantity,
            BigDecimal transactionAmount,
            Instant timestamp) {}
}
