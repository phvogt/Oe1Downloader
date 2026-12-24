package at.or.vogt.oe1downloader.download;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.HttpStatus;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mpatric.mp3agic.Mp3File;

import at.or.vogt.oe1downloader.Oe1Exception;
import at.or.vogt.oe1downloader.config.TestConfig;
import at.or.vogt.oe1downloader.json.DateParser;
import at.or.vogt.oe1downloader.json.Oe1JsonParseException;
import at.or.vogt.oe1downloader.json.bean.StreamRef;
import tools.jackson.databind.ObjectMapper;

/**
 * Test for downloading MP3.
 */
class DownloadServiceTest {

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(DownloadServiceTest.class);

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}.
     */
    @Test
    void testDownloadWithHandler() throws Exception {

        final String methodname = "testDownloadWithHandler(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200106.json"), TestConfig.testConfig());
        final StringDownloadHandler handler = new StringDownloadHandler();

        final boolean result = dut.download("src/test/resources/broadcast/broadcast_20200106.json", handler);

        Assertions.assertTrue(result);
        Assertions.assertNotNull(handler.getResult());
        logger.info("{}result = {}", methodname, handler.getResult());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}.
     */
    @Test
    void testDownloadWithHandlerConnectionReset() throws Exception {

        final String methodname = "testDownloadWithHandlerConnectionReset(): ";
        logger.info("{}start", methodname);

        final StringDownloadHandler handler = new StringDownloadHandler();
        final DownloadService dut = new DownloadService(
                new FileHttpClientFactoryConnectionReset("src/test/resources/broadcast/broadcast_20200106.json"), TestConfig.testConfig());

        final boolean result = dut.download("src/test/resources/broadcast/broadcast_20200106.json", handler);

        Assertions.assertFalse(result);
        Assertions.assertEquals("", handler.getResult());
        logger.info("{}result = {}", methodname, handler.getResult());
    }

    /**
     * Test of {@link DownloadService#download(RecordVO)}.
     *
     * @throws Exception if an error occurs
     */
    @Test
    void testDownloadWithRecord() throws Exception {

        final String methodname = "testDownloadWithRecord(): ";

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200106.json"), TestConfig.testConfig());
        final LocalDateTime scheduledStartLdt = DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow();
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy. \"An die Künstler, Dichter und Musiker. Damit wir uns nicht vor dem Firmament zu schämen haben, müssen wir uns endlich aufmachen und mithelfen, dass eine gerechte Ordnung in Staat und Gesellschaft eingesetzt werde.\" <br/>(Ludwig Meidner, 1919).</p>",
                scheduledStartLdt, "60", "mp3postfix", "src/test/resources/broadcast/broadcast_20200106.json");
        final Path targetDir = Files.createTempDirectory("oe1downloader-test");
        final RecordVO targeted = recordVO.withTargetDir(targetDir);
        final Path targetFile = targeted.getTargetFile();
        logger.info("{}targetFile = {}", methodname, targetFile);

        dut.download(targeted);

        Assertions.assertTrue(Files.exists(targetFile));
        FileUtils.deleteDirectory(targetDir.toFile());

    }

    /**
     * Test of {@link DownloadService#downloadRecords(String, java.util.List)}.
     *
     * @throws Exception if an error occurs
     */
    @Test
    void testDownloadRecords() throws Exception {

        final String methodname = "testDownloadRecords(): ";

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200106.json"), TestConfig.testConfig());
        final LocalDateTime scheduledStartLdt = DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow();
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy. \"An die Künstler, Dichter und Musiker. Damit wir uns nicht vor dem Firmament zu schämen haben, müssen wir uns endlich aufmachen und mithelfen, dass eine gerechte Ordnung in Staat und Gesellschaft eingesetzt werde.\" <br/>(Ludwig Meidner, 1919).</p>",
                scheduledStartLdt, "60", "mp3postfix", "src/test/resources/broadcast/broadcast_20200106.json");
        final Path targetDir = Files.createTempDirectory("oe1downloader-test");
        final Path targetFile = targetDir.resolve(recordVO.getFilename());
        logger.info("{}targetFile = {}", methodname, targetFile);

        dut.downloadRecords(targetDir, Arrays.asList(recordVO));

        Assertions.assertTrue(Files.exists(targetFile));
        FileUtils.deleteDirectory(targetDir.toFile());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}.
     *
     * @throws Exception if an error occurs
     */
    @Test
    @Disabled
    void testDownloadJson() throws Exception {

        final String methodname = "testDownloadJson(): ";

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());
        final StringDownloadHandler handler = new StringDownloadHandler();

        final boolean result = dut.download("https://audioapi.orf.at/oe1/json/4.0/broadcasts?_o=oe1.orf.at", handler);

        Assertions.assertTrue(result);
        Assertions.assertNotNull(handler.getResult());
        final ObjectMapper mapper = new ObjectMapper();
        final Object json = mapper.readValue(handler.getResult(), Object.class);
        final String jsonPretty = new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(json);
        logger.info("{}result = {}", methodname, jsonPretty);
        IOUtils.write(jsonPretty, new FileOutputStream(new File("program.json")), StandardCharsets.UTF_8);
    }

    @Test
    void testSetMp3Tag() throws Exception {
        final String methodname = "testSetMp3Tag(): ";
        logger.info(methodname);

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());
        final RecordVO record = new RecordVO("20170429", "Pasticcio but now it is very long and with $#%",
                "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy. \"An die Künstler, Dichter und Musiker. Damit wir uns nicht vor dem Firmament zu schämen haben, müssen wir uns endlich aufmachen und mithelfen, dass eine gerechte Ordnung in Staat und Gesellschaft eingesetzt werde.\" <br/>(Ludwig Meidner, 1919).</p>",
                DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow(), "41", "matrix", "http://oe1.orf.at/pasticcio");

        final Path targetDir = Files.createTempDirectory("oe1downloader-test");
        final RecordVO targeted = record.withTargetDir(targetDir);
        final Path tmpPath = targeted.getTargetFile();
        final File tmpMp3File = tmpPath.toFile();
        FileUtils.deleteQuietly(tmpMp3File);
        FileUtils.copyFile(new File("src/test/resources/test.mp3"), tmpMp3File);

        dut.setMp3Tag(targeted);

        Assertions.assertTrue(tmpMp3File.exists());
        Assertions.assertFalse(Files.exists(tmpPath.resolveSibling(tmpPath.getFileName() + ".tmp")));
        final Mp3File mp3file = new Mp3File(tmpPath.toFile());
        Assertions.assertNotNull(mp3file.getId3v1Tag());
        Assertions.assertEquals("OE1", mp3file.getId3v1Tag().getArtist());
        // ID3v1 titles are limited to 30 characters.
        Assertions.assertEquals("2017-04-29 Pasticcio but now i", mp3file.getId3v1Tag().getTitle());
        Assertions.assertEquals("2017-04-29", mp3file.getId3v1Tag().getAlbum());
        Assertions.assertEquals("41", mp3file.getId3v1Tag().getTrack());
        Assertions.assertNotNull(mp3file.getId3v2Tag());
        Assertions.assertEquals("OE1", mp3file.getId3v2Tag().getArtist());
        Assertions
                .assertEquals(
                        "2017-04-29 Pasticcio but now it is very long and with $#% Mit den Händen kann ich es auch",
                        mp3file.getId3v2Tag().getTitle());
        Assertions.assertEquals("2017-04-29", mp3file.getId3v2Tag().getAlbum());
        Assertions.assertEquals("41", mp3file.getId3v2Tag().getTrack());
        FileUtils.deleteDirectory(targetDir.toFile());

    }

    @Test
    void testDownloadRecordVONoStreams() throws Oe1Exception {
        final String methodname = "testDownloadRecordVONoStreams(): ";
        logger.info(methodname);

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200107_no_streams.json"), TestConfig.testConfig());
        final LocalDateTime scheduledStartLdt = DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow();
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy. \"An die Künstler, Dichter und Musiker. Damit wir uns nicht vor dem Firmament zu schämen haben, müssen wir uns endlich aufmachen und mithelfen, dass eine gerechte Ordnung in Staat und Gesellschaft eingesetzt werde.\" <br/>(Ludwig Meidner, 1919).</p>",
                scheduledStartLdt, "60", "mp3postfix",
                "src/test/resources/broadcast/broadcast_20200107_no_streams.json");

        final boolean result = dut.download(recordVO);

        Assertions.assertFalse(result);

    }

    @Test
    void testDownloadRecordVONoBroadcast() throws Oe1Exception {
        final String methodname = "testDownloadRecordVONoBroadcast(): ";
        logger.info(methodname);

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200107_no_broadcast.json"), TestConfig.testConfig());
        final LocalDateTime scheduledStartLdt = DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow();
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy. \"An die Künstler, Dichter und Musiker. Damit wir uns nicht vor dem Firmament zu schämen haben, müssen wir uns endlich aufmachen und mithelfen, dass eine gerechte Ordnung in Staat und Gesellschaft eingesetzt werde.\" <br/>(Ludwig Meidner, 1919).</p>",
                scheduledStartLdt, "60", "mp3postfix",
                "src/test/resources/broadcast/broadcast_20200107_no_broadcast.json");

        // The fixture is empty, so the broadcast JSON cannot be parsed:
        // download(RecordVO) must propagate the typed failure instead of
        // returning false.
        Assertions.assertThrows(Oe1JsonParseException.class, () -> dut.download(recordVO));

    }

    @Test
    void testPercentageForSuccessReached() throws Exception {
        final String methodname = "testPercentageForSuccessReached(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());

        final boolean result = dut.percentageForSuccessReached(new DownloadHandler() {

            @Override
            public boolean successful() {
                return false;
            }

            @Override
            public void setContentLength(final long length) {
            }

            @Override
            public void handleDownload(final InputStream input) {
            }

            @Override
            public long getContentLength() {
                return 5000;
            }

            @Override
            public long getBytesDownloaded() {
                return 4990;
            }
        });
        logger.info("{}dut = {}", methodname, dut);
        Assertions.assertTrue(result);
    }

    @Test
    void testDebugHeaders() throws Exception {
        final String methodname = "testDebugHeaders(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());
        final ClassicHttpResponse response = Mockito.mock(ClassicHttpResponse.class);
        final HttpEntity entity = Mockito.mock(HttpEntity.class);

        final Header[] headers = new Header[1];
        headers[0] = Mockito.mock(Header.class);
        Mockito.when(response.getHeaders()).thenReturn(headers);

        dut.debugHeaders(response, entity);

    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: a partial
     * download that resumes with a 206 response must not consume the retry budget
     * and must report the total (not remaining) content length.
     */
    @Test
    void testDownloadWithHandlerResumePartialContent() throws Exception {

        final String methodname = "testDownloadWithHandlerResumePartialContent(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_OK, "hello ", 11);
        factory.addResponse(HttpStatus.SC_PARTIAL_CONTENT, "world", 5);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final PartialDownloadHandler handler = new PartialDownloadHandler(11);

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertTrue(result);
        Assertions.assertEquals("hello world", handler.getResult());
        Assertions.assertEquals(11, handler.getContentLength());
        Assertions.assertEquals(2, factory.getRequests().size());
        Assertions
                .assertEquals("http://example.test/download?offset=0",
                        factory.getRequests().get(0).getUri().toASCIIString());
        Assertions
                .assertEquals("http://example.test/download?offset=6",
                        factory.getRequests().get(1).getUri().toASCIIString());
        Assertions.assertEquals("bytes=6-", factory.getRequests().get(1).getFirstHeader("Range").getValue());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: attempts
     * that make progress must not count against {@code number_of_retries} (3 in the
     * test config), so more than 3 partial attempts can still complete a download.
     */
    @Test
    void testDownloadWithHandlerProgressDoesNotConsumeRetries() throws Exception {

        final String methodname = "testDownloadWithHandlerProgressDoesNotConsumeRetries(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_OK, "a", 5);
        // Content-Length of a 206 response is the remaining total, not the chunk size.
        factory.addResponse(HttpStatus.SC_PARTIAL_CONTENT, "b", 4);
        factory.addResponse(HttpStatus.SC_PARTIAL_CONTENT, "c", 3);
        factory.addResponse(HttpStatus.SC_PARTIAL_CONTENT, "d", 2);
        factory.addResponse(HttpStatus.SC_PARTIAL_CONTENT, "e", 1);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final PartialDownloadHandler handler = new PartialDownloadHandler(5);

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertTrue(result);
        Assertions.assertEquals("abcde", handler.getResult());
        Assertions.assertEquals(5, factory.getRequests().size());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: attempts
     * that make no progress must consume the retry budget and terminate.
     */
    @Test
    void testDownloadWithHandlerNoProgressStopsAfterMaxRetries() throws Exception {

        final String methodname = "testDownloadWithHandlerNoProgressStopsAfterMaxRetries(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_OK, "", 10);
        factory.addResponse(HttpStatus.SC_OK, "", 10);
        factory.addResponse(HttpStatus.SC_OK, "", 10);
        factory.addResponse(HttpStatus.SC_OK, "", 10);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final PartialDownloadHandler handler = new PartialDownloadHandler(10);

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertFalse(result);
        Assertions.assertEquals(3, factory.getRequests().size());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: a non-2xx
     * status must not be handed to the handler and must count as a failed attempt.
     */
    @Test
    void testDownloadWithHandlerUnexpectedStatus() throws Exception {

        final String methodname = "testDownloadWithHandlerUnexpectedStatus(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_NOT_FOUND, "not found", 9);
        factory.addResponse(HttpStatus.SC_NOT_FOUND, "not found", 9);
        factory.addResponse(HttpStatus.SC_NOT_FOUND, "not found", 9);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final StringDownloadHandler handler = new StringDownloadHandler();

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertFalse(result);
        Assertions.assertEquals("", handler.getResult());
        Assertions.assertEquals(3, factory.getRequests().size());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: a response
     * without an entity must not throw and must count as a failed attempt.
     */
    @Test
    void testDownloadWithHandlerNullEntity() throws Exception {

        final String methodname = "testDownloadWithHandlerNullEntity(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addNullEntityResponse(HttpStatus.SC_OK);
        factory.addNullEntityResponse(HttpStatus.SC_OK);
        factory.addNullEntityResponse(HttpStatus.SC_OK);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final StringDownloadHandler handler = new StringDownloadHandler();

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertFalse(result);
        Assertions.assertEquals(3, factory.getRequests().size());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: a 206
     * response with unknown content length must not corrupt the total length.
     */
    @Test
    void testDownloadWithHandlerPartialContentUnknownLength() throws Exception {

        final String methodname = "testDownloadWithHandlerPartialContentUnknownLength(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_OK, "hello ", 11);
        factory.addResponse(HttpStatus.SC_PARTIAL_CONTENT, "world", -1);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final PartialDownloadHandler handler = new PartialDownloadHandler(11);

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertTrue(result);
        Assertions.assertEquals("hello world", handler.getResult());
        Assertions.assertEquals(-1, handler.getContentLength());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: an
     * {@link IOException} from {@code execute} must count as a failed attempt and
     * be retried up to {@code number_of_retries} (3 in the test config).
     */
    @Test
    void testDownloadWithHandlerExceptionStopsAfterMaxRetries() throws Exception {

        final String methodname = "testDownloadWithHandlerExceptionStopsAfterMaxRetries(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addException();
        factory.addException();
        factory.addException();
        factory.addException();
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final StringDownloadHandler handler = new StringDownloadHandler();

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertFalse(result);
        Assertions.assertEquals("", handler.getResult());
        Assertions.assertEquals(3, factory.getRequests().size());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: an
     * {@link IOException} on the first attempt must not abort the download when a
     * later attempt succeeds.
     */
    @Test
    void testDownloadWithHandlerExceptionThenSuccess() throws Exception {

        final String methodname = "testDownloadWithHandlerExceptionThenSuccess(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addException();
        factory.addResponse(HttpStatus.SC_OK, "hello", 5);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final StringDownloadHandler handler = new StringDownloadHandler();

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertTrue(result);
        Assertions.assertEquals("hello", handler.getResult());
        Assertions.assertEquals(2, factory.getRequests().size());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: the
     * {@code offset} parameter must be appended with {@code &} when the URL already
     * has a query string, and the configured User-Agent must be sent.
     */
    @Test
    void testDownloadWithHandlerAppendsOffsetToExistingQuery() throws Exception {

        final String methodname = "testDownloadWithHandlerAppendsOffsetToExistingQuery(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_OK, "hello ", 11);
        factory.addResponse(HttpStatus.SC_PARTIAL_CONTENT, "world", 5);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final PartialDownloadHandler handler = new PartialDownloadHandler(11);

        final boolean result = dut.download("http://example.test/download?channel=oe1&id=42", handler);

        Assertions.assertTrue(result);
        Assertions.assertEquals("hello world", handler.getResult());
        Assertions.assertEquals(2, factory.getRequests().size());
        Assertions
                .assertEquals("http://example.test/download?channel=oe1&id=42&offset=0",
                        factory.getRequests().get(0).getUri().toASCIIString());
        Assertions
                .assertEquals("http://example.test/download?channel=oe1&id=42&offset=6",
                        factory.getRequests().get(1).getUri().toASCIIString());
        Assertions
                .assertEquals("Mozilla/5.0 (X11; Linux x86_64; rv:40.0) Gecko/20100101 Firefox/40.0 Iceweasel/40.0",
                        factory.getRequests().get(0).getFirstHeader("User-Agent").getValue());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: the
     * {@code offset} parameter must be inserted before the fragment, not after it.
     * {@link HttpGet} drops the fragment from the request URI, so only the query
     * part is observable here; the fragment-preserving behaviour of
     * {@code withOffset} itself is covered by
     * {@link #testWithOffsetFallsBackToConcatenation()}.
     */
    @Test
    void testDownloadWithHandlerOffsetBeforeFragment() throws Exception {

        final String methodname = "testDownloadWithHandlerOffsetBeforeFragment(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_OK, "hello", 5);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final StringDownloadHandler handler = new StringDownloadHandler();

        final boolean result = dut.download("http://example.test/download#section", handler);

        Assertions.assertTrue(result);
        Assertions
                .assertEquals("http://example.test/download?offset=0",
                        factory.getRequests().get(0).getUri().toASCIIString());
        Assertions.assertNull(factory.getRequests().get(0).getFirstHeader("Range"));
    }

    /**
     * Test of the private {@code withOffset} helper: a URL that cannot be parsed as
     * a URI must fall back to string concatenation instead of failing the download.
     * {@link HttpGet} rejects the same URLs, so the fallback cannot be exercised
     * through {@code download} and is tested directly via reflection.
     */
    @Test
    void testWithOffsetFallsBackToConcatenation() throws Exception {

        final String methodname = "testWithOffsetFallsBackToConcatenation(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());

        Assertions
                .assertEquals("http://example.test/do wnload?offset=0",
                        invokeWithOffset(dut, "http://example.test/do wnload", 0));
        Assertions
                .assertEquals("http://example.test/do wnload?x=1&offset=42",
                        invokeWithOffset(dut, "http://example.test/do wnload?x=1", 42));
        // URI-based path: the offset goes before the fragment.
        Assertions
                .assertEquals("http://example.test/download?offset=0#section",
                        invokeWithOffset(dut, "http://example.test/download#section", 0));
    }

    /**
     * Invokes the private {@code withOffset} helper of {@link DownloadService}.
     * @param dut    service instance
     * @param url    base URL
     * @param offset byte offset to resume from
     * @return URL with the offset parameter
     * @throws Exception if reflection fails
     */
    private static String invokeWithOffset(final DownloadService dut, final String url, final long offset)
            throws Exception {
        final Method method = DownloadService.class.getDeclaredMethod("withOffset", String.class, long.class);
        method.setAccessible(true);
        return (String) method.invoke(dut, url, offset);
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: a handler
     * that never reports success but reaches the configured percentage (85.0 in the
     * test config) must be treated as successful.
     */
    @Test
    void testDownloadWithHandlerPercentageFallback() throws Exception {

        final String methodname = "testDownloadWithHandlerPercentageFallback(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_OK, "hello world", 11);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final DownloadHandler handler = new DownloadHandler() {

            private long contentLength = -1;

            @Override
            public void handleDownload(final InputStream input) {
                // deliberately never marks the download as successful
            }

            @Override
            public boolean successful() {
                return false;
            }

            @Override
            public long getBytesDownloaded() {
                return 10;
            }

            @Override
            public long getContentLength() {
                return contentLength;
            }

            @Override
            public void setContentLength(final long length) {
                contentLength = length;
            }
        };

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertTrue(result);
        Assertions.assertEquals(1, factory.getRequests().size());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: a 206
     * response without a preceding {@code Range} request must still report the
     * total content length.
     */
    @Test
    void testDownloadWithHandlerPartialContentWithoutRange() throws Exception {

        final String methodname = "testDownloadWithHandlerPartialContentWithoutRange(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_PARTIAL_CONTENT, "hello", 5);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final StringDownloadHandler handler = new StringDownloadHandler();

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertTrue(result);
        Assertions.assertEquals("hello", handler.getResult());
        Assertions.assertEquals(5, handler.getContentLength());
        Assertions.assertNull(factory.getRequests().get(0).getFirstHeader("Range"));
    }

    /**
     * Test of {@link DownloadService#percentageForSuccessReached(DownloadHandler)}:
     * exactly the configured percentage (85.0 in the test config) counts as
     * success.
     */
    @Test
    void testPercentageForSuccessReachedAtThreshold() throws Exception {
        final String methodname = "testPercentageForSuccessReachedAtThreshold(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());

        final boolean result = dut.percentageForSuccessReached(percentageHandler(850, 1000));

        Assertions.assertTrue(result);
    }

    /**
     * Test of {@link DownloadService#percentageForSuccessReached(DownloadHandler)}:
     * below the configured percentage (85.0 in the test config) is not a success.
     */
    @Test
    void testPercentageForSuccessReachedBelowThreshold() throws Exception {
        final String methodname = "testPercentageForSuccessReachedBelowThreshold(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());

        final boolean result = dut.percentageForSuccessReached(percentageHandler(849, 1000));

        Assertions.assertFalse(result);
    }

    /**
     * Test of {@link DownloadService#percentageForSuccessReached(DownloadHandler)}:
     * a non-positive content length must not be treated as success.
     */
    @Test
    void testPercentageForSuccessReachedUnknownContentLength() throws Exception {
        final String methodname = "testPercentageForSuccessReachedUnknownContentLength(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());

        Assertions.assertFalse(dut.percentageForSuccessReached(percentageHandler(100, -1)));
        Assertions.assertFalse(dut.percentageForSuccessReached(percentageHandler(100, 0)));
    }

    /**
     * Test of {@link DownloadService#download(RecordVO)}: a failed download must
     * return {@code false} and must not promote the partial {@code .tmp} file to
     * the target file.
     */
    @Test
    void testDownloadWithRecordFailedDownloadKeepsTempFile() throws Exception {

        final String methodname = "testDownloadWithRecordFailedDownloadKeepsTempFile(): ";
        logger.info("{}start", methodname);

        final String broadcastJson = Files
                .readString(Path.of("src/test/resources/broadcast/broadcast_20200106.json"), StandardCharsets.UTF_8);
        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        // First request: the broadcast JSON. Every MP3 attempt then fails.
        factory.addResponse(HttpStatus.SC_OK, broadcastJson, broadcastJson.getBytes(StandardCharsets.UTF_8).length);
        factory.addException();
        factory.addException();
        factory.addException();
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy.</p>", DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow(), "60", "mp3postfix",
                "src/test/resources/broadcast/broadcast_20200106.json");
        final Path targetDir = Files.createTempDirectory("oe1downloader-test");
        final RecordVO targeted = recordVO.withTargetDir(targetDir);
        final Path targetFile = targeted.getTargetFile();

        final boolean result = dut.download(targeted);

        Assertions.assertFalse(result);
        Assertions.assertFalse(Files.exists(targetFile));
        // 1 broadcast fetch + 3 failed MP3 attempts (number_of_retries = 3).
        Assertions.assertEquals(4, factory.getRequests().size());
        FileUtils.deleteDirectory(targetDir.toFile());
    }

    /**
     * Test of {@link DownloadService#download(RecordVO)}: an empty streams list
     * must return {@code false} instead of throwing.
     */
    @Test
    void testDownloadRecordVOEmptyStreams() throws Oe1Exception {

        final String methodname = "testDownloadRecordVOEmptyStreams(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200107_empty_streams.json"), TestConfig.testConfig());
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy.</p>", DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow(), "60", "mp3postfix",
                "src/test/resources/broadcast/broadcast_20200107_empty_streams.json");

        final boolean result = dut.download(recordVO);

        Assertions.assertFalse(result);
    }

    /**
     * Test of {@link DownloadService#download(RecordVO)}: a stream with a blank
     * {@code loopStreamId} must return {@code false} instead of building a download
     * URL from it.
     */
    @Test
    void testDownloadRecordVOBlankLoopStreamId() throws Oe1Exception {

        final String methodname = "testDownloadRecordVOBlankLoopStreamId(): ";
        logger.info(methodname);

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200107_blank_loop_stream_id.json"), TestConfig.testConfig());
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy.</p>", DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow(), "60", "mp3postfix",
                "src/test/resources/broadcast/broadcast_20200107_blank_loop_stream_id.json");

        final boolean result = dut.download(recordVO);

        Assertions.assertFalse(result);
    }

    /**
     * Test of {@link DownloadService#download(RecordVO)}: a {@code null} first
     * stream must return {@code false} instead of throwing.
     */
    @Test
    void testDownloadRecordVONullStream() throws Oe1Exception {

        final String methodname = "testDownloadRecordVONullStream(): ";
        logger.info(methodname);

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200107_null_stream.json"), TestConfig.testConfig());
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy.</p>", DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow(), "60", "mp3postfix",
                "src/test/resources/broadcast/broadcast_20200107_null_stream.json");

        final boolean result = dut.download(recordVO);

        Assertions.assertFalse(result);
    }

    /**
     * Test of {@link DownloadService#download(RecordVO)}: a failed download must
     * keep the partial {@code .tmp} file so a later run can resume from it.
     */
    @Test
    void testDownloadWithRecordFailedDownloadKeepsPartialTempFile() throws Exception {

        final String methodname = "testDownloadWithRecordFailedDownloadKeepsPartialTempFile(): ";
        logger.info("{}start", methodname);

        final String broadcastJson = Files
                .readString(Path.of("src/test/resources/broadcast/broadcast_20200106.json"), StandardCharsets.UTF_8);
        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        // First request: the broadcast JSON. Every MP3 attempt then fails.
        factory.addResponse(HttpStatus.SC_OK, broadcastJson, broadcastJson.getBytes(StandardCharsets.UTF_8).length);
        factory.addException();
        factory.addException();
        factory.addException();
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy.</p>", DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow(), "60", "mp3postfix",
                "src/test/resources/broadcast/broadcast_20200106.json");
        final Path targetDir = Files.createTempDirectory("oe1downloader-test");
        final RecordVO targeted = recordVO.withTargetDir(targetDir);
        final Path targetFile = targeted.getTargetFile();
        final Path tempFile = targetFile.resolveSibling(targetFile.getFileName() + ".tmp");
        FileUtils.writeStringToFile(tempFile.toFile(), "partial", StandardCharsets.UTF_8);

        final boolean result = dut.download(targeted);

        Assertions.assertFalse(result);
        Assertions.assertFalse(Files.exists(targetFile));
        Assertions.assertTrue(Files.exists(tempFile));
        Assertions.assertEquals("partial", FileUtils.readFileToString(tempFile.toFile(), StandardCharsets.UTF_8));
        // 1 broadcast fetch + 3 failed MP3 attempts (number_of_retries = 3).
        Assertions.assertEquals(4, factory.getRequests().size());
        FileUtils.deleteDirectory(targetDir.toFile());
    }

    /**
     * Test of {@link DownloadService#downloadRecords(String, java.util.List)}: a
     * record whose target file already exists must be skipped and left untouched.
     */
    @Test
    void testDownloadRecordsSkipsExistingFile() throws Exception {

        final String methodname = "testDownloadRecordsSkipsExistingFile(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200106.json"), TestConfig.testConfig());
        final LocalDateTime scheduledStartLdt = DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow();
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy.</p>", scheduledStartLdt, "60", "mp3postfix",
                "src/test/resources/broadcast/broadcast_20200106.json");
        final Path targetDir = Files.createTempDirectory("oe1downloader-test");
        final File targetFile = targetDir.resolve(recordVO.getFilename()).toFile();
        FileUtils.writeStringToFile(targetFile, "already downloaded", StandardCharsets.UTF_8);

        dut.downloadRecords(targetDir, Arrays.asList(recordVO));

        Assertions.assertEquals("already downloaded", FileUtils.readFileToString(targetFile, StandardCharsets.UTF_8));
        Assertions.assertFalse(new File(targetFile.getPath() + ".tmp").exists());
        FileUtils.deleteDirectory(targetDir.toFile());
    }

    /**
     * Test of {@link DownloadService#downloadRecords(String, java.util.List)}: an
     * empty record list must not fail and must still create the target directory.
     */
    @Test
    void testDownloadRecordsEmptyList() throws Exception {

        final String methodname = "testDownloadRecordsEmptyList(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200106.json"), TestConfig.testConfig());
        final Path targetDir = Files.createTempDirectory("oe1downloader-test").resolve("nested");

        dut.downloadRecords(targetDir, Collections.emptyList());

        Assertions.assertTrue(Files.isDirectory(targetDir));
        FileUtils.deleteDirectory(targetDir.getParent().toFile());
    }

    /**
     * Test of {@link DownloadService#downloadRecords(Path, java.util.List)}: a
     * null record in the list must be skipped instead of aborting the batch.
     */
    @Test
    void testDownloadRecordsSkipsNullRecord() throws Exception {

        final String methodname = "testDownloadRecordsSkipsNullRecord(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200106.json"), TestConfig.testConfig());
        final Path targetDir = Files.createTempDirectory("oe1downloader-test");

        dut.downloadRecords(targetDir, Collections.singletonList(null));

        Assertions.assertTrue(Files.isDirectory(targetDir));
        FileUtils.deleteDirectory(targetDir.toFile());
    }

    /**
     * Test of {@link DownloadService#downloadRecords(Path, java.util.List)}: null
     * arguments must be rejected.
     */
    @Test
    void testDownloadRecordsNullArgumentsRejected() throws Exception {

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200106.json"), TestConfig.testConfig());
        Assertions.assertThrows(NullPointerException.class, () -> dut.downloadRecords(null, Collections.emptyList()));
        Assertions.assertThrows(NullPointerException.class, () -> dut.downloadRecords(Path.of("./mp3s"), null));
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: null
     * arguments must be rejected.
     */
    @Test
    void testDownloadWithHandlerNullArgumentsRejected() throws Exception {

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200106.json"), TestConfig.testConfig());
        Assertions.assertThrows(NullPointerException.class, () -> dut.download(null, new StringDownloadHandler()));
        Assertions.assertThrows(NullPointerException.class, () -> dut.download("http://example.test/x", null));
    }

    /**
     * Test of {@link DownloadService#download(RecordVO)}: a null record must be
     * rejected.
     */
    @Test
    void testDownloadRecordVONullRejected() throws Exception {

        final DownloadService dut = new DownloadService(
                new FileHttpClientFactory("src/test/resources/broadcast/broadcast_20200106.json"), TestConfig.testConfig());
        Assertions.assertThrows(NullPointerException.class, () -> dut.download((RecordVO) null));
    }

    /**
     * Test of {@link DownloadService#download(RecordVO)}: when the target file
     * cannot be created (its parent is a regular file), the download must fail
     * and return false instead of throwing.
     */
    @Test
    void testDownloadRecordVOMoveFailureReturnsFalse() throws Exception {

        final String methodname = "testDownloadRecordVOMoveFailureReturnsFalse(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        final String broadcastJson = FileUtils.readFileToString(
                new File("src/test/resources/broadcast/broadcast_20200106.json"), StandardCharsets.UTF_8);
        factory.addResponse(HttpStatus.SC_OK, broadcastJson, broadcastJson.getBytes(StandardCharsets.UTF_8).length);
        factory.addResponse(HttpStatus.SC_OK, "mp3 data", 8);

        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final LocalDateTime scheduledStartLdt = DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow();
        final Path blocker = Files.createTempFile("oe1downloader-blocker", ".file");
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den H\u00e4nden kann ich es auch",
                "<p>mit Irene Suchy.</p>", scheduledStartLdt, "60", "mp3postfix",
                "src/test/resources/broadcast/broadcast_20200106.json", blocker);

        Assertions.assertFalse(dut.download(recordVO));
        // the broadcast JSON is fetched once, then the MP3 download is retried
        // until the retry budget is exhausted (the temp file can never be
        // created under a regular file)
        Assertions.assertEquals(4, factory.getRequests().size());
        Files.deleteIfExists(blocker);
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: when the
     * server ignores a {@code Range} request and answers {@code 200} with the
     * whole file, the partial content must be discarded instead of appended to.
     */
    @Test
    void testDownloadWithHandlerRangeIgnoredRestartsFromScratch() throws Exception {

        final String methodname = "testDownloadWithHandlerRangeIgnoredRestartsFromScratch(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_OK, "hello ", 11);
        factory.addResponse(HttpStatus.SC_OK, "hello world", 11);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final PartialDownloadHandler handler = new PartialDownloadHandler(11);

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertTrue(result);
        Assertions.assertEquals("hello world", handler.getResult());
        Assertions.assertEquals(2, factory.getRequests().size());
        Assertions.assertEquals("bytes=6-", factory.getRequests().get(1).getFirstHeader("Range").getValue());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: a handler
     * throwing a {@link RuntimeException} must count as a failed attempt and be
     * retried, not abort the download.
     */
    @Test
    void testDownloadWithHandlerRuntimeExceptionIsRetried() throws Exception {

        final String methodname = "testDownloadWithHandlerRuntimeExceptionIsRetried(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        factory.addResponse(HttpStatus.SC_OK, "hello", 5);
        factory.addResponse(HttpStatus.SC_OK, "hello", 5);
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final DownloadHandler handler = new DownloadHandler() {

            private int calls = 0;
            private long contentLength = -1;

            @Override
            public void handleDownload(final InputStream input) {
                if (++calls == 1) {
                    throw new RuntimeException("simulated handler failure");
                }
            }

            @Override
            public boolean successful() {
                return calls > 1;
            }

            @Override
            public long getBytesDownloaded() {
                return 0;
            }

            @Override
            public long getContentLength() {
                return contentLength;
            }

            @Override
            public void setContentLength(final long length) {
                contentLength = length;
            }
        };

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertTrue(result);
        Assertions.assertEquals(2, factory.getRequests().size());
    }

    /**
     * Test of {@link DownloadService#download(String, DownloadHandler)}: progress
     * making attempts are capped in total, so a server that always returns a
     * single byte cannot keep the loop running forever.
     */
    @Test
    void testDownloadWithHandlerProgressAttemptsAreCapped() throws Exception {

        final String methodname = "testDownloadWithHandlerProgressAttemptsAreCapped(): ";
        logger.info("{}start", methodname);

        final ScriptedHttpClientFactory factory = new ScriptedHttpClientFactory();
        // Each attempt adds exactly one byte via a proper 206 response, so
        // every attempt makes progress and the retry budget is not consumed.
        factory.addResponse(HttpStatus.SC_OK, "x", 1000);
        for (int i = 1; i < 40; i++) {
            factory.addResponse(HttpStatus.SC_PARTIAL_CONTENT, "x", 1000 - i);
        }
        final DownloadService dut = new DownloadService(factory, TestConfig.testConfig());
        final PartialDownloadHandler handler = new PartialDownloadHandler(1000);

        final boolean result = dut.download("http://example.test/download", handler);

        Assertions.assertFalse(result);
        // number_of_retries (3) * MAX_ATTEMPTS_PER_RETRY (10)
        Assertions.assertEquals(30, factory.getRequests().size());
    }

    /**
     * Test of {@link DownloadService#download(RecordVO)}: a blank first stream
     * must not fail the record when a later stream has a usable loopStreamId.
     */
    @Test
    void testDownloadRecordVOFirstStreamBlankSecondUsable() throws Exception {

        final String methodname = "testDownloadRecordVOFirstStreamBlankSecondUsable(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(new FileHttpClientFactory(
                "src/test/resources/broadcast/broadcast_20200107_first_stream_blank_second_usable.json"),
                TestConfig.testConfig());
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy.</p>", DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow(), "60", "mp3postfix",
                "src/test/resources/broadcast/broadcast_20200107_first_stream_blank_second_usable.json");
        final Path targetDir = Files.createTempDirectory("oe1downloader-test");
        final RecordVO targeted = recordVO.withTargetDir(targetDir);

        final boolean result = dut.download(targeted);

        Assertions.assertTrue(result);
        Assertions.assertTrue(Files.exists(targeted.getTargetFile()));
        FileUtils.deleteDirectory(targetDir.toFile());
    }

    /**
     * Test of {@link DownloadService#download(RecordVO)}: a record whose
     * broadcast cannot be fetched must throw {@link Oe1Exception} instead of
     * returning {@code false}.
     */
    @Test
    void testDownloadRecordVONoBroadcastThrows() throws Exception {

        final String methodname = "testDownloadRecordVONoBroadcastThrows(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());
        final RecordVO recordVO = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy.</p>", DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow(), "60", "mp3postfix",
                "http://example.test/broadcast.json");

        Assertions.assertThrows(Oe1Exception.class, () -> dut.download(recordVO));
    }

    /**
     * Test of {@link DownloadService#setMp3Tag(RecordVO)}: a missing target file
     * must not throw.
     */
    @Test
    void testSetMp3TagMissingFile() throws Exception {

        final String methodname = "testSetMp3TagMissingFile(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());
        final RecordVO record = new RecordVO("20170429", "Pasticcio", "Mit den Händen kann ich es auch",
                "<p>mit Irene Suchy.</p>", DateParser.parseISO("2017-04-29T08:15:00+02:00").orElseThrow(), "41", "matrix",
                "http://oe1.orf.at/pasticcio", Path.of(FileUtils.getTempDirectoryPath()));

        dut.setMp3Tag(record);
    }

    /**
     * Test of the private {@code withOffset} helper: an existing {@code offset}
     * parameter must be replaced, not duplicated.
     */
    @Test
    void testWithOffsetReplacesExistingOffset() throws Exception {

        final String methodname = "testWithOffsetReplacesExistingOffset(): ";
        logger.info("{}start", methodname);

        final DownloadService dut = new DownloadService(new HttpClientFactory(), TestConfig.testConfig());

        Assertions.assertEquals("http://example.test/download?x=1&offset=42",
                invokeWithOffset(dut, "http://example.test/download?x=1&offset=0", 42));
        Assertions.assertEquals("http://example.test/do wnload?x=1&offset=42",
                invokeWithOffset(dut, "http://example.test/do wnload?x=1&offset=0", 42));
    }

    @Test
    void testFirstUsableLoopStreamId() throws Exception {
        Assertions.assertTrue(DownloadService.firstUsableLoopStreamId(null).isEmpty());
        Assertions.assertTrue(DownloadService.firstUsableLoopStreamId(List.of()).isEmpty());
        Assertions.assertTrue(DownloadService.firstUsableLoopStreamId(List.of(new StreamRef(" "))).isEmpty());
        Assertions.assertEquals("id-1",
                DownloadService.firstUsableLoopStreamId(List.of(new StreamRef(" "), new StreamRef("id-1"))).orElseThrow());
        Assertions.assertEquals("id-1",
                DownloadService.firstUsableLoopStreamId(Arrays.asList(null, new StreamRef("id-1"))).orElseThrow());
    }

    /**
     * Creates a {@link DownloadHandler} reporting the given byte counts.
     * @param bytesDownloaded bytes downloaded
     * @param contentLength   content length
     * @return handler stub
     */
    private DownloadHandler percentageHandler(final long bytesDownloaded, final long contentLength) {
        return new DownloadHandler() {

            @Override
            public boolean successful() {
                return false;
            }

            @Override
            public void setContentLength(final long length) {
            }

            @Override
            public void handleDownload(final InputStream input) {
            }

            @Override
            public long getContentLength() {
                return contentLength;
            }

            @Override
            public long getBytesDownloaded() {
                return bytesDownloaded;
            }
        };
    }

    /**
     * {@link HttpClientFactory} that replays a scripted sequence of responses and
     * records every {@link HttpGet} it receives.
     */
    static class ScriptedHttpClientFactory extends HttpClientFactory {

        /** scripted responses, consumed in order. */
        private final Deque<ScriptedResponse> responses = new ArrayDeque<>();

        /** requests received so far. */
        private final List<HttpGet> requests = new ArrayList<>();

        /**
         * Queues a response with the given status, body and content length.
         * @param status        HTTP status code
         * @param body          response body
         * @param contentLength content length reported by the entity, -1 for unknown
         */
        void addResponse(final int status, final String body, final long contentLength) {
            responses.add(new ScriptedResponse(status, body, contentLength));
        }

        /**
         * Queues a response without an entity.
         * @param status HTTP status code
         */
        void addNullEntityResponse(final int status) {
            responses.add(new ScriptedResponse(status, null, -1));
        }

        /**
         * Queues an {@link IOException} thrown by {@code execute}.
         */
        void addException() {
            responses.add(new ScriptedResponse(-1, null, -1));
        }

        /**
         * Gets the requests received so far.
         * @return recorded requests
         */
        List<HttpGet> getRequests() {
            return requests;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public CloseableHttpClient getHttpClient() {
            final CloseableHttpClient result = Mockito.mock(CloseableHttpClient.class);
            try {
                Mockito
                        .when(result.execute((HttpGet) Mockito.any(), (HttpClientResponseHandler<?>) Mockito.any()))
                        .thenAnswer(invocation -> {
                            final HttpGet request = invocation.getArgument(0);
                            requests.add(request);
                            final ScriptedResponse scripted = responses.poll();
                            if (scripted == null) {
                                throw new IOException("no scripted response left for " + request.getUri());
                            }
                            if (scripted.status < 0) {
                                throw new IOException("scripted failure for " + request.getUri());
                            }
                            final HttpClientResponseHandler<?> handler = invocation.getArgument(1);
                            return handler.handleResponse(scripted.toResponse());
                        });
            } catch (final IOException e) {
                throw new RuntimeException(e);
            }
            return result;
        }

        /** One scripted response. */
        private static class ScriptedResponse {

            /** HTTP status code. */
            private final int status;
            /** response body, null for a response without entity. */
            private final String body;
            /** content length reported by the entity. */
            private final long contentLength;

            ScriptedResponse(final int status, final String body, final long contentLength) {
                this.status = status;
                this.body = body;
                this.contentLength = contentLength;
            }

            ClassicHttpResponse toResponse() {
                final ClassicHttpResponse response = Mockito.mock(ClassicHttpResponse.class);
                Mockito.when(response.getCode()).thenReturn(status);
                if (body == null) {
                    Mockito.when(response.getEntity()).thenReturn(null);
                } else {
                    final HttpEntity entity = Mockito.mock(HttpEntity.class);
                    Mockito.when(entity.getContentLength()).thenReturn(contentLength);
                    try {
                        Mockito
                                .when(entity.getContent())
                                .thenAnswer(
                                        invocation -> new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
                    } catch (final IOException e) {
                        throw new RuntimeException(e);
                    }
                    Mockito.when(response.getEntity()).thenReturn(entity);
                }
                return response;
            }
        }
    }

    /**
     * {@link DownloadHandler} that accumulates the body and only reports success
     * once the expected total number of bytes has been downloaded. Unlike
     * {@link StringDownloadHandler}, which reports success after the first chunk,
     * this handler forces {@link DownloadService#download(String, DownloadHandler)}
     * to resume until the download is complete.
     */
    static class PartialDownloadHandler implements DownloadHandler {

        /** accumulated result. */
        private final StringBuffer result = new StringBuffer();

        /** expected total number of bytes. */
        private final long expectedBytes;

        /** content length reported by the server. */
        private long contentLength = -1;

        /**
         * Constructor.
         * @param expectedBytes expected total number of bytes
         */
        PartialDownloadHandler(final long expectedBytes) {
            this.expectedBytes = expectedBytes;
        }

        /**
         * Gets the accumulated result.
         * @return result as String
         */
        String getResult() {
            return result.toString();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void handleDownload(final InputStream input) {
            try {
                result.append(IOUtils.toString(input, StandardCharsets.UTF_8));
            } catch (final IOException e) {
                throw new RuntimeException(e);
            }
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void reset() {
            result.setLength(0);
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public boolean successful() {
            return result.length() >= expectedBytes;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public long getBytesDownloaded() {
            return result.length();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public long getContentLength() {
            return contentLength;
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public void setContentLength(final long contentLength) {
            this.contentLength = contentLength;
        }
    }

}
