package at.or.vogt.oe1downloader.json;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import at.or.vogt.oe1downloader.Oe1Exception;
import at.or.vogt.oe1downloader.config.AppConfig;
import at.or.vogt.oe1downloader.config.TestConfig;
import at.or.vogt.oe1downloader.download.DownloadHandler;
import at.or.vogt.oe1downloader.download.DownloadService;
import at.or.vogt.oe1downloader.download.FileDownloadService;
import at.or.vogt.oe1downloader.download.HttpClientFactory;
import at.or.vogt.oe1downloader.download.StringDownloadHandler;
import at.or.vogt.oe1downloader.json.bean.BroadcastSummary;
import at.or.vogt.oe1downloader.json.bean.ProgramDay;

/**
 * Test for {@link at.or.vogt.oe1downloader.json.JsonGetter}.
 */
class JsonGetterTest {

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(JsonGetterTest.class);

    /**
     * Gets the Days
     * ({@link at.or.vogt.oe1downloader.json.JsonGetter#getProgram(String)}).
     * @throws Exception if an error occurs
     */
    @Test
    void testGetProgram() throws Oe1Exception {

        final String methodname = "testGetProgram(): ";
        logger.info("{}start", methodname);

        final AppConfig config = TestConfig.testConfig();
        final DownloadService testDownloadService = new FileDownloadService(new HttpClientFactory(), config);
        final JsonGetter dut = new JsonGetter(testDownloadService, config);

        final List<ProgramDay> result = dut.getProgram("src/test/resources/program/program_20200106.json");

        logger.info("{}result = {}", methodname, result);
        Assertions.assertNotNull(result);
        result.forEach(p -> p.broadcasts().forEach(b -> logger.info(" broadcast = {}", b.toString())));
        Assertions.assertEquals(1, result.size());
    }

    @Test
    void testGetBroadcast() throws Oe1Exception {
        final String methodname = "testGetBroadcast(): ";
        logger.info("{}start", methodname);

        final AppConfig config = TestConfig.testConfig();
        final DownloadService testDownloadService = new FileDownloadService(new HttpClientFactory(), config);
        final JsonGetter dut = new JsonGetter(testDownloadService, config);

        final BroadcastSummary result = dut.getBroadcast("src/test/resources/broadcast/broadcast_20200106.json");

        logger.info("{}result = {}", methodname, result);
        Assertions.assertNotNull(result);
    }

    @Test
    void testGetProgramMalformedJsonThrows() throws Oe1Exception {
        final AppConfig config = TestConfig.testConfig();
        final DownloadService testDownloadService = new FileDownloadService(new HttpClientFactory(), config);
        final JsonGetter dut = new JsonGetter(testDownloadService, config);

        // The empty fixture downloads fine but cannot be parsed.
        Assertions.assertThrows(Oe1JsonParseException.class,
                () -> dut.getProgram("src/test/resources/broadcast/broadcast_20200107_no_broadcast.json"));
    }

    @Test
    void testGetBroadcastMalformedJsonThrows() throws Oe1Exception {
        final AppConfig config = TestConfig.testConfig();
        final DownloadService testDownloadService = new FileDownloadService(new HttpClientFactory(), config);
        final JsonGetter dut = new JsonGetter(testDownloadService, config);

        Assertions.assertThrows(Oe1JsonParseException.class,
                () -> dut.getBroadcast("src/test/resources/broadcast/broadcast_20200107_no_broadcast.json"));
    }

    @Test
    void testGetProgramDownloadFailureThrows() throws Oe1Exception {
        final AppConfig config = TestConfig.testConfig();
        final DownloadService failingService = new DownloadService(new HttpClientFactory(), config) {
            @Override
            public boolean download(final String url, final DownloadHandler handler) {
                return false;
            }
        };
        final JsonGetter dut = new JsonGetter(failingService, config);

        final Oe1Exception exception = Assertions.assertThrows(Oe1Exception.class,
                () -> dut.getProgram("https://example.test/program.json"));
        Assertions.assertEquals("could not download the url https://example.test/program.json", exception.getMessage());
    }

    @Test
    void testDumpJson() throws Oe1Exception {
        final String methodname = "testDumpJson(): ";
        logger.info("{}start", methodname);

        final AppConfig config = TestConfig.testConfig();
        final DownloadService testDownloadService = new FileDownloadService(new HttpClientFactory(), config);
        final JsonGetter dut = new JsonGetter(testDownloadService, config);

        final String json = "{\"test\": \"1\"}";

        dut.dumpJson(json, "test.json");
        Assertions.assertTrue(new File("logs/testdir/test.json").exists());
        new File("logs/testdir/test.json").delete();

    }

    @Test
    void testDumpRealJson() throws Oe1Exception {
        final String methodname = "testDumpRealJson(): ";
        logger.info("{}start", methodname);

        final AppConfig config = TestConfig.testConfig();
        final DownloadService testDownloadService = new DownloadService(new HttpClientFactory(), config);

        final JsonGetter dut = new JsonGetter(testDownloadService, config);
        final StringDownloadHandler handler = new StringDownloadHandler();
        final boolean successfulDownload = testDownloadService.download(config.jsonUrl().toString(), handler);
        if (!successfulDownload) {
            Assertions.fail("should be successful!");
        }

        final String json = handler.getResult();
        dut.dumpJson(json, "program.json");
    }

    @Test
    void testEscapeFilename() throws Oe1Exception {
        final String methodname = "testEscapeFilename(): ";
        logger.info("{}start", methodname);

        final AppConfig config = TestConfig.testConfig();
        final DownloadService testDownloadService = new FileDownloadService(new HttpClientFactory(), config);
        final JsonGetter dut = new JsonGetter(testDownloadService, config);

        Assertions.assertEquals("program.json", dut.escapeFilename("program.json"));
        Assertions
                .assertEquals("_oe1_api_json_4.0_broadcast_583255_20200104",
                        dut.escapeFilename("https://audioapi.orf.at/oe1/api/json/4.0/broadcast/583255/20200104"));

    }
}
