package com.papertrade.api.repository;

import com.papertrade.api.domain.TradeTransaction;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TradeTransactionRepository extends JpaRepository<TradeTransaction, UUID> {
}
