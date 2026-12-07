package toni.lib.config;

import java.util.Locale;

/**
 * Which file a config goes in: {@code config/<modid>-client.toml}, {@code -common.toml} or {@code -server.toml}, the
 * names the Forge / NeoForge config system used. A CLIENT config is not read or written on a dedicated server (its
 * values stay at their defaults there). A SERVER config is one file for the whole game folder and is not sent to
 * clients.
 */
public enum ConfigType {
    CLIENT,
    COMMON,
    SERVER;

    public String fileName(String modId) {
        return modId + "-" + name().toLowerCase(Locale.ROOT) + ".toml";
    }
}
