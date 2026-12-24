package at.or.vogt.oe1downloader.download;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;

import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Test for {@link StringDownloadHandler}.
 */
class StringDownloadHandlerTest {

    /** Logger. */
    private final Logger logger = LoggerFactory.getLogger(StringDownloadHandlerTest.class);

    /**
     * Test for {@link StringDownloadHandler#handleDownload(java.io.InputStream)}.
     */
    @Test
    void testHandleDownload() {

        final StringDownloadHandler dut = new StringDownloadHandler();
        dut.handleDownload(IOUtils.toInputStream("test", Charset.defaultCharset()));
        Assertions.assertEquals("test", dut.getResult());
    }

    /**
     * Test for {@link StringDownloadHandler#handleDownload(java.io.InputStream)}.
     */
    @Test
    void testHandleDownloadException() {

        final String methodname = "testHandleDownloadException(): ";

        final StringDownloadHandler dut = new StringDownloadHandler();
        final RuntimeException exception = Assertions
                .assertThrows(RuntimeException.class, () -> dut.handleDownload(new InputStream() {

                    @Override
                    public int read() throws IOException {
                        logger.info("{}throwing exception", methodname);
                        throw new IOException("test");
                    }
                }));
        Assertions.assertEquals("java.io.IOException: test", exception.getMessage());
    }

    /**
     * Test for {@link StringDownloadHandler#reset()}.
     */
    @Test
    void testResetClearsResultAndSuccessFlag() {

        final StringDownloadHandler dut = new StringDownloadHandler();
        dut.handleDownload(IOUtils.toInputStream("test", Charset.defaultCharset()));
        Assertions.assertTrue(dut.successful());
        Assertions.assertEquals(4L, dut.getBytesDownloaded());

        dut.reset();
        Assertions.assertFalse(dut.successful());
        Assertions.assertEquals("", dut.getResult());
        Assertions.assertEquals(0L, dut.getBytesDownloaded());
    }

    /**
     * Test for {@link StringDownloadHandler#getContentLength()} and
     * {@link StringDownloadHandler#setContentLength(long)}.
     */
    @Test
    void testContentLengthRoundTrip() {

        final StringDownloadHandler dut = new StringDownloadHandler();
        Assertions.assertEquals(0L, dut.getContentLength());
        dut.setContentLength(42L);
        Assertions.assertEquals(42L, dut.getContentLength());
    }

}
