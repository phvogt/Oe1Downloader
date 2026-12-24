package at.or.vogt.oe1downloader.json.bean;

import java.util.List;
import java.util.Optional;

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
import at.or.vogt.oe1downloader.json.JsonGetter;

class ShowTest {

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(ShowTest.class);

    @Test
    void testShowBroadcast() throws Oe1Exception {
        final String methodname = "testShowBroadcast(): ";
        logger.info(methodname);

        final AppConfig config = TestConfig.testConfig();
        final DownloadService testDownloadService = new FileDownloadService(new HttpClientFactory(), config);
        final JsonGetter jsonGetter = new JsonGetter(testDownloadService, config);

        final List<ProgramDay> programs = jsonGetter.getProgram("src/test/resources/program/program_20200106.json");
        final Optional<Show> show = Show.from(programs.get(0).broadcasts().get(0));
        logger.info("{}show = {}", methodname, show);

        Assertions.assertTrue(show.isPresent());
        Assertions.assertEquals(92336L, show.get().getId());
        Assertions.assertEquals("20191230", show.get().getDay());
        Assertions.assertEquals("Ö1 Mittagsjournal", show.get().getTitle());
        Assertions.assertEquals("mit Nachrichten in englischer Sprache", show.get().getSubtitle());
        Assertions.assertEquals("2019-12-30T12:00", show.get().getScheduledStart().toString());
        Assertions.assertEquals("2019-12-30T13:00", show.get().getScheduledEnd().toString());
        Assertions.assertEquals("2019-12-30T12:00", show.get().getNiceTime().toString());
    }

    @Test
    void testFromNullBroadcast() {
        Assertions.assertTrue(Show.from(null).isEmpty());
    }

    @Test
    void testFromBroadcastWithoutId() {
        final BroadcastSummary broadcast = new BroadcastSummary("href", null, 20191230L, "program", "title",
                null, "2019-12-30T12:00:00+01:00", "2019-12-30T13:00:00+01:00", null, null,
                "2019-12-30T12:00:00+01:00", null);
        Assertions.assertTrue(Show.from(broadcast).isEmpty());
    }

    @Test
    void testFromBroadcastWithMissingDate() {
        final BroadcastSummary broadcast = new BroadcastSummary("href", 1L, 20191230L, "program", "title",
                null, null, "2019-12-30T13:00:00+01:00", null, null, "2019-12-30T12:00:00+01:00", null);
        Assertions.assertTrue(Show.from(broadcast).isEmpty());
    }

    @Test
    void testFromBroadcastWithMalformedDate() {
        final BroadcastSummary broadcast = new BroadcastSummary("href", 1L, 20191230L, "program", "title",
                null, "not-a-date", "2019-12-30T13:00:00+01:00", null, null, "2019-12-30T12:00:00+01:00", null);
        Assertions.assertTrue(Show.from(broadcast).isEmpty());
    }

    @Test
    void testFromBroadcastWithMalformedOptionalDate() {
        final BroadcastSummary broadcast = new BroadcastSummary("href", 1L, 20191230L, "program", "title",
                null, "2019-12-30T12:00:00+01:00", "2019-12-30T13:00:00+01:00", "not-a-date", null,
                "2019-12-30T12:00:00+01:00", null);
        final Optional<Show> show = Show.from(broadcast);
        Assertions.assertTrue(show.isPresent());
        Assertions.assertNull(show.get().getStart());
        Assertions.assertEquals("2019-12-30T12:00", show.get().getScheduledStart().toString());
    }

    @Test
    void testFromBroadcastWithNullProgramTitle() {
        final BroadcastSummary broadcast = new BroadcastSummary("href", 1L, 20191230L, null, "title",
                null, "2019-12-30T12:00:00+01:00", "2019-12-30T13:00:00+01:00", null, null,
                "2019-12-30T12:00:00+01:00", null);
        final Optional<Show> show = Show.from(broadcast);
        Assertions.assertTrue(show.isPresent());
        Assertions.assertEquals("", show.get().getProgramTitle());
    }

}
