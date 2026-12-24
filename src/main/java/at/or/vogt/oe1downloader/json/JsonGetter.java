package at.or.vogt.oe1downloader.json;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import at.or.vogt.oe1downloader.EventLogger;
import at.or.vogt.oe1downloader.Oe1Exception;
import at.or.vogt.oe1downloader.config.AppConfig;
import at.or.vogt.oe1downloader.download.DownloadService;
import at.or.vogt.oe1downloader.download.StringDownloadHandler;
import at.or.vogt.oe1downloader.json.bean.BroadcastSummary;
import at.or.vogt.oe1downloader.json.bean.ProgramDay;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Gets the JSONs.
 */
public class JsonGetter {

    /** event logger. */
    private static final Logger EVENTLOGGER = EventLogger.getLogger();

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(JsonGetter.class);

    /** service to download. */
    private final DownloadService downloadService;

    /** application configuration, injected once at construction. */
    private final AppConfig config;

    /**
     * Constructor.
     * @param downloadService service to download JSONs
     * @param config          application configuration
     */
    public JsonGetter(final DownloadService downloadService, final AppConfig config) {
        this.downloadService = Objects.requireNonNull(downloadService, "downloadService");
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Get the {@link ProgramDay} from URL.
     * @param url url to load JSON from
     * @return list of {@link ProgramDay}
     * @throws Oe1Exception if the download fails or the JSON cannot be parsed
     */
    public List<ProgramDay> getProgram(final String url) throws Oe1Exception {

        final StringDownloadHandler handler = new StringDownloadHandler();
        if (!downloadService.download(url, handler)) {
            throw new Oe1Exception("could not download the url " + url);
        }

        final String json = handler.getResult();
        dumpJson(json, "program.json");
        final TypeReference<List<ProgramDay>> trList = new TypeReference<>() {
        };
        return parseJson(json, trList);
    }

    /**
     * Get {@link BroadcastSummary} from URL.
     * @param url url to load JSON from
     * @return {@link BroadcastSummary}
     * @throws Oe1Exception if the download fails or the JSON cannot be parsed
     */
    public BroadcastSummary getBroadcast(final String url) throws Oe1Exception {

        final StringDownloadHandler handler = new StringDownloadHandler();
        if (!downloadService.download(url, handler)) {
            throw new Oe1Exception("could not download the url " + url);
        }

        final String json = handler.getResult();
        dumpJson(json, url);
        final TypeReference<BroadcastSummary> tr = new TypeReference<>() {
        };
        return parseJson(json, tr);
    }

    /**
     * Parses the JSON.
     * @param <T>  type to parse into
     * @param json json to parse
     * @param tr   type reference
     * @return JSON
     * @throws Oe1JsonParseException if parsing fails
     */
    <T> T parseJson(final String json, final TypeReference<T> tr) throws Oe1JsonParseException {

        final ObjectMapper om = new ObjectMapper();
        try {
            return om.readValue(json, tr);
        } catch (final JacksonException e) {
            throw new Oe1JsonParseException("error parsing json", e);
        }

    }

    /**
     * Dump the JSON string to file.
     * @param json     json
     * @param filename name of file to dump to
     */
    void dumpJson(final String json, final String filename) {
        final Path dumpJsonDir = config.dumpJsonDir();
        if (dumpJsonDir == null) {
            return;
        }
        try {
            final ObjectMapper mapper = new ObjectMapper();
            final Object jsonObject = mapper.readValue(json, Object.class);
            final String jsonPretty = new ObjectMapper()
                    .writerWithDefaultPrettyPrinter()
                    .writeValueAsString(jsonObject);
            final Path dumpFile = dumpJsonDir.resolve(escapeFilename(filename));
            Files.createDirectories(dumpJsonDir);
            Files.writeString(dumpFile, jsonPretty);
        } catch (final Throwable e) {
            logger.error("error occurred. filename = " + filename, e);
        }
    }

    /**
     * Escapes the file name, e.g. a URL to only the escaped path.
     * @param filename file name to escape
     * @return escaped file name.
     */
    String escapeFilename(final String filename) {
        String result = filename;
        try {
            final URI uri = URI.create(filename);
            final String path = uri.getPath();
            result = path.replaceAll("\\/", "_");
        } catch (final IllegalArgumentException e) {
            // not a URI: keep the original file name
        }

        return result;

    }

}
