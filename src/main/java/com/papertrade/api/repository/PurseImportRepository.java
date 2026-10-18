package com.papertrade.api.repository;

import com.papertrade.api.domain.PurseImport;
import com.papertrade.api.domain.PurseImportStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurseImportRepository extends JpaRepository<PurseImport, UUID> {

    List<PurseImport> findByStatusOrderByCreatedAtAsc(PurseImportStatus status);

    Page<PurseImport> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
