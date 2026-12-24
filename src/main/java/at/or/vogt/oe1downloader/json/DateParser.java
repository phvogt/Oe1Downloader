package at.or.vogt.oe1downloader.json;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/**
 * Parser for dates.
 */
public final class DateParser {

    private DateParser() {
    }

    /**
     * Parses the ISO date.
     * @param isodate ISO date
     * @return parsed date, or {@link Optional#empty()} if {@code isodate} is
     *         {@code null} or malformed
     */
    public static Optional<LocalDateTime> parseISO(final String isodate) {
        if (isodate == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDateTime.parse(isodate, DateTimeFormatter.ISO_DATE_TIME));
        } catch (final DateTimeParseException e) {
            return Optional.empty();
        }
    }

    /**
     * Gets the epoch milli seconds.
     * @param ldt LocalDateTime
     * @return millis
     */
    public static long getEpochMillis(final LocalDateTime ldt) {
        return ldt.toInstant(ZoneOffset.UTC).toEpochMilli();
    }

}
