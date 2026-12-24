package at.or.vogt.oe1downloader.config;

import java.net.URI;
import java.nio.file.Path;

import at.or.vogt.oe1downloader.Oe1Exception;
import java.util.Properties;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tests for {@link AppConfig} and {@link AppConfigLoader}.
 */
class AppConfigTest {

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(AppConfigTest.class);

    @Test
    void testLoadTestConfigFile() throws Oe1Exception {
        final AppConfig config = AppConfigLoader.load(TestConfig.TEST_CONFIG_FILE);
        Assertions.assertEquals(3, config.parallelDownloads());
        Assertions.assertEquals(3, config.maxRetries());
        Assertions.assertEquals(85.0, config.successPercentage(), 0.001);
        Assertions.assertEquals(Path.of("./150826"), config.targetDir());
        Assertions.assertEquals(URI.create("https://audioapi.orf.at/oe1/json/4.0/broadcasts?_o=oe1.orf.at"),
                config.jsonUrl());
        Assertions.assertEquals(
                "https://loopstream01.apa.at/?channel=oe1&shoutcast=0&player=radiothek_v1&referer=oe1.orf.at&_={0}&userid=00000000-1111-2222-aaaa-333333333333&id={1}",
                config.mp3BaseUrl());
        Assertions.assertEquals(Path.of("logs/testdir/"), config.dumpJsonDir());
        logger.info("config = {}", config);
    }

    @Test
    void testFromPropertiesEmptyUsesDefaults() throws Oe1Exception {
        final AppConfig config = AppConfigLoader.fromProperties(new Properties());
        Assertions.assertEquals(AppConfig.DEFAULT_PARALLEL_DOWNLOADS, config.parallelDownloads());
        Assertions.assertEquals(AppConfig.DEFAULT_MAX_RETRIES, config.maxRetries());
        Assertions.assertEquals(AppConfig.DEFAULT_SUCCESS_PERCENTAGE, config.successPercentage(), 0.001);
        Assertions.assertEquals(AppConfig.DEFAULT_TARGET_DIR, config.targetDir());
        Assertions.assertEquals(AppConfig.DEFAULT_JSON_URL, config.jsonUrl());
        Assertions.assertEquals(AppConfig.DEFAULT_MP3_BASE_URL, config.mp3BaseUrl());
        Assertions.assertEquals(AppConfig.DEFAULT_USER_AGENT, config.userAgent());
        Assertions.assertNull(config.dumpJsonDir());
    }

    @Test
    void testFromPropertiesParsesValues() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("number_of_parallel_downloads", "5");
        properties.setProperty("number_of_retries", "2");
        properties.setProperty("download_percentage_for_success", "90.5");
        properties.setProperty("target_directory", "./downloads");
        properties.setProperty("json_broadcasts_url", "https://example.org/broadcasts");
        properties.setProperty("mp3_base_url", "https://example.org/mp3?_={0}&id={1}");
        properties.setProperty("user_agent_string", "TestAgent/1.0");
        properties.setProperty("dump_json_location", "logs/dump/");

