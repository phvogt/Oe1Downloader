package at.or.vogt.oe1downloader.config;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import at.or.vogt.oe1downloader.EventLogger;
import at.or.vogt.oe1downloader.Oe1Exception;

/**
 * Loads an {@link AppConfig} from a {@code .properties} file.
 *
 * <p>
 * Called once at startup (from {@code Main}); the resulting immutable
 * {@link AppConfig} is then injected into the components that need it, so no
 * component re-reads the file. {@link #fromProperties(Properties)} is kept
 * separate from file I/O so the parsing and validation can be unit-tested
 * without touching the filesystem.
 * </p>
 */
public final class AppConfigLoader {

    /** Default configuration file. */
    public static final Path DEFAULT_CONFIG_FILE = Path.of("conf/config.properties");

    /** Logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(AppConfigLoader.class);

    /** Event logger. */
    private static final Logger EVENTLOGGER = EventLogger.getLogger();

    private AppConfigLoader() {
    }

    /**
     * Loads the configuration from the default file
     * ({@code conf/config.properties}).
     * @return the loaded configuration
     * @throws Oe1Exception if the file cannot be read or a value is invalid
     */
    public static AppConfig load() throws Oe1Exception {
        return load(DEFAULT_CONFIG_FILE);
    }

    /**
     * Loads the configuration from the given file.
     * @param configFile configuration file to load
     * @return the loaded configuration
     * @throws Oe1Exception if the file cannot be read or a value is invalid
     */
    public static AppConfig load(final Path configFile) throws Oe1Exception {
        LOGGER.info("loading properties from {}.", configFile);
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(configFile)) {
            properties.load(in);
        } catch (final IOException e) {
            final String message = "could not load " + configFile;
            LOGGER.error(message, e);
            EVENTLOGGER.error(message);
            throw new Oe1Exception(message, e);
        }
        return fromProperties(properties);
    }

    /**
     * Builds an {@link AppConfig} from already-loaded properties, applying the
     * defaults from {@link AppConfig} for missing or blank values.
     * @param properties raw properties, may be empty
     * @return the typed configuration
     * @throws Oe1Exception if a value is present but invalid
     */
    public static AppConfig fromProperties(final Properties properties) throws Oe1Exception {
        try {
            return new AppConfig(parseInt(properties, "number_of_parallel_downloads", AppConfig.DEFAULT_PARALLEL_DOWNLOADS),
                    parseInt(properties, "number_of_retries", AppConfig.DEFAULT_MAX_RETRIES),
                    parseDouble(properties, "download_percentage_for_success", AppConfig.DEFAULT_SUCCESS_PERCENTAGE),
                    parsePath(properties, "target_directory", AppConfig.DEFAULT_TARGET_DIR),
                    parseUri(properties, "json_broadcasts_url", AppConfig.DEFAULT_JSON_URL),
                    parseString(properties, "mp3_base_url", AppConfig.DEFAULT_MP3_BASE_URL),
                    parseString(properties, "user_agent_string", AppConfig.DEFAULT_USER_AGENT),
                    parseDumpJsonDir(properties));
        } catch (final IllegalArgumentException e) {
            throw new Oe1Exception("invalid configuration: " + e.getMessage(), e);
        }
    }

    private static int parseInt(final Properties properties, final String key, final int defaultValue) {
        final String value = properties.getProperty(key);
        if (StringUtils.isBlank(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (final NumberFormatException e) {
            throw new IllegalArgumentException("invalid integer for " + key + ": '" + value + "'", e);
        }
    }

    private static double parseDouble(final Properties properties, final String key, final double defaultValue) {
        final String value = properties.getProperty(key);
        if (StringUtils.isBlank(value)) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (final NumberFormatException e) {
            throw new IllegalArgumentException("invalid number for " + key + ": '" + value + "'", e);
        }
    }

    private static Path parsePath(final Properties properties, final String key, final Path defaultValue) {
        final String value = properties.getProperty(key);
        if (StringUtils.isBlank(value)) {
            return defaultValue;
        }
        return Path.of(value.trim());
    }

    private static URI parseUri(final Properties properties, final String key, final URI defaultValue) {
        final String value = properties.getProperty(key);
        if (StringUtils.isBlank(value)) {
            return defaultValue;
        }
        try {
            return new URI(value.trim());
        } catch (final URISyntaxException e) {
            throw new IllegalArgumentException("invalid URI for " + key + ": '" + value + "'", e);
        }
    }

    private static String parseString(final Properties properties, final String key, final String defaultValue) {
        final String value = properties.getProperty(key);
        return StringUtils.isBlank(value) ? defaultValue : value.trim();
    }

    private static Path parseDumpJsonDir(final Properties properties) {
        final String value = properties.getProperty("dump_json_location");
        return StringUtils.isBlank(value) ? null : Path.of(value.trim());
    }

}
