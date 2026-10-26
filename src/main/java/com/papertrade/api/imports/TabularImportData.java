package com.papertrade.api.imports;

import java.util.List;
import java.util.Set;

public record TabularImportData(Set<String> headers, List<TabularImportRow> rows) {}
