package at.or.vogt.oe1downloader.download;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * What to record.
 *
 * <p>
 * Immutable: the target file is computed once at construction from the target
 * directory and the file name derived from the scheduled start, index and
 * postfix, so there is no mutable {@code targetFilename} that can be unset
 * (and NPE) later. Use {@link #withTargetDir(Path)} to re-target a record
 * created without a directory.
 * </p>
 */
public class RecordVO {

    /** day. */
    private final String day;
    /** program title. */
    private final String programTitle;
    /** title. */
    private final String title;
    /** sub title. */
    private final String subtitle;
    /** scheduled start. */
    private final LocalDateTime scheduledStart;
    /** download URL. */
    private final String href;
    /** index number of record. */
    private final String index;
    /** mp3 file name postfix. */
    private final String mp3Postfix;
    /** file name. */
    private final String filename;
    /** full target file. */
    private final Path targetFile;

    /**
     * Constructor.
     *
     * @param day            day
     * @param programTitle   program title
     * @param title          title
     * @param subtitle       subtitle
     * @param scheduledStart scheduled start
     * @param index          file index
     * @param mp3postfix     postfix for MP3 file
     * @param href           href URL
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public RecordVO(final String day, final String programTitle, final String title, final String subtitle,
            final LocalDateTime scheduledStart, final String index, final String mp3postfix, final String href) {
        this(day, programTitle, title, subtitle, scheduledStart, index, mp3postfix, href, null);
    }

    /**
     * Constructor with target directory.
     *
     * @param day            day
     * @param programTitle   program title
     * @param title          title
     * @param subtitle       subtitle
     * @param scheduledStart scheduled start
     * @param index          file index
     * @param mp3postfix     postfix for MP3 file
     * @param href           href URL
     * @param targetDir      directory the MP3 is downloaded to, or {@code null}
     *                       for a bare file name
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public RecordVO(final String day, final String programTitle, final String title, final String subtitle,
            final LocalDateTime scheduledStart, final String index, final String mp3postfix, final String href,
            final Path targetDir) {
        Objects.requireNonNull(scheduledStart, "scheduledStart");
        Objects.requireNonNull(index, "index");
        Objects.requireNonNull(mp3postfix, "mp3postfix");
        this.day = day;
        this.programTitle = programTitle;
        this.title = title;
        this.subtitle = subtitle;
        this.scheduledStart = scheduledStart;
        this.href = href;
        this.index = index;
        this.mp3Postfix = mp3postfix;
        filename = this.index + "_" + mp3postfix + "_"
                + scheduledStart.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) + ".mp3";
        targetFile = targetDir == null ? Path.of(filename) : targetDir.resolve(filename);
    }

    /**
     * Returns a copy of this record targeting the given directory.
     * @param targetDir directory the MP3 is downloaded to
     * @return a new record with the same data and a target file in {@code targetDir}
     */
    public RecordVO withTargetDir(final Path targetDir) {
        Objects.requireNonNull(targetDir, "targetDir");
        return new RecordVO(day, programTitle, title, subtitle, scheduledStart, index, mp3Postfix, href, targetDir);
    }

    /**
     * Get the target file.
     *
     * @return the target file, never {@code null}
     */
    public Path getTargetFile() {
        return targetFile;
    }

    /**
     * Get the target file name as a string.
     *
     * @return the target file name
     */
    public String getTargetFilename() {
        return targetFile.toString();
    }

    /**
     * Get the day.
     *
     * @return the day
     */
    public String getDay() {
        return day;
    }

    public String getProgramTitle() {
        return programTitle;
    }

    /**
     * Get the title.
     *
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    /**
     * Get the scheduledStart.
     *
     * @return the scheduledStart
     */
    public LocalDateTime getScheduledStart() {
        return scheduledStart;
    }

    /**
     * Get the href.
     *
     * @return the href
     */
    public String getHref() {
        return href;
    }

    /**
     * Get the index.
     *
     * @return the index
     */
    public String getIndex() {
        return index;
    }

    /**
     * Get the filename.
     *
     * @return the filename
     */
    public String getFilename() {
        return filename;
    }

    @Override
    public String toString() {
        final StringBuilder builder = new StringBuilder();
        builder.append("RecordVO [day=");
        builder.append(day);
        builder.append(", programTitle=");
        builder.append(programTitle);
        builder.append(", title=");
        builder.append(title);
        builder.append(", subtitle=");
        builder.append(subtitle);
        builder.append(", scheduledStart=");
        builder.append(scheduledStart);
        builder.append(", href=");
        builder.append(href);
        builder.append(", index=");
        builder.append(index);
        builder.append(", filename=");
        builder.append(filename);
        builder.append(", targetFile=");
        builder.append(targetFile);
        builder.append("]");
        return builder.toString();
    }

    /**
     * Checks if the target file exists.
     *
     * @return true if it exists otherwise false
     */
    public boolean checkTargetFileExists() {
        return Files.exists(targetFile);
    }

}
