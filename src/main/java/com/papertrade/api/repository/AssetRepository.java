package com.papertrade.api.repository;

import com.papertrade.api.domain.Asset;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    boolean existsByAssetIdentifierSymbol(String assetIdentifierSymbol);
}
