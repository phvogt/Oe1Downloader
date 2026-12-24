package at.or.vogt.oe1downloader.config;

import java.nio.file.Path;

import at.or.vogt.oe1downloader.Oe1Exception;

/**
 * Shared test fixtures for the injected {@link AppConfig}.
 */
public final class TestConfig {

    /** Path of the test configuration file. */
    public static final Path TEST_CONFIG_FILE = Path.of("src/test/resources/config.properties");

    private TestConfig() {
    }

    /**
     * Loads the test configuration from {@code src/test/resources/config.properties}.
     * @return the test configuration
     */
    public static AppConfig testConfig() throws Oe1Exception {
        return AppConfigLoader.load(TEST_CONFIG_FILE);
    }

    /**
     * A config with the test file's values except for the success percentage,
     * so threshold tests can pin the value they exercise.
     * @param successPercentage success percentage to use
     * @return the test configuration with the given success percentage
     */
    public static AppConfig testConfigWithSuccessPercentage(final double successPercentage) throws Oe1Exception {
        final AppConfig base = testConfig();
        return new AppConfig(base.parallelDownloads(), base.maxRetries(), successPercentage, base.targetDir(),
                base.jsonUrl(), base.mp3BaseUrl(), base.userAgent(), base.dumpJsonDir());
    }

}
