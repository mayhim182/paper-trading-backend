package com.papertrade.api.repository;

import com.papertrade.api.domain.Transaction;
import com.papertrade.api.enums.TransactionType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface TransactionRepository extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {

    List<Transaction> findByUserIdOrderByTimestampAsc(Long userId);

    List<Transaction> findByUserIdAndTransactionTypeInOrderByTimestampAsc(
            Long userId, Collection<TransactionType> transactionTypes);

    Page<Transaction> findByTransactionTypeInOrderByTimestampDesc(
            Collection<TransactionType> transactionTypes, Pageable pageable);

    Page<Transaction> findByUserIdAndTransactionTypeInOrderByTimestampDesc(
            Long userId, Collection<TransactionType> transactionTypes, Pageable pageable);

    Page<Transaction> findByUserIdAndTransactionTypeInAndTimestampBetweenOrderByTimestampAsc(
            Long userId,
            Collection<TransactionType> transactionTypes,
            Instant from,
            Instant to,
            Pageable pageable);
}
