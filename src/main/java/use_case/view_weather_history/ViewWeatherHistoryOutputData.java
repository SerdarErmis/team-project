package use_case.view_weather_history;

import entity.DailyWeather;
import entity.HourlyWeather;
import entity.WeatherLocation;
import entity.WeatherTimeRange;

import java.util.List;
import java.util.Objects;

public final class ViewWeatherHistoryOutputData {

    private final WeatherLocation location;
    private final WeatherTimeRange range;
    private final List<DailyWeather> dailyWeather;
    private final List<HourlyWeather> hourlyWeather;

    public ViewWeatherHistoryOutputData(
            WeatherLocation location,
            WeatherTimeRange range,
            List<DailyWeather> dailyWeather,
            List<HourlyWeather> hourlyWeather) {

        this.location = Objects.requireNonNull(location);
        this.range = Objects.requireNonNull(range);
        this.dailyWeather = List.copyOf(dailyWeather);
        this.hourlyWeather = List.copyOf(hourlyWeather);
    }

    public WeatherLocation getLocation() {
        return location;
    }

    public WeatherTimeRange getRange() {
        return range;
    }

    public List<DailyWeather> getDailyWeather() {
        return dailyWeather;
    }

    public List<HourlyWeather> getHourlyWeather() {
        return hourlyWeather;
    }
}
