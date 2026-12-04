package data_access;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class DatabentoHttpClient {

    private static final String BASE_URL =
            "https://hist.databento.com/v0/";

    private static final Set<String> ALLOWED_METHODS = Set.of(
            "metadata.list_datasets",
            "metadata.get_cost",
            "timeseries.get_range"
    );

    private final HttpClient httpClient;
    private final String apiKey;

    public DatabentoHttpClient(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("Databento API key is missing");
        }

        this.apiKey = apiKey;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    static String encodeForm(Map<String, String> parameters) {
        return parameters.entrySet().stream()
                .map(entry ->
                        URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8)
                                + "="
                                + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }

    HttpRequest buildRequest(String method, Map<String, String> parameters) {
        if (!ALLOWED_METHODS.contains(method)) {
            throw new IllegalArgumentException("Unsupported API method");
        }

        String credentials = apiKey + ":";
        String auth = Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8)
        );

        return HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + method))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Basic " + auth)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(
                        encodeForm(parameters)))
                .build();
    }

    public String post(String method, Map<String, String> parameters) {
        HttpRequest request = buildRequest(method, parameters);

        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() >= 200
                    && response.statusCode() < 300) {
                return response.body();
            }

            String errorBody = response.body();

            if (errorBody == null) {
                errorBody = "";
            }

            String details = errorBody.substring(
                    0, Math.min(errorBody.length(), 800)
            );

            throw new IllegalStateException(
                    "Databento returned HTTP "
                            + response.statusCode()
                            + ": " + details
            );

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Databento request interrupted", e);
        } catch (IOException e) {
            throw new IllegalStateException("Databento connection failed", e);
        }
    }
}
