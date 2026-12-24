package at.or.vogt.oe1downloader.download;

import java.io.InputStream;

/**
 * Handler for downloads.
 */
public interface DownloadHandler {

    /**
     * Content length reported by server.
     * @param length the length reported by the server
     */
    void setContentLength(long length);

    /**
     * Get the content length reported by the server.
     * @return length reported by the server
     */
    long getContentLength();

    /**
     * Handle the download.
     * @param input input stream with content
     */
    void handleDownload(InputStream input);

    /**
     * Returns the number of bytes downloaded.
     * @return number of bytes downloaded
     */
    long getBytesDownloaded();

    /**
     * Discards any partially downloaded content, e.g. because the server ignored a
     * {@code Range} request and is sending the whole file again. The default
     * implementation does nothing.
     */
    default void reset() {
    }

    /**
     * Check if download was successful.
     * @return true if successful otherwise false
     */
    boolean successful();

}
