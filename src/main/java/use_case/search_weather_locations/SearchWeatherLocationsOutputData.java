package use_case.search_weather_locations;

import entity.WeatherLocation;

import java.util.List;
import java.util.Objects;

public final class SearchWeatherLocationsOutputData {

    private final String query;
    private final List<WeatherLocation> locations;

    public SearchWeatherLocationsOutputData(
            String query,
            List<WeatherLocation> locations) {

        this.query = Objects.requireNonNull(query);
        this.locations = List.copyOf(locations);
    }

    public String getQuery() {
        return query;
    }

    public List<WeatherLocation> getLocations() {
        return locations;
    }
}
