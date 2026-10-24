package com.papertrade.api.service.asset.imports;

import com.papertrade.api.config.PaperTradeProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AssetImportStorageService {

    private final Path storageRoot;

    public AssetImportStorageService(PaperTradeProperties properties) throws IOException {
        this.storageRoot = Path.of(properties.getAssetImport().getStorageDirectory());
        Files.createDirectories(storageRoot);
    }

    public Path store(UUID importId, MultipartFile file) throws IOException {
        String original = file.getOriginalFilename();
        String suffix = original != null && original.contains(".")
                ? original.substring(original.lastIndexOf('.'))
                : ".csv";
        Path target = storageRoot.resolve(importId + suffix);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        }
        return target;
    }

    public void deleteIfExists(String storagePath) {
        if (storagePath == null) {
            return;
        }
        try {
            Files.deleteIfExists(Path.of(storagePath));
        } catch (IOException ignored) {
            // best-effort cleanup
        }
    }
}
