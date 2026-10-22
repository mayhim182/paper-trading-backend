package com.papertrade.api.repository;

import com.papertrade.api.domain.AssetImport;
import com.papertrade.api.enums.AssetImportStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetImportRepository extends JpaRepository<AssetImport, UUID> {

    List<AssetImport> findByStatusOrderByCreatedAtAsc(AssetImportStatus status);

    Page<AssetImport> findAll(Pageable pageable);
}
