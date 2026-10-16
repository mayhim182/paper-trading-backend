package com.papertrade.api.repository;

import com.papertrade.api.domain.PurseImport;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurseImportRepository extends JpaRepository<PurseImport, UUID> {
}
