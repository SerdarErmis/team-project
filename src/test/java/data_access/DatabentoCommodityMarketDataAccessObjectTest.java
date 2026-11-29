package data_access;

import entity.PriceBar;
import org.junit.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class DatabentoCommodityMarketDataAccessObjectTest {

    private static class FakeHttpClient extends DatabentoHttpClient {

        String requestedMethod;
        Map<String, String> requestedParameters;

        FakeHttpClient() {
            super("test-key");
        }

        @Override
        public String post(String method, Map<String, String> parameters) {
            requestedMethod = method;
            requestedParameters = new HashMap<>(parameters);

            return "ts_event,open,high,low,close,volume\n"
                    + "2026-11-02T00:00:00Z,500,520,490,510,1000\n"
                    + "2026-11-03T00:00:00Z,510,530,500,525,1500\n";
        }
    }

    @Test
    public void testGetPriceHistory() {
        FakeHttpClient fakeClient = new FakeHttpClient();

        DatabentoCommodityMarketDataAccessObject dao =
                new DatabentoCommodityMarketDataAccessObject(
                        fakeClient, new DatabentoPriceParser());

        List<PriceBar> prices = dao.getPriceHistory(
                "ZW",
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-11-05T00:00:00Z")
        );

        assertEquals(2, prices.size());
        assertEquals(510.0, prices.get(0).getClose(), 0.001);
        assertEquals(525.0, prices.get(1).getClose(), 0.001);

        assertEquals("timeseries.get_range", fakeClient.requestedMethod);
        assertEquals("ZW.v.0",
                fakeClient.requestedParameters.get("symbols"));
        assertEquals("ohlcv-1d",
                fakeClient.requestedParameters.get("schema"));
        assertEquals("csv",
                fakeClient.requestedParameters.get("encoding"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testUnknownCommodity() {
        DatabentoCommodityMarketDataAccessObject dao =
                new DatabentoCommodityMarketDataAccessObject(
                        new FakeHttpClient(),
                        new DatabentoPriceParser());

        dao.getPriceHistory(
                "UNKNOWN",
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-11-05T00:00:00Z")
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidDateRange() {
        DatabentoCommodityMarketDataAccessObject dao =
                new DatabentoCommodityMarketDataAccessObject(
                        new FakeHttpClient(),
                        new DatabentoPriceParser());

        Instant date = Instant.parse("2026-11-01T00:00:00Z");

        dao.getPriceHistory("ZW", date, date);
    }
}
