package data_access;

import entity.WeatherLocation;
import use_case.search_weather_locations.SearchWeatherLocationsDataAccessInterface;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

public final class OpenMeteoGeocodingDataAccessObject
        implements SearchWeatherLocationsDataAccessInterface {

    private static final String BASE_URL =
            "https://geocoding-api.open-meteo.com/v1/search";

    private final HttpTextClient httpClient;
    private final OpenMeteoGeocodingParser parser;

    public OpenMeteoGeocodingDataAccessObject(
            HttpTextClient httpClient,
            OpenMeteoGeocodingParser parser) {

        this.httpClient = Objects.requireNonNull(httpClient);
        this.parser = Objects.requireNonNull(parser);
    }

    @Override
    public List<WeatherLocation> searchLocations(String query) {
        String searchTerm = Objects.requireNonNull(query).strip();

        if (searchTerm.length() < 2) {
            return List.of();
        }

        String encodedQuery = URLEncoder.encode(
                searchTerm,
                StandardCharsets.UTF_8
        );

        URI uri = URI.create(
                BASE_URL
                        + "?name=" + encodedQuery
                        + "&count=10"
                        + "&language=en"
                        + "&format=json"
        );

        try {
            String response = httpClient.get(uri);
            return parser.parse(response);

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Weather location search was interrupted.",
                    exception
            );

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to search weather locations.",
                    exception
            );
        }
    }
}
