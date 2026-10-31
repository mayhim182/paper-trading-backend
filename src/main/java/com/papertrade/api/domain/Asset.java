package com.papertrade.api.domain;

import com.papertrade.api.enums.AssetStatus;
import com.papertrade.api.enums.AssetType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "asset")
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "asset_id")
    private Long assetId;

    @Column(name = "asset_name", nullable = false)
    private String assetName;

    @Column(name = "asset_identifier_symbol", nullable = false, length = 64, unique = true)
    private String assetIdentifierSymbol;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_type", nullable = false, length = 16)
    private AssetType assetType;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_status", nullable = false, length = 32)
    private AssetStatus assetStatus;

    @Column(name = "asset_price", precision = 19, scale = 4)
    private BigDecimal assetPrice;

    @Column(name = "price_updated_at")
    private Instant priceUpdatedAt;

    public Long getAssetId() {
        return assetId;
    }

    public void setAssetId(Long assetId) {
        this.assetId = assetId;
    }

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = assetName;
    }

    public String getAssetIdentifierSymbol() {
        return assetIdentifierSymbol;
    }

    public void setAssetIdentifierSymbol(String assetIdentifierSymbol) {
        this.assetIdentifierSymbol = assetIdentifierSymbol;
    }

    public AssetType getAssetType() {
        return assetType;
    }

    public void setAssetType(AssetType assetType) {
        this.assetType = assetType;
    }

    public AssetStatus getAssetStatus() {
        return assetStatus;
    }

    public void setAssetStatus(AssetStatus assetStatus) {
        this.assetStatus = assetStatus;
    }

    public BigDecimal getAssetPrice() {
        return assetPrice;
    }

    public Instant getPriceUpdatedAt() {
        return priceUpdatedAt;
    }

    /** Price and its timestamp only change together, so there are no separate setters. */
    public void updatePrice(BigDecimal price, Instant updatedAt) {
        this.assetPrice = Objects.requireNonNull(price, "price");
        this.priceUpdatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }
}
