package at.or.vogt.oe1downloader.config;

import java.net.URI;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.Objects;

/**
 * Immutable, typed application configuration.
 *
 * <p>
 * Loaded once at startup by {@link AppConfigLoader} and constructor-injected
 * into the components that need it. All defaults live here (and only here), so
 * call sites never parse strings or fall back to ad-hoc values. The compact
 * constructor validates every value fail-fast: an invalid configuration aborts
 * startup instead of surfacing later as a download failure.
 * </p>
 *
 * @param parallelDownloads number of parallel downloads, at least 1
 * @param maxRetries        number of retries per download, at least 1
 * @param successPercentage download percentage that counts as success, in (0,
 *                          100]
 * @param targetDir         directory MP3s are downloaded to
 * @param jsonUrl           URL of the OE1 broadcasts JSON
 * @param mp3BaseUrl        base URL for MP3 downloads; {@code {0}} is the epoch
 *                          millis and {@code {1}} the loop stream id
 * @param userAgent         user agent string sent with downloads
 * @param dumpJsonDir       directory JSON responses are dumped to, or
 *                          {@code null} when dumping is disabled
 */
public record AppConfig(int parallelDownloads, int maxRetries, double successPercentage, Path targetDir, URI jsonUrl,
        String mp3BaseUrl, String userAgent, Path dumpJsonDir) {

    /** Default number of parallel downloads. */
    public static final int DEFAULT_PARALLEL_DOWNLOADS = 3;
    /** Default number of retries. */
    public static final int DEFAULT_MAX_RETRIES = 3;
    /** Default download percentage that counts as success. */
    public static final double DEFAULT_SUCCESS_PERCENTAGE = 100.0;
    /** Default target directory. */
    public static final Path DEFAULT_TARGET_DIR = Path.of("./mp3s");
    /** Default broadcasts JSON URL. */
    public static final URI DEFAULT_JSON_URL = URI
            .create("https://audioapi.orf.at/oe1/json/4.0/broadcasts?_o=oe1.orf.at");
    /**
     * Default MP3 base URL, with {@code {0}} epoch millis and {@code {1}} loop
     * stream id.
     */
    public static final String DEFAULT_MP3_BASE_URL = "https://loopstream01.apa.at/?channel=oe1&shoutcast=0"
            + "&player=radiothek_v1&referer=oe1.orf.at&_={0}&id={1}";
    /** Default user agent string. */
    public static final String DEFAULT_USER_AGENT = "Mozilla/5.0 (X11; Linux x86_64; rv:40.0) Gecko/20100101"
            + " Firefox/40.0 Iceweasel/40.0";

    /**
     * Validates the configuration.
     * @throws IllegalArgumentException if any value is invalid
     */
    public AppConfig {
        if (parallelDownloads < 1) {
            throw new IllegalArgumentException("parallelDownloads must be at least 1, got " + parallelDownloads);
        }
        if (maxRetries < 1) {
            throw new IllegalArgumentException("maxRetries must be at least 1, got " + maxRetries);
        }
        if (!(successPercentage > 0.0 && successPercentage <= 100.0)) {
            throw new IllegalArgumentException("successPercentage must be in (0, 100], got " + successPercentage);
        }
        Objects.requireNonNull(targetDir, "targetDir");
        Objects.requireNonNull(jsonUrl, "jsonUrl");
        if (!"http".equalsIgnoreCase(jsonUrl.getScheme()) && !"https".equalsIgnoreCase(jsonUrl.getScheme())) {
            throw new IllegalArgumentException("jsonUrl must use http or https, got " + jsonUrl);
        }
        Objects.requireNonNull(mp3BaseUrl, "mp3BaseUrl");
        if (!mp3BaseUrl.contains("{0}") || !mp3BaseUrl.contains("{1}")) {
            throw new IllegalArgumentException(
                    "mp3BaseUrl must contain {0} (epoch millis) and {1} (loop stream id), got " + mp3BaseUrl);
        }
        Objects.requireNonNull(userAgent, "userAgent");
        if (userAgent.isBlank()) {
            throw new IllegalArgumentException("userAgent must not be blank");
        }
    }

    /**
     * Builds the MP3 download URL for a record.
     * @param epochMillis  epoch millis used as the {@code {0}} placeholder
     * @param loopStreamId loop stream id used as the {@code {1}} placeholder
     * @return the formatted download URL
     */
    public String mp3Url(final long epochMillis, final String loopStreamId) {
        return MessageFormat.format(mp3BaseUrl, String.valueOf(epochMillis), loopStreamId);
    }

}
