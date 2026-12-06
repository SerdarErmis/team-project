package interface_adapter.search_weather_locations;

import use_case.search_weather_locations.SearchWeatherLocationsInputBoundary;
import use_case.search_weather_locations.SearchWeatherLocationsInputData;

import java.util.Objects;

public final class SearchWeatherLocationsController {

    private final SearchWeatherLocationsInputBoundary interactor;

    public SearchWeatherLocationsController(
            SearchWeatherLocationsInputBoundary interactor) {

        this.interactor = Objects.requireNonNull(interactor);
    }

    public void search(String query) {
        SearchWeatherLocationsInputData inputData =
                new SearchWeatherLocationsInputData(query);

        interactor.execute(inputData);
    }
}
