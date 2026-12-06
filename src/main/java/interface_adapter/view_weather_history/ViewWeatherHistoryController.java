package interface_adapter.view_weather_history;

import entity.WeatherLocation;
import entity.WeatherTimeRange;
import use_case.view_weather_history.ViewWeatherHistoryInputBoundary;
import use_case.view_weather_history.ViewWeatherHistoryInputData;

import java.util.Objects;

public final class ViewWeatherHistoryController {

    private final ViewWeatherHistoryInputBoundary interactor;

    public ViewWeatherHistoryController(
            ViewWeatherHistoryInputBoundary interactor) {

        this.interactor = Objects.requireNonNull(interactor);
    }

    public void loadHistory(
            WeatherLocation location,
            WeatherTimeRange range) {

        ViewWeatherHistoryInputData inputData =
                new ViewWeatherHistoryInputData(location, range);

        interactor.execute(inputData);
    }
}