        final AppConfig config = AppConfigLoader.fromProperties(properties);
        Assertions.assertEquals(5, config.parallelDownloads());
        Assertions.assertEquals(2, config.maxRetries());
        Assertions.assertEquals(90.5, config.successPercentage(), 0.001);
        Assertions.assertEquals(Path.of("./downloads"), config.targetDir());
        Assertions.assertEquals(URI.create("https://example.org/broadcasts"), config.jsonUrl());
        Assertions.assertEquals("https://example.org/mp3?_={0}&id={1}", config.mp3BaseUrl());
        Assertions.assertEquals("TestAgent/1.0", config.userAgent());
        Assertions.assertEquals(Path.of("logs/dump/"), config.dumpJsonDir());
    }

    @Test
    void testFromPropertiesBlankValuesUseDefaults() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("number_of_parallel_downloads", " ");
        properties.setProperty("dump_json_location", "");

        final AppConfig config = AppConfigLoader.fromProperties(properties);
        Assertions.assertEquals(AppConfig.DEFAULT_PARALLEL_DOWNLOADS, config.parallelDownloads());
        Assertions.assertNull(config.dumpJsonDir());
    }

    @Test
    void testFromPropertiesInvalidIntegerFailsFast() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("number_of_retries", "three");
        final Oe1Exception exception = Assertions
                .assertThrows(Oe1Exception.class, () -> AppConfigLoader.fromProperties(properties));
        Assertions.assertTrue(exception.getMessage().contains("number_of_retries"));
    }

    @Test
    void testFromPropertiesInvalidPercentageFailsFast() {
        final Properties properties = new Properties();
        properties.setProperty("download_percentage_for_success", "101.0");
        Assertions.assertThrows(Oe1Exception.class, () -> AppConfigLoader.fromProperties(properties));
    }

    @Test
    void testLoadMissingFileFailsFast() throws Oe1Exception {
        final Oe1Exception exception = Assertions.assertThrows(Oe1Exception.class,
                () -> AppConfigLoader.load(Path.of("asdf.properties")));
        Assertions.assertEquals("could not load asdf.properties", exception.getMessage());
    }

    @Test
    void testMp3UrlFormatsPlaceholders() throws Oe1Exception {
        final AppConfig config = AppConfigLoader.fromProperties(new Properties());
        Assertions.assertEquals(
                "https://loopstream01.apa.at/?channel=oe1&shoutcast=0&player=radiothek_v1&referer=oe1.orf.at&_=1578309254805&id=2020-01-02_0459_tl_51_7DaysThu1_1161013.mp3",
                config.mp3Url(1578309254805L, "2020-01-02_0459_tl_51_7DaysThu1_1161013.mp3"));
    }

    @Test
    void testValidationRejectsInvalidValues() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AppConfig(0, 3, 100.0,
                AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL, AppConfig.DEFAULT_MP3_BASE_URL,
                AppConfig.DEFAULT_USER_AGENT, null));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AppConfig(3, 0, 100.0,
                AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL, AppConfig.DEFAULT_MP3_BASE_URL,
                AppConfig.DEFAULT_USER_AGENT, null));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AppConfig(3, 3, 0.0,
                AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL, AppConfig.DEFAULT_MP3_BASE_URL,
                AppConfig.DEFAULT_USER_AGENT, null));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AppConfig(3, 3, 100.0,
                AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL, "http://example.org/?id=",
                AppConfig.DEFAULT_USER_AGENT, null));
        Assertions.assertThrows(NullPointerException.class, () -> new AppConfig(3, 3, 100.0, null,
                AppConfig.DEFAULT_JSON_URL, AppConfig.DEFAULT_MP3_BASE_URL, AppConfig.DEFAULT_USER_AGENT, null));
    }

    @Test
    void testValidationRejectsRemainingInvalidValues() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AppConfig(3, 3, 100.1,
                AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL, AppConfig.DEFAULT_MP3_BASE_URL,
                AppConfig.DEFAULT_USER_AGENT, null));
        Assertions.assertThrows(NullPointerException.class, () -> new AppConfig(3, 3, 100.0,
                AppConfig.DEFAULT_TARGET_DIR, null, AppConfig.DEFAULT_MP3_BASE_URL, AppConfig.DEFAULT_USER_AGENT,
                null));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AppConfig(3, 3, 100.0,
                AppConfig.DEFAULT_TARGET_DIR, URI.create("ftp://example.org/broadcasts"),
                AppConfig.DEFAULT_MP3_BASE_URL, AppConfig.DEFAULT_USER_AGENT, null));
        Assertions.assertThrows(NullPointerException.class, () -> new AppConfig(3, 3, 100.0,
                AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL, null, AppConfig.DEFAULT_USER_AGENT, null));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AppConfig(3, 3, 100.0,
                AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL, "https://example.org/?id={1}",
                AppConfig.DEFAULT_USER_AGENT, null));
        Assertions.assertThrows(NullPointerException.class, () -> new AppConfig(3, 3, 100.0,
                AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL, AppConfig.DEFAULT_MP3_BASE_URL, null,
                null));
        Assertions.assertThrows(IllegalArgumentException.class, () -> new AppConfig(3, 3, 100.0,
                AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL, AppConfig.DEFAULT_MP3_BASE_URL, " ",
                null));
    }

    @Test
    void testFromPropertiesInvalidNumberFailsFast() {
        final Properties properties = new Properties();
        properties.setProperty("download_percentage_for_success", "high");
        final Oe1Exception exception = Assertions
                .assertThrows(Oe1Exception.class, () -> AppConfigLoader.fromProperties(properties));
        Assertions.assertTrue(exception.getMessage().contains("download_percentage_for_success"));
    }

    @Test
    void testFromPropertiesInvalidUriFailsFast() {
        final Properties properties = new Properties();
        properties.setProperty("json_broadcasts_url", "http://exa mple.org");
        final Oe1Exception exception = Assertions
                .assertThrows(Oe1Exception.class, () -> AppConfigLoader.fromProperties(properties));
        Assertions.assertTrue(exception.getMessage().contains("json_broadcasts_url"));
    }

    @Test
    void testFromPropertiesInvalidValueFailsFast() {
        final Properties properties = new Properties();
        properties.setProperty("number_of_parallel_downloads", "0");
        final Oe1Exception exception = Assertions
                .assertThrows(Oe1Exception.class, () -> AppConfigLoader.fromProperties(properties));
        Assertions.assertTrue(exception.getMessage().startsWith("invalid configuration: "));
    }

    @Test
    void testFromPropertiesTrimsValues() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("number_of_parallel_downloads", " 5 ");
        properties.setProperty("target_directory", " ./downloads ");
        properties.setProperty("user_agent_string", " TestAgent/1.0 ");

        final AppConfig config = AppConfigLoader.fromProperties(properties);
        Assertions.assertEquals(5, config.parallelDownloads());
        Assertions.assertEquals(Path.of("./downloads"), config.targetDir());
        Assertions.assertEquals("TestAgent/1.0", config.userAgent());
    }

    @Test
    void testEqualsAndHashCode() {
        final AppConfig first = new AppConfig(3, 3, 100.0, AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL,
                AppConfig.DEFAULT_MP3_BASE_URL, AppConfig.DEFAULT_USER_AGENT, null);
        final AppConfig second = new AppConfig(3, 3, 100.0, AppConfig.DEFAULT_TARGET_DIR, AppConfig.DEFAULT_JSON_URL,
                AppConfig.DEFAULT_MP3_BASE_URL, AppConfig.DEFAULT_USER_AGENT, null);
        Assertions.assertEquals(first, second);
        Assertions.assertEquals(first.hashCode(), second.hashCode());
        Assertions.assertNotEquals(first, new AppConfig(4, 3, 100.0, AppConfig.DEFAULT_TARGET_DIR,
                AppConfig.DEFAULT_JSON_URL, AppConfig.DEFAULT_MP3_BASE_URL, AppConfig.DEFAULT_USER_AGENT, null));
    }

}
