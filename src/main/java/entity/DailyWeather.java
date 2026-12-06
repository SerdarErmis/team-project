package entity;

import java.time.LocalDate;
import java.util.Objects;

public final class DailyWeather {

    private final LocalDate date;
    private final double maxTemperatureC;
    private final double minTemperatureC;
    private final double precipitationMm;
    private final double maxWindSpeedKmh;
    private final double meanRelativeHumidityPercent;

    public DailyWeather(
            LocalDate date,
            double maxTemperatureC,
            double minTemperatureC,
            double precipitationMm,
            double maxWindSpeedKmh,
            double meanRelativeHumidityPercent) {

        this.date = Objects.requireNonNull(date);

        if (!Double.isFinite(maxTemperatureC)
                || !Double.isFinite(minTemperatureC)
                || !Double.isFinite(precipitationMm)
                || !Double.isFinite(maxWindSpeedKmh)
                || !Double.isFinite(meanRelativeHumidityPercent)) {
            throw new IllegalArgumentException(
                    "Weather values must be finite.");
        }

        if (maxTemperatureC < minTemperatureC) {
            throw new IllegalArgumentException(
                    "Maximum temperature cannot be below minimum.");
        }

        if (precipitationMm < 0 || maxWindSpeedKmh < 0) {
            throw new IllegalArgumentException(
                    "Precipitation and wind speed cannot be negative.");
        }

        if (meanRelativeHumidityPercent < 0
                || meanRelativeHumidityPercent > 100) {
            throw new IllegalArgumentException(
                    "Relative humidity must be between 0 and 100.");
        }

        this.maxTemperatureC = maxTemperatureC;
        this.minTemperatureC = minTemperatureC;
        this.precipitationMm = precipitationMm;
        this.maxWindSpeedKmh = maxWindSpeedKmh;
        this.meanRelativeHumidityPercent =
                meanRelativeHumidityPercent;
    }

    public LocalDate getDate() {
        return date;
    }

    public double getMaxTemperatureC() {
        return maxTemperatureC;
    }

    public double getMinTemperatureC() {
        return minTemperatureC;
    }

    public double getPrecipitationMm() {
        return precipitationMm;
    }

    public double getMaxWindSpeedKmh() {
        return maxWindSpeedKmh;
    }

    public double getMeanRelativeHumidityPercent() {
        return meanRelativeHumidityPercent;
    }
}
