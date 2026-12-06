package use_case.view_weather_history;

public interface ViewWeatherHistoryRequestInputBoundary {

    void execute(
            ViewWeatherHistoryInputData inputData,
            ViewWeatherHistoryOutputBoundary outputBoundary
    );
}
