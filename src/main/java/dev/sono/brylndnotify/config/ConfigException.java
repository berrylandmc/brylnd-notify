package dev.sono.brylndnotify.config;

/**
 * Thrown when a configuration file cannot be read or parsed.
 */
public final class ConfigException extends Exception {

    public ConfigException(String message) {
        super(message);
    }

    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
