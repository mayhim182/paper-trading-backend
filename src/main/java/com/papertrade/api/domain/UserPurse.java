package com.papertrade.api.domain;

import com.papertrade.api.enums.PurseEntryStatus;
import com.papertrade.api.enums.PurseTransactionType;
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
import java.util.UUID;

@Entity
@Table(name = "user_purse")
public class UserPurse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "purse_entry_id")
    private Long purseEntryId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "initiator_id")
    private Long initiatorId;

    @Column(name = "transaction_id")
    private UUID transactionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false)
    private PurseTransactionType transactionType;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false)
    private BigDecimal balance;

    private String comment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PurseEntryStatus status;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Long getPurseEntryId() {
        return purseEntryId;
    }

    public void setPurseEntryId(Long purseEntryId) {
        this.purseEntryId = purseEntryId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getInitiatorId() {
        return initiatorId;
    }

    public void setInitiatorId(Long initiatorId) {
        this.initiatorId = initiatorId;
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(UUID transactionId) {
        this.transactionId = transactionId;
    }

    public PurseTransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(PurseTransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public PurseEntryStatus getStatus() {
        return status;
    }

    public void setStatus(PurseEntryStatus status) {
        this.status = status;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
