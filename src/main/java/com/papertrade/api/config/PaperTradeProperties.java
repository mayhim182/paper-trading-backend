package com.papertrade.api.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "paper-trade")
public class PaperTradeProperties {

    private Cors cors = new Cors();
    private Bootstrap bootstrap = new Bootstrap();
    private Jwt jwt = new Jwt();
    private PurseImport purseImport = new PurseImport();
    private UserList userList = new UserList();
    private AssetList assetList = new AssetList();
    private TradeList tradeList = new TradeList();
    private HoldingList holdingList = new HoldingList();
    private AssetImport assetImport = new AssetImport();

    public Cors getCors() {
        return cors;
    }

    public void setCors(Cors cors) {
        this.cors = cors;
    }

    public Bootstrap getBootstrap() {
        return bootstrap;
    }

    public void setBootstrap(Bootstrap bootstrap) {
        this.bootstrap = bootstrap;
    }

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public PurseImport getPurseImport() {
        return purseImport;
    }

    public void setPurseImport(PurseImport purseImport) {
        this.purseImport = purseImport;
    }

    public UserList getUserList() {
        return userList;
    }

    public void setUserList(UserList userList) {
        this.userList = userList;
    }

    public AssetList getAssetList() {
        return assetList;
    }

    public void setAssetList(AssetList assetList) {
        this.assetList = assetList;
    }

    public TradeList getTradeList() {
        return tradeList;
    }

    public void setTradeList(TradeList tradeList) {
        this.tradeList = tradeList;
    }

    public HoldingList getHoldingList() {
        return holdingList;
    }

    public void setHoldingList(HoldingList holdingList) {
        this.holdingList = holdingList;
    }

    public AssetImport getAssetImport() {
        return assetImport;
    }

