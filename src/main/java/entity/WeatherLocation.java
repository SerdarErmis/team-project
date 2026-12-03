package entity;

import java.time.ZoneId;
import java.util.Objects;

public final class WeatherLocation {

    private final String name;
    private final String country;
    private final double latitude;
    private final double longitude;
    private final ZoneId timeZone;

    public WeatherLocation(
            String name,
            String country,
            double latitude,
            double longitude,
            String timeZone) {

        this.name = Objects.requireNonNull(name).strip();
        this.country = Objects.requireNonNull(country).strip();

        if (this.name.isEmpty() || this.country.isEmpty()) {
            throw new IllegalArgumentException(
                    "Location name and country cannot be empty."
            );
        }

        if (!Double.isFinite(latitude)
                || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException(
                    "Invalid geographic coordinates."
            );
        }

        this.latitude = latitude;
        this.longitude = longitude;
        this.timeZone = ZoneId.of(
                Objects.requireNonNull(timeZone)
        );
    }

    public String getName() {
        return name;
    }

    public String getCountry() {
        return country;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public ZoneId getTimeZone() {
        return timeZone;
    }
}
