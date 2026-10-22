package com.papertrade.api.asset.imports.model;

import java.util.ArrayList;
import java.util.List;

public class AssetImportResultDocument {

    private String fileName;
    private Long uploadedBy;
    private String fatalError;
    private Progress progress = new Progress();
    private Summary summary = new Summary();
    private List<AssetImportRowOutcome> rows = new ArrayList<>();

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Long getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(Long uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public String getFatalError() {
        return fatalError;
    }

    public void setFatalError(String fatalError) {
        this.fatalError = fatalError;
    }

    public Progress getProgress() {
        return progress;
    }

    public void setProgress(Progress progress) {
        this.progress = progress;
    }

    public Summary getSummary() {
        return summary;
    }

    public void setSummary(Summary summary) {
        this.summary = summary;
    }

    public List<AssetImportRowOutcome> getRows() {
        return rows;
    }

    public void setRows(List<AssetImportRowOutcome> rows) {
        this.rows = rows;
    }

    public static class Progress {
        private int processedRows;
        private int totalRows;

        public int getProcessedRows() {
            return processedRows;
        }

        public void setProcessedRows(int processedRows) {
            this.processedRows = processedRows;
        }

        public int getTotalRows() {
            return totalRows;
        }

        public void setTotalRows(int totalRows) {
            this.totalRows = totalRows;
        }
    }

    public static class Summary {
        private int totalRows;
        private int successRows;
        private int failedRows;

        public int getTotalRows() {
            return totalRows;
        }

        public void setTotalRows(int totalRows) {
            this.totalRows = totalRows;
        }

        public int getSuccessRows() {
            return successRows;
        }

        public void setSuccessRows(int successRows) {
            this.successRows = successRows;
        }

        public int getFailedRows() {
            return failedRows;
        }

        public void setFailedRows(int failedRows) {
            this.failedRows = failedRows;
        }
    }
}
