package data_access;

import com.google.gson.JsonParseException;
import entity.DailyWeather;
import entity.HourlyWeather;
import org.junit.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.Assert.*;

public class OpenMeteoWeatherHistoryParserTest {

    private final OpenMeteoWeatherHistoryParser parser =
            new OpenMeteoWeatherHistoryParser();

    @Test
    public void testParseDailyWeather() {
        String json = "{"
                + "\"daily\": {"
                + "\"time\": [\"2026-12-01\", \"2026-12-02\"],"
                + "\"temperature_2m_max\": [20.0, 22.0],"
                + "\"temperature_2m_min\": [8.0, 10.0],"
                + "\"precipitation_sum\": [2.5, 0.0],"
                + "\"wind_speed_10m_max\": [25.0, 30.0],"
                + "\"relative_humidity_2m_mean\": [55.0, 75.0]"
                + "}"
                + "}";

        List<DailyWeather> results = parser.parseDaily(json);

        assertEquals(2, results.size());

        DailyWeather first = results.get(0);

        assertEquals(
                LocalDate.of(2026, 12, 1),
                first.getDate());
        assertEquals(20.0,
                first.getMaxTemperatureC(), 0.001);
        assertEquals(8.0,
                first.getMinTemperatureC(), 0.001);
        assertEquals(2.5,
                first.getPrecipitationMm(), 0.001);
        assertEquals(25.0,
                first.getMaxWindSpeedKmh(), 0.001);
        assertEquals(55.0,
                first.getMeanRelativeHumidityPercent(), 0.001);

        assertEquals(75.0,
                results.get(1).getMeanRelativeHumidityPercent(),
                0.001);
    }

    @Test
    public void testParseHourlyWeather() {
        String json = "{"
                + "\"hourly\": {"
                + "\"time\": [0, 3600],"
                + "\"temperature_2m\": [12.0, 14.0],"
                + "\"precipitation\": [0.0, 1.5],"
                + "\"wind_speed_10m\": [10.0, 15.0],"
                + "\"relative_humidity_2m\": [60.0, 70.0]"
                + "}"
                + "}";

        List<HourlyWeather> results = parser.parseHourly(json);

        assertEquals(2, results.size());
        assertEquals(
                Instant.EPOCH,
                results.get(0).getTimestamp());
        assertEquals(
                Instant.ofEpochSecond(3600),
                results.get(1).getTimestamp());
        assertEquals(14.0,
                results.get(1).getTemperatureC(), 0.001);
        assertEquals(1.5,
                results.get(1).getPrecipitationMm(), 0.001);
        assertEquals(15.0,
                results.get(1).getWindSpeedKmh(), 0.001);
        assertEquals(70.0,
                results.get(1).getRelativeHumidityPercent(),
                0.001);
    }

    @Test
    public void testMissingObservationIsSkipped() {
        String json = "{"
                + "\"hourly\": {"
                + "\"time\": [0, 3600],"
                + "\"temperature_2m\": [12.0, null],"
                + "\"precipitation\": [0.0, 1.5],"
                + "\"wind_speed_10m\": [10.0, 15.0],"
                + "\"relative_humidity_2m\": [60.0, 70.0]"
                + "}"
                + "}";

        List<HourlyWeather> results = parser.parseHourly(json);

        assertEquals(1, results.size());
        assertEquals(
                Instant.EPOCH,
                results.get(0).getTimestamp());
    }

    @Test(expected = JsonParseException.class)
    public void testApiError() {
        parser.parseDaily(
                "{\"error\":true,\"reason\":\"Invalid request\"}");
    }

    @Test(expected = JsonParseException.class)
    public void testMismatchedArrayLengths() {
        String json = "{"
                + "\"hourly\": {"
                + "\"time\": [0, 3600],"
                + "\"temperature_2m\": [12.0],"
                + "\"precipitation\": [0.0, 1.5],"
                + "\"wind_speed_10m\": [10.0, 15.0],"
                + "\"relative_humidity_2m\": [60.0, 70.0]"
                + "}"
                + "}";

        parser.parseHourly(json);
    }
}
