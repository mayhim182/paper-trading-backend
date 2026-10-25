package com.papertrade.api.repository;

import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.domain.UserHoldingId;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserHoldingRepository extends JpaRepository<UserHolding, UserHoldingId> {

    List<UserHolding> findById_UserId(Long userId);

    Page<UserHolding> findById_UserId(Long userId, Pageable pageable);

    List<UserHolding> findById_AssetId(Long assetId);
}
