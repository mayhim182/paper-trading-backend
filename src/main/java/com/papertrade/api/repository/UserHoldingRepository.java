package com.papertrade.api.repository;

import com.papertrade.api.domain.UserHolding;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserHoldingRepository extends JpaRepository<UserHolding, Long> {

    List<UserHolding> findByUserIdAndQuantityGreaterThan(Long userId, BigDecimal minQuantity);

    List<UserHolding> findByUserIdAndAssetIdAndQuantityGreaterThanOrderByUpdatedAtAsc(
            Long userId, Long assetId, BigDecimal minQuantity);

    List<UserHolding> findByAssetIdAndQuantityGreaterThan(Long assetId, BigDecimal minQuantity);
}
