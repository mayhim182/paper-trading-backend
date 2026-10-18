package com.papertrade.api.repository;

import com.papertrade.api.domain.Asset;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    Optional<Asset> findByAssetNameIgnoreCase(String assetName);
}
