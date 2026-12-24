package at.or.vogt.oe1downloader;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.nio.file.Path;
import java.util.Collection;

import org.apache.commons.io.FileUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import at.or.vogt.oe1downloader.cli.CommandLineParser;
import at.or.vogt.oe1downloader.config.AppConfig;
import at.or.vogt.oe1downloader.config.TestConfig;
import at.or.vogt.oe1downloader.download.DownloadHandler;
import at.or.vogt.oe1downloader.download.DownloadService;
import at.or.vogt.oe1downloader.download.HttpClientFactory;
import at.or.vogt.oe1downloader.download.RecordVO;

/**
 * Test for {@link at.or.vogt.oe1downloader.Main}.
 */
class MainTest {

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(MainTest.class);

    /**
     * Tests
     * {@link at.or.vogt.oe1downloader.Main#doDownloads(DownloadService, String, String, AppConfig)}
     * .
     */
    @Test
    @Disabled("jsonGetter works with current date")
    void testDoDownloads() throws Oe1Exception {

        final String methodname = "testDoDownloads(): ";
        logger.info("{}start", methodname);

        final Main dut = new Main();
        final DownloadService downloadService = new DownloadService(new HttpClientFactory(), TestConfig.testConfig()) {

            /**
             * {@inheritDoc}
             */
            @Override
            public boolean download(final String url, final DownloadHandler handler) {

                boolean result = false;
                try {
                    if (url.startsWith("src/test/resources")) {
                        handler.handleDownload(new FileInputStream("src/test/resources/tag/broadcast20170429.json"));
                    } else if ("https://audioapi.orf.at/oe1/api/json/current/broadcast/468460/20170423".equals(url)) {
                        handler.handleDownload(new FileInputStream("src/test/resources/showinfo/20170429.json"));
                    } else {
                        handler.handleDownload(new FileInputStream("src/test/resources/test.mp3"));
                    }
                    result = handler.successful();
                } catch (final FileNotFoundException e) {
                    throw new RuntimeException(e);
                }

                return result;
            }

        };

        // delete old files
        final Collection<File> oldFiles = FileUtils
                .listFiles(FileUtils.getTempDirectory(), new String[] { "mp3" }, false);
        logger.info("{}oldFiles = {}", methodname, oldFiles);
        for (final File file : oldFiles) {
            if (file.getName().contains("kolleg_17.08.2015")) {
                file.delete();
            }
        }

        final File expectedFile = new File(FileUtils.getTempDirectoryPath() + "/41_matrix_23.04.2017.mp3");
        if (expectedFile.exists()) {
            expectedFile.delete();
        }
        dut.doDownloads(downloadService, "src/test/resources/tag/", Path.of(FileUtils.getTempDirectoryPath()),
                TestConfig.testConfig());
        Assertions.assertTrue(expectedFile.exists());
    }

    /**
     * Tests {@link at.or.vogt.oe1downloader.Main#getDownloadService(AppConfig)}.
     */
    @Test
    void testGetDownloadService() throws Oe1Exception {

        final String methodname = "testGetDownloadService(): ";
        logger.info("{}start", methodname);

        final Main dut = new Main();

        final DownloadService downloadService = dut.getDownloadService(TestConfig.testConfig());
        Assertions.assertNotNull(downloadService);
        logger.info("{}downloadService = {}", methodname, downloadService);
    }

    /**
     * Tests {@link at.or.vogt.oe1downloader.Main#getTargetDirectory(String, AppConfig)}.
     */
    @Test
    void testGetTargetDirectory() throws Oe1Exception {

        final String methodname = "testGetter(): ";
        logger.info("{}start", methodname);

        final Main dut = new Main();
        final AppConfig config = TestConfig.testConfig();

        final Path targetDirectory = dut.getTargetDirectory(null, config);
        Assertions.assertNotNull(targetDirectory);
        logger.info("{}targetDirectory = {}", methodname, targetDirectory);
        Assertions.assertEquals(Path.of("./150826"), targetDirectory);

        final Path targetDirectory2 = dut.getTargetDirectory("testdir", config);
        Assertions.assertNotNull(targetDirectory2);
        logger.info("{}targetDirectory2 = {}", methodname, targetDirectory2);
        Assertions.assertEquals(Path.of("testdir"), targetDirectory2);

    }

    /**
     * Tests that {@link Main#doDownloads(DownloadService, String, Path, AppConfig)}
     * propagates an {@link Oe1Exception} when the program JSON cannot be fetched.
     */
    @Test
    void testDoDownloadsProgramDownloadFailureThrows() throws Oe1Exception {

        final Main dut = new Main();
        final DownloadService downloadService = new DownloadService(new HttpClientFactory(), TestConfig.testConfig()) {
            @Override
            public boolean download(final String url, final DownloadHandler handler) {
                return false;
            }
        };

        final Oe1Exception exception = Assertions.assertThrows(Oe1Exception.class, () -> dut.doDownloads(
                downloadService, "http://example.test/program.json", Path.of("./mp3s"), TestConfig.testConfig()));
        Assertions.assertTrue(exception.getMessage().contains("could not download the url"));
    }

    /**
     * Tests that {@link Main#doDownloads(DownloadService, String, Path, AppConfig)}
     * wraps an {@link java.io.IOException} from {@code downloadRecords} in an
     * {@link Oe1Exception}.
     */
    @Test
    void testDoDownloadsDownloadRecordsIOExceptionWrapped() throws Oe1Exception {

        final Main dut = new Main();
        final DownloadService downloadService = new DownloadService(new HttpClientFactory(), TestConfig.testConfig()) {
            @Override
            public boolean download(final String url, final DownloadHandler handler) {
                try {
                    handler.handleDownload(new FileInputStream("src/test/resources/program/program_none.json"));
                    return handler.successful();
                } catch (final FileNotFoundException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public void downloadRecords(final Path targetDirectory, final java.util.List<RecordVO> records)
                    throws java.io.IOException {
                throw new java.io.IOException("disk full");
            }
        };

        final Oe1Exception exception = Assertions.assertThrows(Oe1Exception.class, () -> dut.doDownloads(
                downloadService, "http://example.test/program.json", Path.of("./mp3s"), TestConfig.testConfig()));
        Assertions.assertTrue(exception.getMessage().contains("error downloading records to"));
        Assertions.assertInstanceOf(java.io.IOException.class, exception.getCause());
    }

    /**
     * Tests {@link Main#showUsage(String)}.
     */
    @Test
    void testShowUsage() {

        final String methodname = "testShowUsage(): ";
        logger.info("{}start", methodname);

        final Main dut = new Main();
        dut.showUsage(null);

        dut.showUsage("error x");
    }

    /**
     * Tests {@link at.or.vogt.oe1downloader.Main#processCommandline(String[])}.
     */
    @Test
    void testProcessCommandline() {

        final String methodname = "testProcessCommandline(): ";
        logger.info("{}start", methodname);

        final Main dut = new Main();

        try {
            final CommandLineParser cmd = dut.processCommandline(new String[] {});
            Assertions.assertNotNull(cmd);
        } catch (final SystemExitException e) {
            logger.error("error", e);
            Assertions.fail();
        }

        try {
            dut.processCommandline(new String[] { "-h" });
            logger.error("error");
            Assertions.fail();
        } catch (final SystemExitException e) {
            Assertions.assertEquals(0, e.getExitCode());
        }

        try {
            dut.processCommandline(new String[] { "-x" });
            logger.error("error");
            Assertions.fail();
        } catch (final SystemExitException e) {
            Assertions.assertEquals(2, e.getExitCode());
        }
    }

}
