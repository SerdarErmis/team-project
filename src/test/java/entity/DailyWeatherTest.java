package entity;

import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.*;

public class DailyWeatherTest {

    @Test
    public void testValidDailyWeather() {
        DailyWeather weather = new DailyWeather(
                LocalDate.of(2026, 6, 15),
                30.5,
                18.2,
                4.8,
                22.0,
                65.0
        );

        assertEquals(
                LocalDate.of(2026, 6, 15),
                weather.getDate()
        );
        assertEquals(30.5, weather.getMaxTemperatureC(), 0.001);
        assertEquals(18.2, weather.getMinTemperatureC(), 0.001);
        assertEquals(4.8, weather.getPrecipitationMm(), 0.001);
        assertEquals(22.0, weather.getMaxWindSpeedKmh(), 0.001);
        assertEquals(
                65.0,
                weather.getMeanRelativeHumidityPercent(),
                0.001
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidTemperatureRange() {
        new DailyWeather(
                LocalDate.of(2026, 6, 15),
                10.0, 20.0, 4.8, 22.0, 65.0
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNegativePrecipitation() {
        new DailyWeather(
                LocalDate.of(2026, 6, 15),
                30.5, 18.2, -2.0, 22.0, 65.0
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNegativeWindSpeed() {
        new DailyWeather(
                LocalDate.of(2026, 6, 15),
                30.5, 18.2, 4.8, -5.0, 65.0
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidHumidity() {
        new DailyWeather(
                LocalDate.of(2026, 6, 15),
                30.5, 18.2, 4.8, 22.0, 120.0
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNonFiniteTemperature() {
        new DailyWeather(
                LocalDate.of(2026, 6, 15),
                Double.NaN, 18.2, 4.8, 22.0, 65.0
        );
    }
}
