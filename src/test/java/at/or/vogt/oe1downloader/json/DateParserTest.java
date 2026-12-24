package at.or.vogt.oe1downloader.json;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link DateParser}.
 */
class DateParserTest {

    @Test
    void testParseISOValid() {
        final Optional<LocalDateTime> result = DateParser.parseISO("2017-04-29T08:15:00+02:00");
        Assertions.assertTrue(result.isPresent());
        Assertions.assertEquals(LocalDateTime.of(2017, 4, 29, 8, 15), result.get());
    }

    @Test
    void testParseISONullIsEmpty() {
        Assertions.assertTrue(DateParser.parseISO(null).isEmpty());
    }

    @Test
    void testParseISOMalformedIsEmpty() {
        Assertions.assertTrue(DateParser.parseISO("not-a-date").isEmpty());
        Assertions.assertTrue(DateParser.parseISO("").isEmpty());
        Assertions.assertTrue(DateParser.parseISO("2017-04-29").isEmpty());
    }

    @Test
    void testGetEpochMillis() {
        Assertions.assertEquals(0L, DateParser.getEpochMillis(LocalDateTime.of(1970, 1, 1, 0, 0)));
        Assertions.assertEquals(86400000L, DateParser.getEpochMillis(LocalDateTime.of(1970, 1, 2, 0, 0)));
    }

}
