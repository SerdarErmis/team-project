package data_access;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

public final class JavaHttpTextClient implements HttpTextClient {

    private final HttpClient client;

    public JavaHttpTextClient() {
        this(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build());
    }

    public JavaHttpTextClient(HttpClient client) {
        this.client = Objects.requireNonNull(client);
    }

    @Override
    public String get(URI uri)
            throws IOException, InterruptedException {

        HttpRequest request = HttpRequest.newBuilder(
                        Objects.requireNonNull(uri))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString(
                        StandardCharsets.UTF_8)
        );

        if (response.statusCode() < 200
                || response.statusCode() >= 300) {
            throw new IOException(
                    "HTTP request failed with status "
                            + response.statusCode()
            );
        }

        return response.body();
    }
}
