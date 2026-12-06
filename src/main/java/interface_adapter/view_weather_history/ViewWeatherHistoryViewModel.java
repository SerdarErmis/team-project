package interface_adapter.view_weather_history;

import entity.DailyWeather;
import entity.HourlyWeather;
import entity.WeatherLocation;
import entity.WeatherTimeRange;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Objects;

public final class ViewWeatherHistoryViewModel {

    private final PropertyChangeSupport support =
            new PropertyChangeSupport(this);

    private WeatherLocation location;
    private WeatherTimeRange range = WeatherTimeRange.ONE_MONTH;

    private List<DailyWeather> dailyWeather = List.of();
    private List<HourlyWeather> hourlyWeather = List.of();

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

    public void setResults(
            WeatherLocation location,
            WeatherTimeRange range,
            List<DailyWeather> dailyWeather,
            List<HourlyWeather> hourlyWeather) {

        this.location = Objects.requireNonNull(location);
        this.range = Objects.requireNonNull(range);
        this.dailyWeather = List.copyOf(dailyWeather);
        this.hourlyWeather = List.copyOf(hourlyWeather);

        support.firePropertyChange(
                "weatherHistory",
                null,
                this.range
        );
    }

    public void addPropertyChangeListener(
            PropertyChangeListener listener) {

        support.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(
            PropertyChangeListener listener) {

        support.removePropertyChangeListener(listener);
    }
}
