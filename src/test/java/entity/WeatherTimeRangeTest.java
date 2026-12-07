package entity;

import org.junit.Test;

import static org.junit.Assert.*;

public class WeatherTimeRangeTest {

    @Test
    public void testRangeDurations() {
        assertEquals(1, WeatherTimeRange.ONE_DAY.getDays());
        assertEquals(7, WeatherTimeRange.ONE_WEEK.getDays());
        assertEquals(30, WeatherTimeRange.ONE_MONTH.getDays());
        assertEquals(365, WeatherTimeRange.ONE_YEAR.getDays());
    }

    @Test
    public void testHourlyResolution() {
        assertTrue(
                WeatherTimeRange.ONE_DAY.usesHourlyData());

        assertFalse(
                WeatherTimeRange.ONE_WEEK.usesHourlyData());

        assertFalse(
                WeatherTimeRange.ONE_MONTH.usesHourlyData());

        assertFalse(
                WeatherTimeRange.ONE_YEAR.usesHourlyData());
    }

    @Test
    public void testFromLabel() {
        assertEquals(
                WeatherTimeRange.ONE_DAY,
                WeatherTimeRange.fromLabel("1d"));

        assertEquals(
                WeatherTimeRange.ONE_WEEK,
                WeatherTimeRange.fromLabel("1w"));

        assertEquals(
                WeatherTimeRange.ONE_MONTH,
                WeatherTimeRange.fromLabel("1m"));

        assertEquals(
                WeatherTimeRange.ONE_YEAR,
                WeatherTimeRange.fromLabel("1y"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidLabel() {
        WeatherTimeRange.fromLabel("5y");
    }
}
