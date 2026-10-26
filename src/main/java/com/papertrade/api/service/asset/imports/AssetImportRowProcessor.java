package com.papertrade.api.service.asset.imports;

import com.papertrade.api.asset.imports.model.AssetImportRawRow;
import com.papertrade.api.asset.imports.model.AssetImportRowOutcome;
import com.papertrade.api.domain.Asset;
import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.enums.AssetType;
import com.papertrade.api.exception.AssetImportException;
import com.papertrade.api.repository.AssetRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetImportRowProcessor {

    private final AssetRepository assetRepository;

    public AssetImportRowProcessor(AssetRepository assetRepository) {
        this.assetRepository = assetRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AssetImportRowOutcome processRow(AssetImportRawRow row) {
        try {
            String symbol = normalize(row.assetIdentifierSymbol());
            if (symbol.isEmpty()) {
                return failed(row, "asset_identifier_symbol is required");
            }

            Optional<Asset> existing = assetRepository.findByAssetIdentifierSymbol(symbol);
            if (existing.isPresent()) {
                return updateExisting(existing.get(), row);
            }
            return createNew(row, symbol);
        } catch (Exception ex) {
            return failed(row, ex.getMessage() != null ? ex.getMessage() : "Row processing failed");
        }
    }

    private AssetImportRowOutcome createNew(AssetImportRawRow row, String symbol) {
        String name = normalize(row.assetName());
        if (name.isEmpty()) {
            return failed(row, "asset_name is required for new assets");
        }
        AssetType assetType = parseAssetType(row.assetType(), row.lineNumber());
        AssetStatus status = parseStatus(row.status(), AssetStatus.ACTIVE, row.lineNumber());

        Asset asset = new Asset();
        asset.setAssetIdentifierSymbol(symbol);
        asset.setAssetName(name);
        asset.setAssetType(assetType);
        asset.setAssetStatus(status);
        asset = assetRepository.save(asset);

        return new AssetImportRowOutcome(
                row.lineNumber(),
                row.assetIdentifierSymbol(),
                row.assetName(),
                row.assetType(),
                row.status(),
                AssetImportRowOutcome.RowStatus.CREATED,
                asset.getAssetId(),
                null);
    }

    private AssetImportRowOutcome updateExisting(Asset asset, AssetImportRawRow row) {
        if (normalize(row.status()).isEmpty()) {
            return failed(row, "status is required for updates");
        }
        asset.setAssetStatus(parseStatus(row.status(), asset.getAssetStatus(), row.lineNumber()));
        asset = assetRepository.save(asset);
        return new AssetImportRowOutcome(
                row.lineNumber(),
                row.assetIdentifierSymbol(),
                row.assetName(),
                row.assetType(),
                row.status(),
                AssetImportRowOutcome.RowStatus.UPDATED,
                asset.getAssetId(),
                null);
    }

    private static AssetType parseAssetType(String raw, int lineNumber) {
        String value = normalize(raw);
        if (value.isEmpty()) {
            throw new AssetImportException("Line " + lineNumber + ": asset_type is required");
        }
        try {
            return AssetType.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new AssetImportException("Line " + lineNumber + ": invalid asset_type");
        }
    }

    private static AssetStatus parseStatus(String raw, AssetStatus defaultStatus, int lineNumber) {
        String value = normalize(raw);
        if (value.isEmpty()) {
            return defaultStatus;
        }
        try {
            return AssetStatus.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new AssetImportException("Line " + lineNumber + ": invalid status");
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private static AssetImportRowOutcome failed(AssetImportRawRow row, String message) {
        return new AssetImportRowOutcome(
                row.lineNumber(),
                row.assetIdentifierSymbol(),
                row.assetName(),
                row.assetType(),
                row.status(),
                AssetImportRowOutcome.RowStatus.FAILED,
                null,
                message);
    }
}
