package use_case.search_weather_locations;

import java.util.Objects;

public final class SearchWeatherLocationsInputData {

    private final String query;

    public SearchWeatherLocationsInputData(String query) {
        this.query = Objects.requireNonNull(query);
    }

    public String getQuery() {
        return query;
    }
}
