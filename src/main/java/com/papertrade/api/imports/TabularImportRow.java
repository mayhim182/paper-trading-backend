package com.papertrade.api.imports;

import java.util.Map;

public record TabularImportRow(int lineNumber, Map<String, String> values) {}
