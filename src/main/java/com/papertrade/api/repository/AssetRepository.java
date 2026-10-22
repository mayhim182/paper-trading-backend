package com.papertrade.api.repository;

import com.papertrade.api.domain.Asset;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AssetRepository extends JpaRepository<Asset, Long>, JpaSpecificationExecutor<Asset> {

    boolean existsByAssetIdentifierSymbol(String assetIdentifierSymbol);

    Optional<Asset> findByAssetIdentifierSymbol(String assetIdentifierSymbol);
}
