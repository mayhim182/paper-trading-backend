package com.papertrade.api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class UserHoldingId implements Serializable {

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "asset_id")
    private Long assetId;

    public UserHoldingId() {
    }

    public UserHoldingId(Long userId, Long assetId) {
        this.userId = userId;
        this.assetId = assetId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getAssetId() {
        return assetId;
    }

    public void setAssetId(Long assetId) {
        this.assetId = assetId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof UserHoldingId that)) {
            return false;
        }
        return Objects.equals(userId, that.userId) && Objects.equals(assetId, that.assetId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, assetId);
    }
}
