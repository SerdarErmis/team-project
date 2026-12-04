package entity;

import java.time.Instant;
import java.util.Objects;

public final class HourlyWeather {

    private final Instant timestamp;
    private final double temperatureC;
    private final double precipitationMm;
    private final double windSpeedKmh;
    private final double relativeHumidityPercent;

    public HourlyWeather(
            Instant timestamp,
            double temperatureC,
            double precipitationMm,
            double windSpeedKmh,
            double relativeHumidityPercent) {

        this.timestamp = Objects.requireNonNull(timestamp);

        if (!Double.isFinite(temperatureC)
                || !Double.isFinite(precipitationMm)
                || !Double.isFinite(windSpeedKmh)
                || !Double.isFinite(relativeHumidityPercent)) {
            throw new IllegalArgumentException(
                    "Weather values must be finite.");
        }

        if (precipitationMm < 0 || windSpeedKmh < 0) {
            throw new IllegalArgumentException(
                    "Precipitation and wind speed cannot be negative.");
        }

        if (relativeHumidityPercent < 0
                || relativeHumidityPercent > 100) {
            throw new IllegalArgumentException(
                    "Relative humidity must be between 0 and 100.");
        }

        this.temperatureC = temperatureC;
        this.precipitationMm = precipitationMm;
        this.windSpeedKmh = windSpeedKmh;
        this.relativeHumidityPercent = relativeHumidityPercent;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public double getTemperatureC() {
        return temperatureC;
    }

    public double getPrecipitationMm() {
        return precipitationMm;
    }

    public double getWindSpeedKmh() {
        return windSpeedKmh;
    }

    public double getRelativeHumidityPercent() {
        return relativeHumidityPercent;
    }
}
