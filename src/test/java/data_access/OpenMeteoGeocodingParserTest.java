package data_access;

import com.google.gson.JsonParseException;
import entity.WeatherLocation;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class OpenMeteoGeocodingParserTest {

    private final OpenMeteoGeocodingParser parser =
            new OpenMeteoGeocodingParser();

    @Test
    public void testParseMultipleLocations() {
        String json = "{\n" +
                      "  \"results\": [\n" +
                      "    {\n" +
                      "      \"name\": \"London\",\n" +
                      "      \"country\": \"United Kingdom\",\n" +
                      "      \"latitude\": 51.51,\n" +
                      "      \"longitude\": -0.13,\n" +
                      "      \"timezone\": \"Europe/London\"\n" +
                      "    },\n" +
                      "    {\n" +
                      "      \"name\": \"London\",\n" +
                      "      \"country\": \"Canada\",\n" +
                      "      \"latitude\": 42.98,\n" +
                      "      \"longitude\": -81.25,\n" +
                      "      \"timezone\": \"America/Toronto\"\n" +
                      "    }\n" +
                      "  ]\n" +
                      "}\n";

        List<WeatherLocation> locations = parser.parse(json);

        assertEquals(2, locations.size());

        WeatherLocation first = locations.get(0);
        assertEquals("London", first.getName());
        assertEquals("United Kingdom", first.getCountry());
        assertEquals(51.51, first.getLatitude(), 0.001);
        assertEquals(-0.13, first.getLongitude(), 0.001);
        assertEquals("Europe/London",
                first.getTimeZone().getId());

        WeatherLocation second = locations.get(1);
        assertEquals("London", second.getName());
        assertEquals("Canada", second.getCountry());
        assertEquals("America/Toronto",
                second.getTimeZone().getId());
    }

    @Test
    public void testNoSearchResults() {
        String json = "{}";

        List<WeatherLocation> locations = parser.parse(json);

        assertTrue(locations.isEmpty());
    }

    @Test(expected = JsonParseException.class)
    public void testApiError() {
        String json = "{\n" +
                      "  \"error\": true,\n" +
                      "  \"reason\": \"Invalid request\"\n" +
                      "}\n";

        parser.parse(json);
    }
}
