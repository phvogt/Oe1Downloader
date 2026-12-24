package at.or.vogt.oe1downloader.json.bean;

import java.time.LocalDateTime;
import java.util.Optional;

import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import at.or.vogt.oe1downloader.json.DateParser;

/**
 * A broadcast mapped to the fields the rules and the downloader actually use.
 *
 * <p>Instances are only created through {@link #from(BroadcastSummary)}, which
 * returns {@link Optional#empty()} for broadcasts that cannot be used (missing
 * id, missing or malformed dates) instead of throwing, so one bad entry in the
 * program guide does not abort the whole run.
 */
public class Show {

    /** Logger. */
    private static final Logger LOGGER = LoggerFactory.getLogger(Show.class);

    /** ID. */
    private final long id;
    /** HREF. */
    private final String href;
    /** Title. */
    private final String programTitle;
    /** Title. */
    private final String title;
    /** day. */
    private final String day;
    /** Title. */
    private final String subtitle;
    /** scheduled start. */
    private final LocalDateTime scheduledStart;
    /** scheduled end. */
    private final LocalDateTime scheduledEnd;
    /** start. */
    private final LocalDateTime start;
    /** end. */
    private final LocalDateTime end;
    /** niceTime. */
    private final LocalDateTime niceTime;

    /**
     * Maps a broadcast to a {@link Show}, or returns {@link Optional#empty()}
     * if the broadcast is unusable: {@code null}, no id, or a missing/malformed
     * date. The dates that drive matching and file naming
     * ({@code scheduledStart}, {@code scheduledEnd}, {@code niceTime}) are
     * required; {@code start} and {@code end} are best-effort and may be
     * {@code null}.
     *
     * @param broadcast the broadcast to map, may be {@code null}
     * @return the mapped show, or empty if the broadcast cannot be used
     */
    public static Optional<Show> from(final BroadcastSummary broadcast) {
        if (broadcast == null) {
            return Optional.empty();
        }
        if (broadcast.id() == null) {
            LOGGER.warn("skipping broadcast without id: {}", broadcast);
            return Optional.empty();
        }
        final Optional<LocalDateTime> scheduledStart = parseRequired(broadcast.scheduledStartISO(), broadcast);
        final Optional<LocalDateTime> scheduledEnd = parseRequired(broadcast.scheduledEndISO(), broadcast);
        final Optional<LocalDateTime> niceTime = parseRequired(broadcast.niceTimeISO(), broadcast);
        if (scheduledStart.isEmpty() || scheduledEnd.isEmpty() || niceTime.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Show(broadcast.id(), broadcast.href(),
                broadcast.programTitle() == null ? "" : broadcast.programTitle(), broadcast.title(),
                broadcast.broadcastDay() == null ? null : "" + broadcast.broadcastDay(),
                broadcast.subtitle() == null ? null : Jsoup.parse(broadcast.subtitle()).text(),
                scheduledStart.get(), scheduledEnd.get(), parseOptional(broadcast.startISO()).orElse(null),
                parseOptional(broadcast.endISO()).orElse(null), niceTime.get()));
    }

    /**
     * Parses a required ISO date, logging and returning {@link Optional#empty()}
     * when it is missing or malformed.
     *
     * @param isodate   ISO date, may be {@code null}
     * @param broadcast broadcast the date belongs to, for logging
     * @return parsed date, or empty if missing or malformed
     */
    private static Optional<LocalDateTime> parseRequired(final String isodate, final BroadcastSummary broadcast) {
        final Optional<LocalDateTime> result = DateParser.parseISO(isodate);
        if (result.isEmpty()) {
            LOGGER.warn("skipping broadcast {}: missing or malformed date {}", broadcast.id(), isodate);
        }
        return result;
    }

    /**
     * Parses a best-effort ISO date, returning {@link Optional#empty()} when it
     * is missing or malformed instead of failing the whole broadcast.
     *
     * @param isodate ISO date, may be {@code null}
     * @return parsed date, or empty if missing or malformed
     */
    private static Optional<LocalDateTime> parseOptional(final String isodate) {
        return DateParser.parseISO(isodate);
    }

    /**
     * Constructor.
     * @param id             id
     * @param href           href
     * @param programTitle   programTitle
     * @param title          title
     * @param day            day
     * @param subtitle       subtitle
     * @param scheduledStart scheduledStart
     * @param scheduledEnd   scheduledEnd
     * @param start          start
     * @param end            end
     * @param niceTime       niceTime
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public Show(final long id, final String href, final String programTitle, final String title, final String day,
            final String subtitle, final LocalDateTime scheduledStart, final LocalDateTime scheduledEnd,
            final LocalDateTime start, final LocalDateTime end, final LocalDateTime niceTime) {
        this.id = id;
        this.href = href;
        this.programTitle = programTitle == null ? "" : programTitle;
        this.title = title;
        this.day = day;
        this.subtitle = subtitle;
        this.scheduledStart = scheduledStart;
        this.scheduledEnd = scheduledEnd;
        this.start = start;
        this.end = end;
        this.niceTime = niceTime;
    }

    /**
     * Get the id.
     * @return the id
     */
    public long getId() {
        return id;
    }

    /**
     * Get the href.
     * @return the href
     */
    public String getHref() {
        return href;
    }

    /**
     * Get the programTitle.
     * @return the programTitle
     */
    public String getProgramTitle() {
        return programTitle;
    }

    /**
     * Get the title.
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Get the day.
     * @return the day
     */
    public String getDay() {
        return day;
    }

    /**
     * Get the subtitle.
     * @return the subtitle
     */
    public String getSubtitle() {
        return subtitle;
    }

    /**
     * Get the scheduledStart.
     * @return the scheduledStart
     */
    public LocalDateTime getScheduledStart() {
        return scheduledStart;
    }

    /**
     * Get the scheduledEnd.
     * @return the scheduledEnd
     */
    public LocalDateTime getScheduledEnd() {
        return scheduledEnd;
    }

    /**
     * Get the start.
     * @return the start
     */
    public LocalDateTime getStart() {
        return start;
    }

    /**
     * Get the end.
     * @return the end
     */
    public LocalDateTime getEnd() {
        return end;
    }

    /**
     * Get the niceTime.
     * @return the niceTime
     */
    public LocalDateTime getNiceTime() {
        return niceTime;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String toString() {
        final StringBuilder builder = new StringBuilder();
        builder.append("Show [super = ");
        builder.append(super.toString());
        builder.append(" id=");
        builder.append(id);
        builder.append(", href=");
        builder.append(href);
        builder.append(", programTitle=");
        builder.append(programTitle);
        builder.append(", title=");
        builder.append(title);
        builder.append(", day=");
        builder.append(day);
        builder.append(", subtitle=");
        builder.append(subtitle);
        builder.append(", scheduledStart=");
        builder.append(scheduledStart);
        builder.append(", scheduledEnd=");
        builder.append(scheduledEnd);
        builder.append(", start=");
        builder.append(start);
        builder.append(", end=");
        builder.append(end);
        builder.append(", niceTime=");
        builder.append(niceTime);
        builder.append("]");
        return builder.toString();
    }

}
