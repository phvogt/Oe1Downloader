package at.or.vogt.oe1downloader.download;

import java.io.IOException;
import java.net.SocketException;

import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.core5.http.io.HttpClientResponseHandler;
import org.mockito.Mockito;

/**
 * {@link HttpClientFactory} that simulates a connection reset before a response arrives.
 */
public class FileHttpClientFactoryConnectionReset extends HttpClientFactory {

    /**
     * {@inheritDoc}
     */
    @Override
    public CloseableHttpClient getHttpClient() {

        final CloseableHttpClient result = Mockito.mock(CloseableHttpClient.class);
        try {
            Mockito.when(result.execute(Mockito.any(HttpGet.class), Mockito.<HttpClientResponseHandler<Boolean>>any()))
                    .thenThrow(new SocketException("Connection reset"));
        } catch (final IOException e) {
            throw new RuntimeException(e);
        }

        return result;

    }

}
