package com.papertrade.api.service.trade;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.papertrade.api.config.PaperTradeProperties;
import com.papertrade.api.domain.TradeImport;
import com.papertrade.api.domain.User;
import com.papertrade.api.enums.TransactionType;
import com.papertrade.api.exception.InvalidUserListQueryException;
import com.papertrade.api.repository.TradeImportRepository;
import com.papertrade.api.repository.UserRepository;
import com.papertrade.api.model.response.TradeImportHistoryItemResponse;
import com.papertrade.api.model.response.TradeImportHistoryListResponse;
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
import java.util.Comparator;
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
    private final PaperTradeProperties properties;

    public TradeImportService(
            TradeImportRepository tradeImportRepository,
            TradeExecutionService tradeExecutionService,
            UserRepository userRepository,
            ObjectMapper objectMapper,
            PaperTradeProperties properties) {
        this.tradeImportRepository = tradeImportRepository;
        this.tradeExecutionService = tradeExecutionService;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Transactional
    public TradeImportResponse importCsv(MultipartFile file, Long initiatorId) {
        if (file == null || file.isEmpty()) {
            throw new TradeValidationException("File is required");
        }
        UUID importId = UUID.randomUUID();
        Instant startedAt = Instant.now();
        String fileName = file.getOriginalFilename();
        if (fileName == null || fileName.isBlank()) {
            fileName = "upload.csv";
        }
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
                            parsed.unitPrice,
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

        int totalRows = success + failed;
        String status = failed == 0 ? "COMPLETED" : (success == 0 ? "FAILED" : "PARTIAL");
        Instant finishedAt = Instant.now();
        TradeImportResponse response = new TradeImportResponse(
                importId,
                status,
                fileName,
                initiatorId,
                startedAt,
                startedAt,
                finishedAt,
                null,
                new TradeImportResponse.Progress(totalRows, totalRows),
                new TradeImportResponse.Summary(totalRows, success, failed),
                rows);
        persist(importId, response);
        return response;
    }

    @Transactional(readOnly = true)
    public TradeImportResponse getImport(UUID importId) {
        TradeImport job = tradeImportRepository
                .findById(importId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Import not found"));
        TradeImportResponse stored = readStoredResponse(job);
        if (stored.importId() == null || !importId.equals(stored.importId())) {
            return new TradeImportResponse(
                    importId,
                    stored.status(),
                    stored.fileName(),
                    stored.uploadedBy(),
                    stored.createdAt(),
                    stored.startedAt(),
                    stored.finishedAt(),
                    stored.fatalError(),
                    stored.progress(),
                    stored.summary(),
                    stored.rows());
        }
        return stored;
    }

    @Transactional(readOnly = true)
    public TradeImportHistoryListResponse listImportHistory(int page, int size) {
        int maxPageSize = properties.getUserList().getMaxPageSize();
        if (page < 0) {
            throw new InvalidUserListQueryException("Page index must be greater than or equal to 0");
        }
        if (size < 1 || size > maxPageSize) {
            throw new InvalidUserListQueryException("Page size must be between 1 and " + maxPageSize);
        }

        List<TradeImportHistoryItemResponse> sorted = tradeImportRepository.findAll().stream()
                .map(this::toHistoryItem)
                .sorted(Comparator.comparing(
                                TradeImportHistoryItemResponse::createdAt,
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(item -> item.importId().toString(), Comparator.reverseOrder()))
                .toList();

        int totalElements = sorted.size();
        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);
        List<TradeImportHistoryItemResponse> content = sorted.subList(fromIndex, toIndex);
        int totalPages = size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);

        return new TradeImportHistoryListResponse(content, page, size, totalElements, totalPages);
    }

    private TradeImportHistoryItemResponse toHistoryItem(TradeImport job) {
        TradeImportResponse stored = readStoredResponse(job);
        return new TradeImportHistoryItemResponse(
                job.getImportId(),
                stored.status(),
                stored.fileName(),
                stored.uploadedBy(),
                stored.createdAt(),
                stored.startedAt(),
                stored.finishedAt(),
                stored.fatalError(),
                stored.progress(),
                stored.summary());
    }

    private TradeImportResponse readStoredResponse(TradeImport job) {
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
        TransactionType side = TransactionType.valueOf(sideRaw.toUpperCase(Locale.ROOT));
        BigDecimal quantity = new BigDecimal(map.get("quantity"));
        if (map.containsKey("transaction_amount") && !map.get("transaction_amount").isBlank()) {
            throw new TradeValidationException(
                    "transaction_amount is not supported; provide price_per_asset (price per asset)");
        }
        if (map.containsKey("unit_price") && !map.get("unit_price").isBlank()) {
            throw new TradeValidationException(
                    "unit_price is not supported; use column price_per_asset (price per asset)");
        }
        String unitPriceRaw = map.get("price_per_asset");
        if (unitPriceRaw == null || unitPriceRaw.isBlank()) {
            throw new TradeValidationException("price_per_asset is required");
        }
        BigDecimal unitPrice = new BigDecimal(unitPriceRaw);
        Instant timestamp = map.get("timestamp") != null && !map.get("timestamp").isBlank()
                ? Instant.parse(map.get("timestamp"))
                : null;
        return new ParsedRow(username, userId, assetId, side, quantity, unitPrice, timestamp);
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
            TransactionType side,
            BigDecimal quantity,
            BigDecimal unitPrice,
            Instant timestamp) {}
}
