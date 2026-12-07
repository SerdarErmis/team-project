package data_access;

import entity.WeatherLocation;
import org.junit.Test;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class OpenMeteoGeocodingDataAccessObjectTest {

    private final OpenMeteoGeocodingParser parser =
            new OpenMeteoGeocodingParser();

    @Test
    public void testSuccessfulSearchAndUrlEncoding() {
        AtomicReference<URI> requestedUri =
                new AtomicReference<>();

        HttpTextClient fakeClient = uri -> {
            requestedUri.set(uri);

            return "{"
                    + "\"results\": [{"
                    + "\"name\": \"New York\","
                    + "\"country\": \"United States\","
                    + "\"latitude\": 40.71,"
                    + "\"longitude\": -74.01,"
                    + "\"timezone\": \"America/New_York\""
                    + "}]"
                    + "}";
        };

        OpenMeteoGeocodingDataAccessObject dao =
                new OpenMeteoGeocodingDataAccessObject(
                        fakeClient, parser);

        List<WeatherLocation> results =
                dao.searchLocations("  New York  ");

        assertNotNull(requestedUri.get());

        assertEquals(
                "geocoding-api.open-meteo.com",
                requestedUri.get().getHost()
        );

        assertEquals(
                "/v1/search",
                requestedUri.get().getPath()
        );

        assertTrue(
                requestedUri.get().getRawQuery()
                        .contains("name=New+York")
        );

        assertTrue(
                requestedUri.get().getRawQuery()
                        .contains("count=10")
        );

        assertEquals(1, results.size());
        assertEquals("New York", results.get(0).getName());
        assertEquals(
                "United States",
                results.get(0).getCountry()
        );
    }

    @Test
    public void testShortQuerySkipsHttpRequest() {
        HttpTextClient fakeClient = uri -> {
            fail("HTTP client should not be called");
            return "";
        };

        OpenMeteoGeocodingDataAccessObject dao =
                new OpenMeteoGeocodingDataAccessObject(
                        fakeClient, parser);

        List<WeatherLocation> results =
                dao.searchLocations("A");

        assertTrue(results.isEmpty());
    }

    @Test
    public void testNoSearchResults() {
        HttpTextClient fakeClient = uri -> "{}";

        OpenMeteoGeocodingDataAccessObject dao =
                new OpenMeteoGeocodingDataAccessObject(
                        fakeClient, parser);

        List<WeatherLocation> results =
                dao.searchLocations("Atlantis");

        assertTrue(results.isEmpty());
    }

    @Test
    public void testNetworkError() {
        HttpTextClient fakeClient = uri -> {
            throw new IOException("Connection failed");
        };

        OpenMeteoGeocodingDataAccessObject dao =
                new OpenMeteoGeocodingDataAccessObject(
                        fakeClient, parser);

        try {
            dao.searchLocations("Wichita");
            fail("Expected an IllegalStateException");

        } catch (IllegalStateException exception) {
            assertTrue(
                    exception.getCause() instanceof IOException
            );
        }
    }
}
