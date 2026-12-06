package interface_adapter.search_weather_locations;

import use_case.search_weather_locations.SearchWeatherLocationsOutputBoundary;
import use_case.search_weather_locations.SearchWeatherLocationsOutputData;

import java.util.Objects;

public final class SearchWeatherLocationsPresenter
        implements SearchWeatherLocationsOutputBoundary {

    private final SearchWeatherLocationsViewModel viewModel;

    public SearchWeatherLocationsPresenter(
            SearchWeatherLocationsViewModel viewModel) {

        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void present(
            SearchWeatherLocationsOutputData outputData) {

        Objects.requireNonNull(outputData);

        viewModel.setResults(
                outputData.getQuery(),
                outputData.getLocations()
        );
    }
}
