package interface_adapter.view_weather_history;

import use_case.view_weather_history.ViewWeatherHistoryOutputBoundary;
import use_case.view_weather_history.ViewWeatherHistoryOutputData;

import java.util.Objects;

public final class ViewWeatherHistoryPresenter
        implements ViewWeatherHistoryOutputBoundary {

    private final ViewWeatherHistoryViewModel viewModel;

    public ViewWeatherHistoryPresenter(
            ViewWeatherHistoryViewModel viewModel) {

        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void present(
            ViewWeatherHistoryOutputData outputData) {

        Objects.requireNonNull(outputData);

        viewModel.setResults(
                outputData.getLocation(),
                outputData.getRange(),
                outputData.getDailyWeather(),
                outputData.getHourlyWeather()
        );
    }
}
