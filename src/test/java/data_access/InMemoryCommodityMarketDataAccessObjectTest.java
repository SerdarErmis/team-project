package data_access;

import entity.PriceBar;
import org.junit.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.Assert.*;

public class InMemoryCommodityMarketDataAccessObjectTest {

    @Test
    public void testGetPriceHistory() {
        InMemoryCommodityMarketDataAccessObject dao =
                new InMemoryCommodityMarketDataAccessObject();

        Instant day1 = Instant.parse("2026-11-20T00:00:00Z");
        Instant day2 = Instant.parse("2026-11-21T00:00:00Z");

        PriceBar bar1 = new PriceBar(day1, 500, 520, 490, 510, 1000);
        PriceBar bar2 = new PriceBar(day2, 510, 530, 500, 525, 1500);

        dao.addPriceBar("ZW", bar2);
        dao.addPriceBar("ZW", bar1);

        List<PriceBar> result = dao.getPriceHistory(
                "ZW",
                day1,
                Instant.parse("2026-11-22T00:00:00Z")
        );

        assertEquals(2, result.size());
        assertEquals(day1, result.get(0).getTimestamp());
        assertEquals(day2, result.get(1).getTimestamp());
    }

    @Test
    public void testUnknownCommodity() {
        InMemoryCommodityMarketDataAccessObject dao =
                new InMemoryCommodityMarketDataAccessObject();

        List<PriceBar> result = dao.getPriceHistory(
                "UNKNOWN",
                Instant.parse("2026-11-20T00:00:00Z"),
                Instant.parse("2026-11-22T00:00:00Z")
        );

        assertTrue(result.isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidDateRange() {
        InMemoryCommodityMarketDataAccessObject dao =
                new InMemoryCommodityMarketDataAccessObject();

        Instant date = Instant.parse("2026-11-20T00:00:00Z");

        dao.getPriceHistory("ZW", date, date);
    }
}
