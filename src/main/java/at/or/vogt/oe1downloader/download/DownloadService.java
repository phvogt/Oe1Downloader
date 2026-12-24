package at.or.vogt.oe1downloader.download;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.HttpStatus;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mpatric.mp3agic.InvalidDataException;
import com.mpatric.mp3agic.Mp3File;
import com.mpatric.mp3agic.NotSupportedException;
import com.mpatric.mp3agic.UnsupportedTagException;

import at.or.vogt.oe1downloader.EventLogger;
import at.or.vogt.oe1downloader.Oe1Exception;
import at.or.vogt.oe1downloader.config.AppConfig;
import at.or.vogt.oe1downloader.json.JsonGetter;
import at.or.vogt.oe1downloader.json.bean.BroadcastSummary;
import at.or.vogt.oe1downloader.json.bean.StreamRef;

/**
 * Download service for MP3.
 */
public class DownloadService {

    /** event logger. */
    private static final Logger EVENTLOGGER = EventLogger.getLogger();

    /** Maximum number of attempts per failed (no-progress) attempt. */
    private static final int MAX_ATTEMPTS_PER_RETRY = 10;

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(DownloadService.class);

    /** factory for http clients for downloading. */
    private final HttpClientFactory httpClientFactory;

    /** application configuration, injected once at construction. */
    private final AppConfig config;