    public void setAssetImport(AssetImport assetImport) {
        this.assetImport = assetImport;
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:4200");

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class Bootstrap {
        private Admin admin = new Admin();

        public Admin getAdmin() {
            return admin;
        }

        public void setAdmin(Admin admin) {
            this.admin = admin;
        }

        public static class Admin {
            private String username = "admin";
            private String password = "changeme";

            public String getUsername() {
                return username;
            }

            public void setUsername(String username) {
                this.username = username;
            }

            public String getPassword() {
                return password;
            }

            public void setPassword(String password) {
                this.password = password;
            }
        }
    }

    public static class Jwt {
        private String secret = "change-this-secret-to-at-least-32-characters-long";
        private long expirationSeconds = 86400;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getExpirationSeconds() {
            return expirationSeconds;
        }

        public void setExpirationSeconds(long expirationSeconds) {
            this.expirationSeconds = expirationSeconds;
        }
    }

    public static class PurseImport {
        private String storageDirectory = System.getProperty("java.io.tmpdir") + "/paper-trade/imports";
        private int maxRows = 10_000;
        private long pollDelayMs = 3_000;
        private int staleProcessingMinutes = 30;
        private boolean pollerEnabled = true;

        public String getStorageDirectory() {
            return storageDirectory;
        }

        public void setStorageDirectory(String storageDirectory) {
            this.storageDirectory = storageDirectory;
        }

        public int getMaxRows() {
            return maxRows;
        }

        public void setMaxRows(int maxRows) {
            this.maxRows = maxRows;
        }

        public long getPollDelayMs() {
            return pollDelayMs;
        }

        public void setPollDelayMs(long pollDelayMs) {
            this.pollDelayMs = pollDelayMs;
        }

        public int getStaleProcessingMinutes() {
            return staleProcessingMinutes;
        }

        public void setStaleProcessingMinutes(int staleProcessingMinutes) {
            this.staleProcessingMinutes = staleProcessingMinutes;
        }

        public boolean isPollerEnabled() {
            return pollerEnabled;
        }

        public void setPollerEnabled(boolean pollerEnabled) {
            this.pollerEnabled = pollerEnabled;
        }
    }

    public static class UserList {
        private int maxPageSize = 100;
        private int maxFilters = 10;
        private int maxSortFields = 3;

        public int getMaxPageSize() {
            return maxPageSize;
        }

        public void setMaxPageSize(int maxPageSize) {
            this.maxPageSize = maxPageSize;
        }

        public int getMaxFilters() {
            return maxFilters;
        }

        public void setMaxFilters(int maxFilters) {
            this.maxFilters = maxFilters;
        }

        public int getMaxSortFields() {
            return maxSortFields;
        }

        public void setMaxSortFields(int maxSortFields) {
            this.maxSortFields = maxSortFields;
        }
    }

    public static class HoldingList {
        private int maxPageSize = 100;
        private int maxFilters = 10;
        private int maxSortFields = 3;

        public int getMaxPageSize() {
            return maxPageSize;
        }

        public void setMaxPageSize(int maxPageSize) {
            this.maxPageSize = maxPageSize;
        }

        public int getMaxFilters() {
            return maxFilters;
        }

        public void setMaxFilters(int maxFilters) {
            this.maxFilters = maxFilters;
        }

        public int getMaxSortFields() {
            return maxSortFields;
        }

        public void setMaxSortFields(int maxSortFields) {
            this.maxSortFields = maxSortFields;
        }
    }

    public static class TradeList {
        private int maxPageSize = 100;
        private int maxFilters = 10;
        private int maxSortFields = 3;

        public int getMaxPageSize() {
            return maxPageSize;
        }

        public void setMaxPageSize(int maxPageSize) {
            this.maxPageSize = maxPageSize;
        }

        public int getMaxFilters() {
            return maxFilters;
        }

        public void setMaxFilters(int maxFilters) {
            this.maxFilters = maxFilters;
        }

        public int getMaxSortFields() {
            return maxSortFields;
        }

        public void setMaxSortFields(int maxSortFields) {
            this.maxSortFields = maxSortFields;
        }
    }

    public static class AssetList {
        private int maxPageSize = 100;
        private int maxFilters = 10;
        private int maxSortFields = 3;

        public int getMaxPageSize() {
            return maxPageSize;
        }

        public void setMaxPageSize(int maxPageSize) {
            this.maxPageSize = maxPageSize;
        }

        public int getMaxFilters() {
            return maxFilters;
        }

        public void setMaxFilters(int maxFilters) {
            this.maxFilters = maxFilters;
        }

        public int getMaxSortFields() {
            return maxSortFields;
        }

        public void setMaxSortFields(int maxSortFields) {
            this.maxSortFields = maxSortFields;
        }
    }

    public static class AssetImport {
        private String storageDirectory = System.getProperty("java.io.tmpdir") + "/paper-trade/asset-imports";
        private int maxRows = 10_000;
        private long pollDelayMs = 3_000;
        private int staleProcessingMinutes = 30;
        private boolean pollerEnabled = true;

        public String getStorageDirectory() {
            return storageDirectory;
        }

        public void setStorageDirectory(String storageDirectory) {
            this.storageDirectory = storageDirectory;
        }

        public int getMaxRows() {
            return maxRows;
        }

        public void setMaxRows(int maxRows) {
            this.maxRows = maxRows;
        }

        public long getPollDelayMs() {
            return pollDelayMs;
        }

        public void setPollDelayMs(long pollDelayMs) {
            this.pollDelayMs = pollDelayMs;
        }

        public int getStaleProcessingMinutes() {
            return staleProcessingMinutes;
        }

        public void setStaleProcessingMinutes(int staleProcessingMinutes) {
            this.staleProcessingMinutes = staleProcessingMinutes;
        }

        public boolean isPollerEnabled() {
            return pollerEnabled;
        }

        public void setPollerEnabled(boolean pollerEnabled) {
            this.pollerEnabled = pollerEnabled;
        }
    }
}
