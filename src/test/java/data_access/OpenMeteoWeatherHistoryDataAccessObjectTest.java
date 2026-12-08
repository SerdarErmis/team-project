package data_access;

import entity.DailyWeather;
import entity.HourlyWeather;
import entity.WeatherLocation;
import org.junit.Test;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class OpenMeteoWeatherHistoryDataAccessObjectTest {

    private static WeatherLocation wichita() {
        return new WeatherLocation(
                "Wichita",
                "United States",
                37.69,
                -97.34,
                "America/Chicago"
        );
    }

    private static OpenMeteoWeatherHistoryDataAccessObject createDao(
            HttpTextClient client) {

        return new OpenMeteoWeatherHistoryDataAccessObject(
                client,
                new OpenMeteoWeatherHistoryParser()
        );
    }

    @Test
    public void testDailyWeatherRequest() {
        AtomicReference<URI> requestedUri =
                new AtomicReference<>();

        HttpTextClient fakeClient = uri -> {
            requestedUri.set(uri);

            return "{"
                    + "\"daily\": {"
                    + "\"time\": [\"2026-12-01\"],"
                    + "\"temperature_2m_max\": [20.0],"
                    + "\"temperature_2m_min\": [8.0],"
                    + "\"precipitation_sum\": [2.5],"
                    + "\"wind_speed_10m_max\": [25.0],"
                    + "\"relative_humidity_2m_mean\": [60.0]"
                    + "}"
                    + "}";
        };

        List<DailyWeather> results = createDao(fakeClient)
                .getDailyWeather(
                        wichita(),
                        LocalDate.of(2026, 12, 1),
                        LocalDate.of(2026, 12, 1)
                );

        URI uri = requestedUri.get();
        assertNotNull(uri);

        assertEquals(
                "archive-api.open-meteo.com",
                uri.getHost()
        );

        assertEquals("/v1/archive", uri.getPath());

        String query = uri.getRawQuery();

        assertTrue(query.contains("latitude=37.69"));
        assertTrue(query.contains("longitude=-97.34"));
        assertTrue(query.contains("start_date=2026-12-01"));
        assertTrue(query.contains("end_date=2026-12-01"));
        assertTrue(query.contains("timezone=America%2FChicago"));
        assertTrue(query.contains("timeformat=iso8601"));

        assertTrue(query.contains("temperature_2m_max"));
        assertTrue(query.contains("temperature_2m_min"));
        assertTrue(query.contains("precipitation_sum"));
        assertTrue(query.contains("wind_speed_10m_max"));
        assertTrue(query.contains("relative_humidity_2m_mean"));

        // Daily requests no longer need hourly humidity.
        assertFalse(query.contains("hourly="));

        assertEquals(1, results.size());

        DailyWeather weather = results.get(0);

        assertEquals(
                LocalDate.of(2026, 12, 1),
                weather.getDate()
        );

        assertEquals(
                20.0,
                weather.getMaxTemperatureC(),
                0.001
        );

        assertEquals(
                8.0,
                weather.getMinTemperatureC(),
                0.001
        );

        assertEquals(
                2.5,
                weather.getPrecipitationMm(),
                0.001
        );

        assertEquals(
                25.0,
                weather.getMaxWindSpeedKmh(),
                0.001
        );

        assertEquals(
                60.0,
                weather.getMeanRelativeHumidityPercent(),
                0.001
        );
    }

    @Test
    public void testHourlyWeatherFiltersExactInterval() {
        Instant start =
                Instant.parse("2026-12-04T06:00:00Z");

        Instant end =
                Instant.parse("2026-12-05T06:00:00Z");

        AtomicReference<URI> requestedUri =
                new AtomicReference<>();

        HttpTextClient fakeClient = uri -> {
            requestedUri.set(uri);

            return "{"
                    + "\"hourly\": {"
                    + "\"time\": ["
                    + start.minusSeconds(3600).getEpochSecond()
                    + "," + start.getEpochSecond()
                    + "," + start.plusSeconds(3600).getEpochSecond()
                    + "," + end.getEpochSecond()
                    + "],"
                    + "\"temperature_2m\": [1, 2, 3, 4],"
                    + "\"precipitation\": [0, 0.1, 0.2, 0.3],"
                    + "\"wind_speed_10m\": [10, 11, 12, 13],"
                    + "\"relative_humidity_2m\": [51, 52, 53, 54]"
                    + "}"
                    + "}";
        };

        List<HourlyWeather> results = createDao(fakeClient)
                .getHourlyWeather(wichita(), start, end);

        // The observation before start and the observation
        // at endExclusive should both be excluded.
        assertEquals(2, results.size());

        assertEquals(
                start,
                results.get(0).getTimestamp()
        );

        assertEquals(
                start.plusSeconds(3600),
                results.get(1).getTimestamp()
        );

        String query = requestedUri.get().getRawQuery();

        assertTrue(query.contains("start_date=2026-12-04"));
        assertTrue(query.contains("end_date=2026-12-04"));
        assertTrue(query.contains("timezone=America%2FChicago"));
        assertTrue(query.contains("timeformat=unixtime"));

        assertTrue(query.contains("temperature_2m"));
        assertTrue(query.contains("precipitation"));
        assertTrue(query.contains("wind_speed_10m"));
        assertTrue(query.contains("relative_humidity_2m"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidDailyDateRange() {
        HttpTextClient fakeClient = uri -> {
            fail("HTTP should not be called");
            return "";
        };

        createDao(fakeClient).getDailyWeather(
                wichita(),
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 1)
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidHourlyInterval() {
        HttpTextClient fakeClient = uri -> {
            fail("HTTP should not be called");
            return "";
        };

        Instant timestamp =
                Instant.parse("2026-12-05T06:00:00Z");

        createDao(fakeClient).getHourlyWeather(
                wichita(),
                timestamp,
                timestamp
        );
    }

    @Test
    public void testNetworkError() {
        HttpTextClient fakeClient = uri -> {
            throw new IOException("Connection failed");
        };

        OpenMeteoWeatherHistoryDataAccessObject dao = createDao(fakeClient);
        WeatherLocation location = wichita();
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 2);
        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> dao.getDailyWeather(location, start, end));
        assertTrue(exception.getCause() instanceof IOException);
    }
}