    /**
     * Constructor.
     * @param httpClientFactory factory for http clients for downloading
     * @param config            application configuration
     */
    public DownloadService(final HttpClientFactory httpClientFactory, final AppConfig config) {
        this.httpClientFactory = Objects.requireNonNull(httpClientFactory, "httpClientFactory");
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Downloads the records.
     * @param targetDirectory target directory
     * @param records         records to download
     * @throws IOException if an error occcurs
     */
    public void downloadRecords(final Path targetDirectory, final List<RecordVO> records) throws IOException {

        final String methodname = "downloadRecords(): ";

        Objects.requireNonNull(targetDirectory, "targetDirectory");
        Objects.requireNonNull(records, "records");

        FileUtils.forceMkdir(targetDirectory.toFile());

        final ExecutorService executors = Executors.newFixedThreadPool(config.parallelDownloads());
        try {
            final List<Future<?>> futures = new ArrayList<>();

            for (final RecordVO record : records) {
                if (record == null) {
                    EVENTLOGGER.warn("skipping null record");
                    continue;
                }
                logger.info("{}recordVO = {}", methodname, record);

                // Re-target the immutable record at the download directory.
                final RecordVO targeted = record.withTargetDir(targetDirectory);

                // check if the file already exists
                if (targeted.checkTargetFileExists()) {
                    EVENTLOGGER
                            .warn("{}will not download {}, because file already exists.", methodname,
                                    targeted.getTargetFile());

                    logger.info("{} not downlading, record already exists. record = {}", methodname, targeted);
                    continue;
                }

                futures.add(executors.submit(() -> {
                    try {
                        if (download(targeted)) {
                            setMp3Tag(targeted);
                        }
                    } catch (final Oe1Exception e) {
                        EVENTLOGGER.error("error downloading record {}", targeted, e);
                    }
                }));
            }

            for (final Future<?> future : futures) {
                try {
                    final Object result = future.get();
                    logger.info("{}result = {}", methodname, result);
                } catch (final InterruptedException | ExecutionException e) {
                    if (e instanceof InterruptedException) {
                        Thread.currentThread().interrupt();
                    }
                    EVENTLOGGER.error("error downloading", e);
                }
            }
        } finally {
            logger.info("{}stopping executors", methodname);
            executors.shutdown();
            try {
                logger.info("{}waiting 60s", methodname);
                if (!executors.awaitTermination(60, TimeUnit.SECONDS)) {
                    EVENTLOGGER.warn("{}executor did not terminate within 60s, interrupting", methodname);
                    executors.shutdownNow();
                }
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
                executors.shutdownNow();
                EVENTLOGGER.error("error waiting for termination", e);
            }
        }

    }

    /**
     * Downloads the MP3 from the URL.
     * @param record record to download
     * @return true if download was successful otherwise false
     * @throws Oe1Exception if the broadcast cannot be fetched or has no usable stream
     */
    boolean download(final RecordVO record) throws Oe1Exception {

        final String methodname = "download(): ";

        logger.info("{}record = {}", methodname, record);
        Objects.requireNonNull(record, "record");

        // get Broadcast that contains the id of the stream
        final String href = record.getHref();
        final JsonGetter jsg = new JsonGetter(this, config);
        final BroadcastSummary broadcast = jsg.getBroadcast(href);

        // extract the first usable stream: a null entry or a blank
        // loopStreamId must not fail the record if a later stream is usable
        final Optional<String> loopStreamId = firstUsableLoopStreamId(broadcast.streams());
        if (loopStreamId.isEmpty()) {
            EVENTLOGGER.error("no usable stream for record {}", record);
            return false;
        }

        // create the download URL
        final String url = config.mp3Url(ZonedDateTime.now().toEpochSecond() * 1000, loopStreamId.get());

        final Path targetFile = record.getTargetFile();
        final Path tempFile = targetFile.resolveSibling(targetFile.getFileName() + ".tmp");
        final String tempFilename = tempFile.toString();
        final long start = System.currentTimeMillis();
        EVENTLOGGER
                .info("start downloading on {} the broadcast \"{} - {}\" to file {}", record.getScheduledStart(),
                        record.getProgramTitle(), record.getTitle(), targetFile);

        // download to file
        final DownloadHandler handler = new DownloadHandler() {

            private boolean successful = false;
            private long contentLength = -1;
            private long bytesDownloaded = 0;

            @Override
            public void handleDownload(final InputStream input) {

                try (FileOutputStream fos = new FileOutputStream(tempFile.toFile(), true)) {
                    bytesDownloaded = IOUtils.copyLarge(input, fos);
                    // Only a complete copy counts as success: a truncated
                    // body must be resumed, not promoted to the target file.
                    // Compare against the file length, not this attempt's
                    // chunk: on a 206 contentLength is the total size.
                    successful = contentLength < 0 || getBytesDownloaded() >= contentLength;
                } catch (final IOException e) {
                    EVENTLOGGER.error("error downloading url {}", url, e);
                }

            }

            @Override
            public void reset() {
                successful = false;
                bytesDownloaded = 0;
                if (Files.exists(tempFile) && !tempFile.toFile().delete()) {
                    EVENTLOGGER.warn("could not delete partial file {}", tempFilename);
                }
            }

            @Override
            public boolean successful() {
                return successful;
            }

            @Override
            public long getBytesDownloaded() {
                if (Files.exists(tempFile)) {
                    return tempFile.toFile().length();
                }
                return bytesDownloaded;
            }

            @Override
            public long getContentLength() {
                return contentLength;
            }

            @Override
            public void setContentLength(final long contentLength) {
                this.contentLength = contentLength;
            }

        };

        final boolean successful = download(url, handler);
        if (!successful) {
            EVENTLOGGER.error("download failed for record {}, keeping partial file {}", record, tempFilename);
            return false;
        }

        try {
            Files.move(tempFile, targetFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (final IOException e) {
            EVENTLOGGER.error("error moving downloaded file {} to {}", tempFilename, targetFile, e);
            return false;
        }
        EVENTLOGGER
                .info("done downloading on {} the broadcast \"{} - {}\" to file {} and it took {} ms",
                        record.getScheduledStart(), record.getProgramTitle(), record.getTitle(),
                        targetFile, (System.currentTimeMillis() - start));
        return true;

    }

    /**
     * Returns the {@code loopStreamId} of the first stream that has one.
     * @param streams streams from the broadcast, may be {@code null}
     * @return first non-blank loopStreamId, or {@link Optional#empty()}
     */
    static Optional<String> firstUsableLoopStreamId(final List<StreamRef> streams) {
        if (streams == null) {
            return Optional.empty();
        }
        for (final StreamRef stream : streams) {
            if (stream != null && StringUtils.isNotBlank(stream.loopStreamId())) {
                return Optional.of(stream.loopStreamId());
            }
        }
        return Optional.empty();
    }

    /**
     * Handle the download.
     * @param url     URL
     * @param handler handler to process content
     * @return true if download was successful otherwise false
     */
    public boolean download(final String url, final DownloadHandler handler) {

        final String methodname = "downloadFromUrl(): ";

        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(handler, "handler");

        final int maxRetries = config.maxRetries();
        final String userAgent = config.userAgent();

        boolean result = false;
        int retries = 1;
        int attempts = 0;
        long bytesDownloaded = 0;

        // Progress-making attempts do not consume the retry budget, but the
        // loop must still terminate: cap the total number of attempts.
        while (!result && (retries <= maxRetries) && (attempts < maxRetries * MAX_ATTEMPTS_PER_RETRY)) {
            final long startPosition = handler.getBytesDownloaded();

            EVENTLOGGER.info("try {}: downloading from URL {} on position {}", retries, url, startPosition);
            try (CloseableHttpClient httpclient = httpClientFactory.getHttpClient()) {
                final HttpGet httpGet = new HttpGet(withOffset(url, startPosition));

                httpGet.addHeader("User-Agent", userAgent);
                if (startPosition > 0) {
                    httpGet.addHeader("Range", "bytes=" + startPosition + "-");
                    EVENTLOGGER.info("try {}: Continuing {} on position {}", retries, url, startPosition);
                }

                // The handler-based execute consumes the entity and closes the
                // response automatically, so no manual resource handling is needed.
                final int attempt = retries;
                final HttpClientResponseHandler<Boolean> responseHandler = response -> {
                    logger.info(methodname + "try {}: url = {} statuscode = {}", attempt, url, response.getCode());
                    final HttpEntity entity = response.getEntity();
                    if (entity == null) {
                        EVENTLOGGER.error("try {}: no entity in response from url = {}", attempt, url);
                        return false;
                    }
                    if (logger.isDebugEnabled()) {
                        debugHeaders(response, entity);
                    }

                    if (response.getCode() == HttpStatus.SC_PARTIAL_CONTENT) {
                        // Content-Length of a 206 response is only the remaining
                        // bytes, not the total file size.
                        final long remaining = entity.getContentLength();
                        handler.setContentLength(remaining >= 0 ? startPosition + remaining : -1);
                    } else if (response.getCode() == HttpStatus.SC_OK) {
                        if (startPosition > 0) {
                            // Server ignored the Range request and is sending
                            // the whole file again: discard the partial
                            // content instead of appending to it.
                            EVENTLOGGER
                                    .warn("try {}: server ignored Range request for url = {}, restarting from scratch",
                                            attempt, url);
                            handler.reset();
                        }
                        handler.setContentLength(entity.getContentLength());
                    } else {
                        EVENTLOGGER
                                .error("try {}: unexpected status {} from url = {}", attempt, response.getCode(), url);
                        return false;
                    }

                    try (InputStream in = entity.getContent()) {
                        handler.handleDownload(in);
                    } catch (final IOException e) {
                        EVENTLOGGER.error("try {}: error reading response from url = {}", attempt, url, e);
                        return false;
                    }
                    return handler.successful();
                };
                result = httpclient.execute(httpGet, responseHandler);
            } catch (final IOException e) {
                final String message = "try " + retries + ": error downloading from url = " + url
                        + " bytes downloaded = " + handler.getBytesDownloaded();
                logger.error(message, e);
                EVENTLOGGER.error(message);
            } catch (final RuntimeException e) {
                // A handler throwing (e.g. StringDownloadHandler wraps
                // IOException in RuntimeException) must not abort the
                // retry loop.
                final String message = "try " + retries + ": handler failed for url = " + url;
                logger.error(message, e);
                EVENTLOGGER.error(message);
            }
            ++attempts;

            bytesDownloaded = handler.getBytesDownloaded();

            if (!result && (handler.getContentLength() > 0)) {
                result = percentageForSuccessReached(handler);
            }

            // Only count an attempt as a retry when it made no progress.
            // A partial download that resumes and downloads another part is
            // expected behaviour and must not consume the retry budget.
            if (!result && (bytesDownloaded <= startPosition)) {
                EVENTLOGGER
                        .warn("try {}: no progress ({} bytes), counting as failed attempt", retries, bytesDownloaded);
                ++retries;
            }
        }

        return result;
    }

    /**
     * Sets the mp3 tag in the file.
     * @param record record to set the id3 tag for
     */
    void setMp3Tag(final RecordVO record) {

        Objects.requireNonNull(record, "record");
        final Path targetFile = record.getTargetFile();
        if (!Files.isRegularFile(targetFile)) {
            EVENTLOGGER.error("cannot set mp3 tag, file does not exist: {}", targetFile);
            return;
        }
        try {
            final Mp3File mp3file = new Mp3File(targetFile.toFile());
            mp3file.removeId3v1Tag();
            mp3file.removeId3v2Tag();
            final MP3FileUtil fileUtil = new MP3FileUtil();
            fileUtil.setId3v1Tag(mp3file, record);
            fileUtil.setId3v2Tag(mp3file, record);

            final Path tempFile = targetFile.resolveSibling(targetFile.getFileName() + ".tmp");
            mp3file.save(tempFile.toString());
            // Replace atomically instead of delete-then-move, so a failure
            // cannot leave the target file missing.
            Files.move(tempFile, targetFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (UnsupportedTagException | InvalidDataException | IOException | NotSupportedException e) {
            EVENTLOGGER.error("error setting mp3 tag for {}", targetFile, e);
        }
    }

    /**
     * Debug the headers.
     * @param response response
     * @param entity   entity
     */
    void debugHeaders(final ClassicHttpResponse response, final HttpEntity entity) {
        final String methodname = "debugHeaders(): ";
        logger.info("{}start", methodname);

        final Header[] headers = response.getHeaders();
        for (final Header header : headers) {
            logger.debug("{}  header = {}: {}", methodname, header.getName(), header.getValue());
        }
        logger.debug("{}  Content-Type = {}", methodname, entity.getContentType());
        logger.debug("{}  Content-Length = {}", methodname, entity.getContentLength());
    }

    /**
     * Checks if the percentage for success is reached.
     * @param handler {@link DownloadHandler}
     * @return true if reached
     */
    boolean percentageForSuccessReached(final DownloadHandler handler) {
        final String methodname = "percentageForSuccessReached(): ";

        final long contentLength = handler.getContentLength();
        if (contentLength <= 0) {
            return false;
        }
        final double percentage = config.successPercentage();
        final double downloadPercentage = (double) handler.getBytesDownloaded() / (double) contentLength * 100;
        if (logger.isDebugEnabled()) {
            logger.debug("{}downloadPercentage = {}", methodname, downloadPercentage);
        }
        if (downloadPercentage >= percentage) {
            EVENTLOGGER
                    .error("although only {} of {} bytes = {} % were downloaded, it is more than configured percentage {}",
                            handler.getBytesDownloaded(), contentLength, downloadPercentage, percentage);
            return true;
        }
        return false;

    }

    /**
     * Appends the {@code offset} query parameter to the URL, using {@code ?} when
     * the URL has no query string yet and {@code &} otherwise.
     * @param url    base URL
     * @param offset byte offset to resume from
     * @return URL with the offset parameter
     */
    private String withOffset(final String url, final long offset) {
        try {
            final URI uri = new URI(url);
            final String query = uri.getRawQuery();
            final String newQuery = appendOffset(query, offset);
            return new URI(uri.getScheme(), uri.getAuthority(), uri.getPath(), newQuery, uri.getFragment())
                    .toASCIIString();
        } catch (final URISyntaxException e) {
            EVENTLOGGER.error("invalid download url {}, falling back to string concatenation", url, e);
            final int queryStart = url.indexOf('?');
            final String base = queryStart < 0 ? url : url.substring(0, queryStart);
            final String query = queryStart < 0 ? null : url.substring(queryStart + 1);
            return base + "?" + appendOffset(query, offset);
        }
    }

    /**
     * Appends {@code offset} to a raw query string, replacing an existing
     * {@code offset} parameter instead of duplicating it.
     * @param query  raw query string, may be {@code null} or empty
     * @param offset byte offset to resume from
     * @return query string with the offset parameter
     */
    private static String appendOffset(final String query, final long offset) {
        if (query == null || query.isEmpty()) {
            return "offset=" + offset;
        }
        final StringBuilder result = new StringBuilder();
        for (final String parameter : query.split("&")) {
            if (!parameter.startsWith("offset=")) {
                if (!result.isEmpty()) {
                    result.append('&');
                }
                result.append(parameter);
            }
        }
        if (!result.isEmpty()) {
            result.append('&');
        }
        result.append("offset=").append(offset);
        return result.toString();
    }
}
