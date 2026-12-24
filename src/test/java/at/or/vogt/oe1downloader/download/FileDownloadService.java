package at.or.vogt.oe1downloader.download;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

import at.or.vogt.oe1downloader.config.AppConfig;

/**
 * Test download service that loads the URLs from the file.
 */
public class FileDownloadService extends DownloadService {

    /**
     * Constructor.
     * @param httpClientFactory http client factory
     * @param config            application configuration
     */
    public FileDownloadService(final HttpClientFactory httpClientFactory, final AppConfig config) {
        super(httpClientFactory, config);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean download(final String url, final DownloadHandler handler) {

        boolean result = false;
        try {
            handler.handleDownload(new FileInputStream(new File(url)));
            result = handler.successful();
        } catch (final IOException e) {
            throw new RuntimeException("error testing", e);
        }
        return result;
    }

}
