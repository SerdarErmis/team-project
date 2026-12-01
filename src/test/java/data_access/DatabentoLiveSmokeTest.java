package data_access;

import entity.PriceBar;
import org.junit.Test;
import org.junit.Assume;

import java.time.Instant;
import java.util.List;

import static org.junit.Assert.*;

public class DatabentoLiveSmokeTest {

    @Test
    public void testRealCornPriceHistory() {

        // Only run when explicitly enabled.
        Assume.assumeTrue(
                Boolean.getBoolean("runDatabentoSmoke")
        );

        String apiKey = System.getenv("DATABENTO_API_KEY");

        assertNotNull("Databento API key missing", apiKey);
        assertFalse("Databento API key empty", apiKey.isBlank());

        DatabentoHttpClient client =
                new DatabentoHttpClient(apiKey);

        DatabentoPriceParser parser =
                new DatabentoPriceParser();

        DatabentoCommodityMarketDataAccessObject dao =
                new DatabentoCommodityMarketDataAccessObject(
                        client, parser
                );

        List<PriceBar> bars = dao.getPriceHistory(
                "ZC",
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-11-08T00:00:00Z")
        );

        assertFalse("No price data returned", bars.isEmpty());

        for (PriceBar bar : bars) {
            System.out.println(
                    bar.getTimestamp()
                            + " | Open: " + bar.getOpen()
                            + " | Close: " + bar.getClose()
                            + " | Volume: " + bar.getVolume()
            );

            assertTrue(bar.getClose() > 0);
        }
    }
}
