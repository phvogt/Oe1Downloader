package at.or.vogt.oe1downloader.download;

import java.io.File;
import java.io.IOException;

import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.HttpStatus;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.apache.hc.core5.http.io.entity.FileEntity;
import org.apache.hc.core5.http.message.BasicClassicHttpResponse;
import org.mockito.Mockito;

/**
 * {@link HttpClientFactory} that reads from files.
 */
public class FileHttpClientFactory extends HttpClientFactory {

    /** name of file to load response from */
    private final String responseFilename;

    /**
     * Constructor.
     * @param responseFilename response file name
     */
    public FileHttpClientFactory(final String responseFilename) {
        this.responseFilename = responseFilename;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public CloseableHttpClient getHttpClient() {

        final CloseableHttpClient result = Mockito.mock(CloseableHttpClient.class);
        try {
            Mockito.when(result.execute(Mockito.any(HttpGet.class), Mockito.<HttpClientResponseHandler<Boolean>>any()))
                    .thenAnswer(invocation -> {
                        final HttpClientResponseHandler<Boolean> handler = invocation.getArgument(1);
                        try (final ClassicHttpResponse response = new BasicClassicHttpResponse(HttpStatus.SC_OK)) {
                            response.setEntity(new FileEntity(new File(responseFilename), ContentType.APPLICATION_JSON));
                            return handler.handleResponse(response);
                        }
                    });
        } catch (final IOException e) {
            throw new RuntimeException(e);
        }

        return result;

    }

}
