package use_case.view_weather_history;

import entity.WeatherLocation;
import entity.WeatherTimeRange;

import java.util.Objects;

public final class ViewWeatherHistoryInputData {

    private final WeatherLocation location;
    private final WeatherTimeRange range;

    public ViewWeatherHistoryInputData(
            WeatherLocation location,
            WeatherTimeRange range) {

        this.location = Objects.requireNonNull(location);
        this.range = Objects.requireNonNull(range);
    }

    public WeatherLocation getLocation() {
        return location;
    }

    public WeatherTimeRange getRange() {
        return range;
    }
}
