package at.or.vogt.oe1downloader.rules;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import at.or.vogt.oe1downloader.Oe1Exception;
import at.or.vogt.oe1downloader.config.AppConfig;
import at.or.vogt.oe1downloader.config.TestConfig;
import at.or.vogt.oe1downloader.download.DownloadService;
import at.or.vogt.oe1downloader.download.FileDownloadService;
import at.or.vogt.oe1downloader.download.HttpClientFactory;
import at.or.vogt.oe1downloader.download.RecordVO;
import at.or.vogt.oe1downloader.json.JsonGetter;
import at.or.vogt.oe1downloader.json.bean.ProgramDay;
import at.or.vogt.oe1downloader.json.bean.Show;

/**
 * Tests the {@link RulesVO}.
 */
class RulesVOTest {

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(RulesVOTest.class);

    /**
     * Tests the rules.
     */
    @Test
    void testRules() throws Oe1Exception {

        final Map<String, Map<String, String>> rules = RuleSetLoader
                .parseMap(RuleSetLoader.propertyMap(loadTestProperties(), RuleSetLoader.RULES_PREFIX));
        Assertions.assertNotNull(rules);

        final String methodname = "logRules(): ";
        final Set<String> rulesKeys = rules.keySet();
        Assertions.assertNotNull(rulesKeys);
        Assertions.assertTrue(rulesKeys.size() > 0);

        final Map<String, String> rule01 = rules.get("01");
        Assertions.assertNotNull(rule01);
        final String rule01ShortTitle = rule01.get("shortTitle");
        Assertions.assertNotNull(rule01ShortTitle);
        Assertions.assertEquals("Vom Leben der Natur", rule01ShortTitle);

        for (final String rulesKey : rulesKeys) {
            logger.info(methodname + "rule = {}", rulesKey);
            final Map<String, String> rulesMap = rules.get(rulesKey);
            final Set<String> ruleNames = rulesMap.keySet();
            for (final String ruleName : ruleNames) {
                final String ruleValue = rulesMap.get(ruleName);
                logger.info(methodname + "  {} = {}", ruleName, ruleValue);
            }
        }
    }

    /**
     * Tests the Matching
     */
    @Test
    void testMatching() throws Oe1Exception {

        final String methodname = "testMatching(): ";

        final AppConfig config = TestConfig.testConfig();
        final DownloadService downloadService = new FileDownloadService(new HttpClientFactory(), config);

        final JsonGetter jsonGetter = new JsonGetter(downloadService, config);

        final List<ProgramDay> programs = jsonGetter.getProgram("src/test/resources/program/program_20200106.json");

        final RulesVO dut = RuleSetLoader.load(TestConfig.TEST_CONFIG_FILE);
        final RuleIndexCounter counter = new RuleIndexCounter();
        final List<RecordVO> records = dut.checkForRecords(programs, counter);
        for (final RecordVO recordVO : records) {
            logger.info("{}recordVO = {}", methodname, recordVO);
        }
        Assertions.assertEquals(1, records.size());
    }

    /**
     * Tests {@link at.or.vogt.oe1downloader.rules.RulesVO#matches(RuleVO, Show)}.
     */
    @Test
    void testMatches() {

        final LocalDateTime now = LocalDateTime.now();
        final String time = now.format(DateTimeFormatter.ofPattern("HH:mm"));

        final RuleVO rule = new RuleVO("name", "title", time, 60, "mp3postfix");

        // Show matches title
        final Show show = new Show(15, "href", "yyy", "title", "day", "subtitle", now, now, now, now, now);
        Assertions.assertTrue(RulesVO.matches(rule, show));

        // Show matches programTitle
        final Show showTitle = new Show(15, "href", "title", "zzz", "day", "subtitle", now, now, now, now, now);
        Assertions.assertTrue(RulesVO.matches(rule, showTitle));

        // Show does not match because of title
        final Show showNotTitle = new Show(15, "href", "yyy", "xxx", "day", "subtitle", now, now, now, now, now);
        Assertions.assertFalse(RulesVO.matches(rule, showNotTitle));

        // Show does not match because of time
        final Show showNotTime = new Show(15, "href", "yyy", "xxx", "day", "subtitle", now, now, now, now, now);
        Assertions.assertFalse(RulesVO.matches(rule, showNotTime));

    }

    @Test
    void testCheckForRecordsDayRuleIndexCounterNoBroadcasts() throws Oe1Exception {

        final String methodname = "testCheckForRecordsDayRuleIndexCounterNoBroadcasts(): ";
        logger.info(methodname);

        final AppConfig config = TestConfig.testConfig();
        final DownloadService downloadService = new FileDownloadService(new HttpClientFactory(), config);

        final JsonGetter jsonGetter = new JsonGetter(downloadService, config);

        final List<ProgramDay> programs = jsonGetter.getProgram("src/test/resources/program/program_none.json");

        final RulesVO dut = RuleSetLoader.load(TestConfig.TEST_CONFIG_FILE);
        final RuleIndexCounter counter = new RuleIndexCounter();
        final List<RecordVO> records = dut.checkForRecords(programs, counter);
        Assertions.assertNotNull(records);
        Assertions.assertEquals(0, records.size());

    }

    /**
     * Tests that {@link RulesVO#matches(RuleVO, Show)} is null-safe for a show
     * without title, program title or nice time.
     */
    @Test
    void testMatchesNullSafe() {

        final LocalDateTime now = LocalDateTime.now();
        final RuleVO rule = new RuleVO("name", "title", "12:00", 60, "mp3postfix");
        final Show show = new Show(15, "href", null, null, "day", null, now, now, now, now, null);
        Assertions.assertFalse(RulesVO.matches(rule, show));

        final RuleVO untimedRule = new RuleVO("name", "", "", 60, "mp3postfix");
        Assertions.assertTrue(RulesVO.matches(untimedRule, show));
    }

    /**
     * Tests that a {@link ProgramDay} without broadcasts yields no records.
     */
    @Test
    void testCheckForRecordsNullBroadcasts() {

        final RulesVO dut = new RulesVO(List.of(new RuleVO("01", "title", "", 0, "postfix")));
        final List<RecordVO> records = dut.checkForRecords(new ProgramDay(20191230L, null), new RuleIndexCounter());
        Assertions.assertTrue(records.isEmpty());
    }

    /**
     * Tests that a {@link ProgramDay} with a null broadcast entry is skipped.
     */
    @Test
    void testCheckForRecordsSkipsNullBroadcast() {

        final RulesVO dut = new RulesVO(List.of(new RuleVO("01", "title", "", 0, "postfix")));
        final List<RecordVO> records = dut.checkForRecords(
                new ProgramDay(20191230L, java.util.Collections.singletonList(null)), new RuleIndexCounter());
        Assertions.assertTrue(records.isEmpty());
    }

    private static Properties loadTestProperties() {
        try (final InputStream in = Files.newInputStream(TestConfig.TEST_CONFIG_FILE)) {
            final Properties properties = new Properties();
            properties.load(in);
            return properties;
        } catch (final IOException e) {
            throw new RuntimeException(e);
        }
    }

}
