package com.papertrade.api.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "paper-trade")
public class PaperTradeProperties {

    private Cors cors = new Cors();
    private Bootstrap bootstrap = new Bootstrap();
    private Jwt jwt = new Jwt();
    private PurseImport purseImport = new PurseImport();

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
}
