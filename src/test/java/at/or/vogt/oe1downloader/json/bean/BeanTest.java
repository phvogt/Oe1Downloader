package at.or.vogt.oe1downloader.json.bean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for the JSON DTO records and the {@link Show} accessors.
 */
class BeanTest {

    @Test
    void testBroadcastSummaryAccessors() {
        final List<StreamRef> streams = List.of(new StreamRef("stream-1"));
        final BroadcastSummary broadcast = new BroadcastSummary("href", 42L, 20191230L, "program", "title",
                "subtitle", "2019-12-30T12:00:00+01:00", "2019-12-30T13:00:00+01:00", "2019-12-30T12:05:00+01:00",
                "2019-12-30T12:55:00+01:00", "2019-12-30T12:00:00+01:00", streams);
        Assertions.assertEquals("href", broadcast.href());
        Assertions.assertEquals(42L, broadcast.id());
        Assertions.assertEquals(20191230L, broadcast.broadcastDay());
        Assertions.assertEquals("program", broadcast.programTitle());
        Assertions.assertEquals("title", broadcast.title());
        Assertions.assertEquals("subtitle", broadcast.subtitle());
        Assertions.assertEquals("2019-12-30T12:00:00+01:00", broadcast.scheduledStartISO());
        Assertions.assertEquals("2019-12-30T13:00:00+01:00", broadcast.scheduledEndISO());
        Assertions.assertEquals("2019-12-30T12:05:00+01:00", broadcast.startISO());
        Assertions.assertEquals("2019-12-30T12:55:00+01:00", broadcast.endISO());
        Assertions.assertEquals("2019-12-30T12:00:00+01:00", broadcast.niceTimeISO());
        Assertions.assertEquals(streams, broadcast.streams());
        Assertions.assertNotNull(broadcast.toString());
        Assertions.assertEquals(broadcast, new BroadcastSummary("href", 42L, 20191230L, "program", "title",
                "subtitle", "2019-12-30T12:00:00+01:00", "2019-12-30T13:00:00+01:00", "2019-12-30T12:05:00+01:00",
                "2019-12-30T12:55:00+01:00", "2019-12-30T12:00:00+01:00", streams));
        Assertions.assertEquals(broadcast.hashCode(), broadcast.hashCode());
    }

    @Test
    void testProgramDayAccessors() {
        final List<BroadcastSummary> broadcasts = List.of();
        final ProgramDay day = new ProgramDay(20191230L, broadcasts);
        Assertions.assertEquals(20191230L, day.day());
        Assertions.assertEquals(broadcasts, day.broadcasts());
        Assertions.assertNotNull(day.toString());
        Assertions.assertEquals(day, new ProgramDay(20191230L, broadcasts));
        Assertions.assertEquals(day.hashCode(), day.hashCode());
    }

    @Test
    void testStreamRefAccessors() {
        final StreamRef stream = new StreamRef("stream-1");
        Assertions.assertEquals("stream-1", stream.loopStreamId());
        Assertions.assertNotNull(stream.toString());
        Assertions.assertEquals(stream, new StreamRef("stream-1"));
        Assertions.assertEquals(stream.hashCode(), stream.hashCode());
    }

    @Test
    void testShowGettersAndToString() {
        final LocalDateTime start = LocalDateTime.of(2019, 12, 30, 12, 0);
        final LocalDateTime end = LocalDateTime.of(2019, 12, 30, 13, 0);
        final Show show = new Show(42L, "href", "program", "title", "20191230", "subtitle", start, end, start, end,
                start);
        Assertions.assertEquals(42L, show.getId());
        Assertions.assertEquals("href", show.getHref());
        Assertions.assertEquals("program", show.getProgramTitle());
        Assertions.assertEquals("title", show.getTitle());
        Assertions.assertEquals("20191230", show.getDay());
        Assertions.assertEquals("subtitle", show.getSubtitle());
        Assertions.assertEquals(start, show.getScheduledStart());
        Assertions.assertEquals(end, show.getScheduledEnd());
        Assertions.assertEquals(start, show.getStart());
        Assertions.assertEquals(end, show.getEnd());
        Assertions.assertEquals(start, show.getNiceTime());
        Assertions.assertTrue(show.toString().contains("id=42"));
    }

    @Test
    void testShowConstructorNullProgramTitleBecomesEmpty() {
        final LocalDateTime time = LocalDateTime.of(2019, 12, 30, 12, 0);
        final Show show = new Show(42L, "href", null, "title", "20191230", null, time, time, null, null, time);
        Assertions.assertEquals("", show.getProgramTitle());
        Assertions.assertNull(show.getStart());
        Assertions.assertNull(show.getEnd());
    }

    @Test
    void testFromBroadcastWithNullBroadcastDayAndSubtitle() {
        final BroadcastSummary broadcast = new BroadcastSummary("href", 42L, null, "program", "title", null,
                "2019-12-30T12:00:00+01:00", "2019-12-30T13:00:00+01:00", null, null,
                "2019-12-30T12:00:00+01:00", null);
        final Optional<Show> show = Show.from(broadcast);
        Assertions.assertTrue(show.isPresent());
        Assertions.assertNull(show.get().getDay());
        Assertions.assertNull(show.get().getSubtitle());
    }

    @Test
    void testFromBroadcastWithHtmlSubtitle() {
        final BroadcastSummary broadcast = new BroadcastSummary("href", 42L, 20191230L, "program", "title",
                "<p>mit <b>Irene</b> Suchy.</p>", "2019-12-30T12:00:00+01:00", "2019-12-30T13:00:00+01:00", null,
                null, "2019-12-30T12:00:00+01:00", null);
        final Optional<Show> show = Show.from(broadcast);
        Assertions.assertTrue(show.isPresent());
        Assertions.assertEquals("mit Irene Suchy.", show.get().getSubtitle());
    }

    @Test
    void testFromBroadcastWithMissingNiceTime() {
        final BroadcastSummary broadcast = new BroadcastSummary("href", 42L, 20191230L, "program", "title", null,
                "2019-12-30T12:00:00+01:00", "2019-12-30T13:00:00+01:00", null, null, null, null);
        Assertions.assertTrue(Show.from(broadcast).isEmpty());
    }

    @Test
    void testFromBroadcastWithMalformedScheduledEnd() {
        final BroadcastSummary broadcast = new BroadcastSummary("href", 42L, 20191230L, "program", "title", null,
                "2019-12-30T12:00:00+01:00", "not-a-date", null, null, "2019-12-30T12:00:00+01:00", null);
        Assertions.assertTrue(Show.from(broadcast).isEmpty());
    }

}
