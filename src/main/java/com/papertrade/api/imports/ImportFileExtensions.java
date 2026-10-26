package com.papertrade.api.imports;

import java.util.Locale;
import java.util.Set;

public final class ImportFileExtensions {

    public static final String SUPPORTED_MESSAGE = "Only CSV, XLS, and XLSX files are supported";

    private static final Set<String> ALLOWED = Set.of(".csv", ".xls", ".xlsx");

    private ImportFileExtensions() {}

    public static boolean isSupported(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return false;
        }
        String lower = originalFilename.toLowerCase(Locale.ROOT);
        return ALLOWED.stream().anyMatch(lower::endsWith);
    }
}
