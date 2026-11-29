package data_access;

import org.junit.Test;

import java.net.http.HttpRequest;
import java.util.Map;

import static org.junit.Assert.*;

public class DatabentoHttpClientTest {

    @Test
    public void testBuildRequest() {
        DatabentoHttpClient client =
                new DatabentoHttpClient("test-key");

        HttpRequest request = client.buildRequest(
                "timeseries.get_range",
                Map.of("dataset", "GLBX.MDP3")
        );

        assertEquals("POST", request.method());
        assertEquals(
                "https://hist.databento.com/v0/timeseries.get_range",
                request.uri().toString()
        );
        assertTrue(request.headers()
                .firstValue("Authorization")
                .orElse("")
                .startsWith("Basic "));
    }

    @Test
    public void testFormEncoding() {
        String encoded = DatabentoHttpClient.encodeForm(
                Map.of("symbols", "ZC.v.0", "schema", "ohlcv-1d")
        );

        assertTrue(encoded.contains("symbols=ZC.v.0"));
        assertTrue(encoded.contains("schema=ohlcv-1d"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testMissingApiKey() {
        new DatabentoHttpClient("");
    }
}
