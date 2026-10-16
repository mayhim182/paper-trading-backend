package com.papertrade.api.repository;

import com.papertrade.api.domain.UserHolding;
import com.papertrade.api.domain.UserHoldingId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserHoldingRepository extends JpaRepository<UserHolding, UserHoldingId> {
}
