package com.papertrade.api.repository;

import com.papertrade.api.domain.TradeTransaction;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TradeTransactionRepository extends JpaRepository<TradeTransaction, UUID> {

    List<TradeTransaction> findByUserIdOrderByTimestampAsc(Long userId);

    Page<TradeTransaction> findAllByOrderByTimestampDesc(Pageable pageable);

    Page<TradeTransaction> findByUserIdOrderByTimestampDesc(Long userId, Pageable pageable);
}
