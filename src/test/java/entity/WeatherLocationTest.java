package entity;

import org.junit.Test;

import static org.junit.Assert.*;

public class WeatherLocationTest {

    @Test
    public void testValidLocation() {
        WeatherLocation location = new WeatherLocation(
                "Wichita",
                "United States",
                37.69,
                -97.34,
                "America/Chicago"
        );

        assertEquals("Wichita", location.getName());
        assertEquals("United States", location.getCountry());
        assertEquals(37.69, location.getLatitude(), 0.001);
        assertEquals(-97.34, location.getLongitude(), 0.001);
        assertEquals(
                "America/Chicago",
                location.getTimeZone().getId()
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidLatitude() {
        new WeatherLocation(
                "Invalid",
                "United States",
                120.0,
                -97.34,
                "America/Chicago"
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidLongitude() {
        new WeatherLocation(
                "Invalid",
                "United States",
                37.69,
                -200.0,
                "America/Chicago"
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testBlankLocationName() {
        new WeatherLocation(
                "",
                "United States",
                37.69,
                -97.34,
                "America/Chicago"
        );
    }
}
