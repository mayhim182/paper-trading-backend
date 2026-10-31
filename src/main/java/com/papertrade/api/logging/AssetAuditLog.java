package com.papertrade.api.logging;

import com.papertrade.api.enums.AssetType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AssetAuditLog {

    private static final Logger log = LoggerFactory.getLogger(AssetAuditLog.class);

    public void assetCreated(Long assetId, String assetIdentifierSymbol, AssetType assetType, Long createdByAdminId) {
        log.info(
                "event=asset.created assetId={} assetIdentifierSymbol={} assetType={} createdBy={}",
                assetId,
                assetIdentifierSymbol,
                assetType,
                createdByAdminId);
    }

    public void creationRejected(String assetIdentifierSymbol, String reason) {
        log.warn(
                "event=asset.creation.rejected assetIdentifierSymbol={} reason={}",
                assetIdentifierSymbol,
                reason);
    }

    public void assetViewed(Long assetId, Long requestedByAdminId) {
        log.info("event=asset.viewed assetId={} requestedBy={}", assetId, requestedByAdminId);
    }

    public void assetUpdated(Long assetId, Long updatedByAdminId, String updatedFields) {
        log.info("event=asset.updated assetId={} updatedBy={} fields={}", assetId, updatedByAdminId, updatedFields);
    }

    public void assetsListed(Long requestedByAdminId, int page, int size, long totalElements, int filterCount) {
        log.info(
                "event=asset.list requestedBy={} page={} size={} totalElements={} filterCount={}",
                requestedByAdminId,
                page,
                size,
                totalElements,
                filterCount);
    }

    public void assetsExported(Long requestedByAdminId, String format, int assetCount) {
        log.info("event=asset.export requestedBy={} format={} assetCount={}", requestedByAdminId, format, assetCount);
    }

    public void assetImportsListed(Long requestedByAdminId, int page, int size, long totalElements) {
        log.info(
                "event=asset.import.list requestedBy={} page={} size={} totalElements={}",
                requestedByAdminId,
                page,
                size,
                totalElements);
    }
}
