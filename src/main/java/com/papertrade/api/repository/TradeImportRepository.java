package com.papertrade.api.repository;

import com.papertrade.api.domain.TradeImport;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TradeImportRepository extends JpaRepository<TradeImport, UUID> {
}
