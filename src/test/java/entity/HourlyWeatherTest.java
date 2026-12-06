package entity;

import org.junit.Test;

import java.time.Instant;

import static org.junit.Assert.*;

public class HourlyWeatherTest {

    private static final Instant TIMESTAMP =
            Instant.parse("2026-06-15T14:00:00Z");

    @Test
    public void testValidHourlyWeather() {
        HourlyWeather weather = new HourlyWeather(
                TIMESTAMP,
                25.5,
                1.2,
                18.0,
                65.0
        );

        assertEquals(TIMESTAMP, weather.getTimestamp());
        assertEquals(25.5, weather.getTemperatureC(), 0.001);
        assertEquals(1.2, weather.getPrecipitationMm(), 0.001);
        assertEquals(18.0, weather.getWindSpeedKmh(), 0.001);
        assertEquals(65.0,
                weather.getRelativeHumidityPercent(), 0.001);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNegativePrecipitation() {
        new HourlyWeather(
                TIMESTAMP, 25.5, -1.0, 18.0, 65.0
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNegativeWindSpeed() {
        new HourlyWeather(
                TIMESTAMP, 25.5, 1.2, -5.0, 65.0
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidHumidity() {
        new HourlyWeather(
                TIMESTAMP, 25.5, 1.2, 18.0, 120.0
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNonFiniteTemperature() {
        new HourlyWeather(
                TIMESTAMP, Double.NaN, 1.2, 18.0, 65.0
        );
    }

    @Test(expected = NullPointerException.class)
    public void testNullTimestamp() {
        new HourlyWeather(
                null, 25.5, 1.2, 18.0, 65.0
        );
    }
}
