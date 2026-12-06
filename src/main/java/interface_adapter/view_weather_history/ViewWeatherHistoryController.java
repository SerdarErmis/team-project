
package interface_adapter.view_weather_history;

import entity.WeatherLocation;
import entity.WeatherTimeRange;

import use_case.view_weather_history.ViewWeatherHistoryInputData;
import use_case.view_weather_history.ViewWeatherHistoryOutputBoundary;
import use_case.view_weather_history.ViewWeatherHistoryRequestInputBoundary;

import java.util.Objects;

public final class ViewWeatherHistoryController {

    private final ViewWeatherHistoryRequestInputBoundary interactor;

    public ViewWeatherHistoryController(
            ViewWeatherHistoryRequestInputBoundary interactor) {

        this.interactor = Objects.requireNonNull(interactor);
    }

    public void loadHistory(
            WeatherLocation location,
            WeatherTimeRange range,
            ViewWeatherHistoryOutputBoundary outputBoundary) {

        ViewWeatherHistoryInputData inputData =
                new ViewWeatherHistoryInputData(location, range);

        interactor.execute(
                inputData,
                Objects.requireNonNull(outputBoundary)
        );
    }
}
