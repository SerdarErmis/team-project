package use_case.view_weather_history;

import entity.DailyWeather;
import entity.HourlyWeather;
import entity.WeatherLocation;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface ViewWeatherHistoryDataAccessInterface {

    // Both dates are inclusive, in the city's timezone.
    List<DailyWeather> getDailyWeather(
            WeatherLocation location,
            LocalDate startInclusive,
            LocalDate endInclusive
    );

    // Returns hourly data in this exact time interval.
    List<HourlyWeather> getHourlyWeather(
            WeatherLocation location,
            Instant startInclusive,
            Instant endExclusive
    );
}
