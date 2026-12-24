package at.or.vogt.oe1downloader.rules;

import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import at.or.vogt.oe1downloader.Oe1Exception;
import at.or.vogt.oe1downloader.config.TestConfig;

/**
 * Tests for {@link RuleSetLoader}.
 */
class RuleSetLoaderTest {

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(RuleSetLoaderTest.class);

    @Test
    void testLoadTestConfigFile() throws Oe1Exception {
        final RulesVO rules = RuleSetLoader.load(TestConfig.TEST_CONFIG_FILE);
        Assertions.assertEquals(10, rules.getRules().size());
        final RuleVO first = rules.getRules().get(0);
        Assertions.assertEquals("01", first.getName());
        Assertions.assertEquals("Vom Leben der Natur", first.getTitle());
        Assertions.assertEquals("", first.getTime());
        Assertions.assertEquals(0, first.getMp3StartIndex());
        Assertions.assertEquals("natur", first.getMp3Postfix());
        logger.info("rules = {}", rules.getRules());
    }

    @Test
    void testFromPropertiesEmptyYieldsNoRules() throws Oe1Exception {
        final RulesVO rules = RuleSetLoader.fromProperties(new Properties());
        Assertions.assertTrue(rules.getRules().isEmpty());
    }

    @Test
    void testFromPropertiesParsesRules() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("rules.01.shortTitle", "Vom Leben der Natur");
        properties.setProperty("rules.01.time", "");
        properties.setProperty("rules.01.mp3StartIndex", "0");
        properties.setProperty("rules.01.mp3postfix", "natur");
        properties.setProperty("rules.08.shortTitle", "Radiokolleg");
        properties.setProperty("rules.08.time", "09:05");
        properties.setProperty("rules.08.mp3StartIndex", "60");
        properties.setProperty("rules.08.mp3postfix", "kolleg");
        properties.setProperty("unrelated", "ignored");

        final RulesVO rules = RuleSetLoader.fromProperties(properties);
        Assertions.assertEquals(2, rules.getRules().size());
        Assertions.assertEquals("01", rules.getRules().get(0).getName());
        Assertions.assertEquals("08", rules.getRules().get(1).getName());
        Assertions.assertEquals("09:05", rules.getRules().get(1).getTime());
        Assertions.assertEquals(60, rules.getRules().get(1).getMp3StartIndex());
    }

    @Test
    void testPropertyMapStripsPrefixAndSorts() {
        final Properties properties = new Properties();
        properties.setProperty("rules.02.shortTitle", "Wissen aktuell");
        properties.setProperty("rules.01.shortTitle", "Vom Leben der Natur");
        properties.setProperty("other", "ignored");

        final Map<String, String> result = RuleSetLoader.propertyMap(properties, RuleSetLoader.RULES_PREFIX);
        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals("01.shortTitle", result.keySet().iterator().next());
    }

    @Test
    void testMalformedRuleEntryFailsFast() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("rules.noDot", "value");
        Assertions.assertThrows(Oe1Exception.class, () -> RuleSetLoader.fromProperties(properties));
    }

    @Test
    void testMissingStartIndexFailsFast() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("rules.01.shortTitle", "Vom Leben der Natur");
        Assertions.assertThrows(Oe1Exception.class, () -> RuleSetLoader.fromProperties(properties));
    }

    @Test
    void testInvalidStartIndexFailsFast() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("rules.01.mp3StartIndex", "zero");
        Assertions.assertThrows(Oe1Exception.class, () -> RuleSetLoader.fromProperties(properties));
    }

    @Test
    void testInvalidTimeFailsFast() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("rules.01.mp3StartIndex", "0");
        properties.setProperty("rules.01.mp3postfix", "natur");
        properties.setProperty("rules.01.time", "9 o'clock");
        Assertions.assertThrows(Oe1Exception.class, () -> RuleSetLoader.fromProperties(properties));
    }

    @Test
    void testMissingPostfixFailsFast() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("rules.01.mp3StartIndex", "0");
        Assertions.assertThrows(Oe1Exception.class, () -> RuleSetLoader.fromProperties(properties));
    }

    @Test
    void testLoadMissingFileFailsFast() throws Oe1Exception {
        final Oe1Exception exception = Assertions.assertThrows(Oe1Exception.class,
                () -> RuleSetLoader.load(Path.of("asdf.properties")));
        Assertions.assertEquals("could not load asdf.properties", exception.getMessage());
    }

    @Test
    void testBlankStartIndexFailsFast() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("rules.01.mp3StartIndex", " ");
        properties.setProperty("rules.01.mp3postfix", "natur");
        final Oe1Exception exception = Assertions
                .assertThrows(Oe1Exception.class, () -> RuleSetLoader.fromProperties(properties));
        Assertions.assertTrue(exception.getMessage().contains("missing mp3StartIndex"));
    }

    @Test
    void testBlankPostfixFailsFast() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("rules.01.mp3StartIndex", "0");
        properties.setProperty("rules.01.mp3postfix", " ");
        final Oe1Exception exception = Assertions
                .assertThrows(Oe1Exception.class, () -> RuleSetLoader.fromProperties(properties));
        Assertions.assertTrue(exception.getMessage().contains("missing mp3postfix"));
    }

    @Test
    void testNegativeStartIndexFailsFast() throws Oe1Exception {
        final Properties properties = new Properties();
        properties.setProperty("rules.01.mp3StartIndex", "-1");
        properties.setProperty("rules.01.mp3postfix", "natur");
        Assertions.assertThrows(Oe1Exception.class, () -> RuleSetLoader.fromProperties(properties));
    }

    @Test
    void testParseMapRejectsBlankKeyParts() {
        final Map<String, String> map = new java.util.LinkedHashMap<>();
        map.put(".shortTitle", "value");
        Assertions.assertThrows(Oe1Exception.class, () -> RuleSetLoader.parseMap(map));
    }

    @Test
    void testParseMapGroupsByRuleName() throws Oe1Exception {
        final Map<String, String> map = new java.util.LinkedHashMap<>();
        map.put("01.shortTitle", "Vom Leben der Natur");
        map.put("01.mp3StartIndex", "0");
        map.put("08.shortTitle", "Radiokolleg");

        final Map<String, Map<String, String>> result = RuleSetLoader.parseMap(map);
        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals("Vom Leben der Natur", result.get("01").get("shortTitle"));
        Assertions.assertEquals("0", result.get("01").get("mp3StartIndex"));
        Assertions.assertEquals("Radiokolleg", result.get("08").get("shortTitle"));
    }

}
