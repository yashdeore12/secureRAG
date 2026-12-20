package com.securerag.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Locale;
import java.util.Map;

/**
 * Binds dev-only seed passwords from environment variables (see application-dev.properties).
 * Never hardcode or commit real passwords in source code or properties files.
 */
@ConfigurationProperties(prefix = "app.dev-seed")
public record DevSeedProperties(String defaultPassword, Map<String, String> passwords) {

    /**
     * Resolves a user's dev seed password: prefers a per-user override
     * (DEV_SEED_PASSWORD_<USERNAME>), falls back to DEV_SEED_DEFAULT_PASSWORD,
     * and fails fast with a clear error if neither is set.
     */
    public String resolvePassword(String username) {
        String perUser = passwords != null ? passwords.get(username) : null;
        if (perUser != null && !perUser.isBlank()) {
            return perUser;
        }
        if (defaultPassword != null && !defaultPassword.isBlank()) {
            return defaultPassword;
        }
        String envName = "DEV_SEED_PASSWORD_" + username.toUpperCase(Locale.ROOT);
        throw new IllegalStateException(
                "Missing dev seed password for user '" + username
                        + "'. Set " + envName + " or DEV_SEED_DEFAULT_PASSWORD.");
    }
}

