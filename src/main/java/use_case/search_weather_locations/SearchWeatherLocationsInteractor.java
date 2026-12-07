package use_case.search_weather_locations;

import entity.WeatherLocation;

import java.util.List;
import java.util.Objects;

public final class SearchWeatherLocationsInteractor
        implements SearchWeatherLocationsInputBoundary {

    private final SearchWeatherLocationsDataAccessInterface dataAccess;
    private final SearchWeatherLocationsOutputBoundary presenter;

    public SearchWeatherLocationsInteractor(
            SearchWeatherLocationsDataAccessInterface dataAccess,
            SearchWeatherLocationsOutputBoundary presenter) {

        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void execute(SearchWeatherLocationsInputData inputData) {
        String query = Objects.requireNonNull(
                inputData).getQuery().strip();

        if (query.isEmpty()) {
            presenter.present(
                    new SearchWeatherLocationsOutputData(
                            query, List.of()));
            return;
        }

        List<WeatherLocation> locations =
                dataAccess.searchLocations(query);

        presenter.present(
                new SearchWeatherLocationsOutputData(
                        query, locations));
    }
}
