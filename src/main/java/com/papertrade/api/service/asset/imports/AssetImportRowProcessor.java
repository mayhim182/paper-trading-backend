package com.papertrade.api.service.asset.imports;

import com.papertrade.api.asset.imports.model.AssetImportRawRow;
import com.papertrade.api.asset.imports.model.AssetImportRowOutcome;
import com.papertrade.api.domain.Asset;
import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.enums.AssetType;
import com.papertrade.api.exception.AssetImportException;
import com.papertrade.api.repository.AssetRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetImportRowProcessor {

    private static final int PRICE_MAX_INTEGER_DIGITS = 15;
    private static final int PRICE_MAX_FRACTION_DIGITS = 4;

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
        BigDecimal price = parseOptionalPrice(row.assetPrice(), row.lineNumber());

        Asset asset = new Asset();
        asset.setAssetIdentifierSymbol(symbol);
        asset.setAssetName(name);
        asset.setAssetType(assetType);
        asset.setAssetStatus(status);
        if (price != null) {
            asset.updatePrice(price, Instant.now());
        }
        asset = assetRepository.save(asset);

        return outcome(row, AssetImportRowOutcome.RowStatus.CREATED, asset.getAssetId(), null);
    }

    private AssetImportRowOutcome updateExisting(Asset asset, AssetImportRawRow row) {
        boolean hasStatus = !normalize(row.status()).isEmpty();
        BigDecimal price = parseOptionalPrice(row.assetPrice(), row.lineNumber());
        if (!hasStatus && price == null) {
            return failed(row, "At least one of status or asset_price must be provided for updates");
        }
        if (hasStatus) {
            asset.setAssetStatus(parseStatus(row.status(), asset.getAssetStatus(), row.lineNumber()));
        }
        if (price != null) {
            asset.updatePrice(price, Instant.now());
        }
        asset = assetRepository.save(asset);
        return outcome(row, AssetImportRowOutcome.RowStatus.UPDATED, asset.getAssetId(), null);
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

    /** Blank means "no price in this row"; otherwise it must fit the asset_price column (NUMERIC(19, 4), > 0). */
    private static BigDecimal parseOptionalPrice(String raw, int lineNumber) {
        String value = normalize(raw);
        if (value.isEmpty()) {
            return null;
        }
        BigDecimal price;
        try {
            price = new BigDecimal(value);
        } catch (NumberFormatException ex) {
            throw new AssetImportException("Line " + lineNumber + ": invalid asset_price");
        }
        if (price.signum() <= 0) {
            throw new AssetImportException("Line " + lineNumber + ": asset_price must be positive");
        }
        BigDecimal stripped = price.stripTrailingZeros();
        if (stripped.scale() > PRICE_MAX_FRACTION_DIGITS
                || stripped.precision() - stripped.scale() > PRICE_MAX_INTEGER_DIGITS) {
            throw new AssetImportException("Line " + lineNumber
                    + ": asset_price allows at most 15 integer digits and 4 decimal places");
        }
        return price;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private static AssetImportRowOutcome failed(AssetImportRawRow row, String message) {
        return outcome(row, AssetImportRowOutcome.RowStatus.FAILED, null, message);
    }

    private static AssetImportRowOutcome outcome(
            AssetImportRawRow row, AssetImportRowOutcome.RowStatus rowStatus, Long assetId, String error) {
        return new AssetImportRowOutcome(
                row.lineNumber(),
                row.assetIdentifierSymbol(),
                row.assetName(),
                row.assetType(),
                row.status(),
                row.assetPrice(),
                rowStatus,
                assetId,
                error);
    }
}
