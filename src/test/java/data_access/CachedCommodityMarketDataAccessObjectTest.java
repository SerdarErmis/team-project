package data_access;

import entity.PriceBar;
import org.junit.Test;
import use_case.market_data.CommodityMarketDataAccessInterface;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public class CachedCommodityMarketDataAccessObjectTest {

    private final Instant start =
            Instant.parse("2026-11-01T00:00:00Z");

    private final Instant end =
            Instant.parse("2026-11-08T00:00:00Z");

    @Test
    public void testRepeatedRequestUsesCache() {
        AtomicInteger requests = new AtomicInteger();

        CommodityMarketDataAccessInterface fake =
                (commodity, from, to) -> {
                    requests.incrementAndGet();
                    return List.of(
                            new PriceBar(start, 500, 520, 490, 510, 1000)
                    );
                };

        CachedCommodityMarketDataAccessObject cache =
                new CachedCommodityMarketDataAccessObject(fake);

        List<PriceBar> first =
                cache.getPriceHistory("ZW", start, end);

        List<PriceBar> second =
                cache.getPriceHistory("ZW", start, end);

        assertEquals(1, requests.get());
        assertEquals(1, first.size());
        assertEquals(first, second);
    }

    @Test
    public void testDifferentCommodityMakesNewRequest() {
        AtomicInteger requests = new AtomicInteger();

        CommodityMarketDataAccessInterface fake =
                (commodity, from, to) -> {
                    requests.incrementAndGet();
                    return List.of();
                };

        CachedCommodityMarketDataAccessObject cache =
                new CachedCommodityMarketDataAccessObject(fake);

        cache.getPriceHistory("ZW", start, end);
        cache.getPriceHistory("ZC", start, end);

        assertEquals(2, requests.get());
    }

    @Test
    public void testDifferentDateRangeMakesNewRequest() {
        AtomicInteger requests = new AtomicInteger();

        CommodityMarketDataAccessInterface fake =
                (commodity, from, to) -> {
                    requests.incrementAndGet();
                    return List.of();
                };

        CachedCommodityMarketDataAccessObject cache =
                new CachedCommodityMarketDataAccessObject(fake);

        cache.getPriceHistory("ZW", start, end);

        cache.getPriceHistory(
                "ZW",
                start,
                Instant.parse("2026-11-15T00:00:00Z")
        );

        assertEquals(2, requests.get());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidDateRange() {
        CommodityMarketDataAccessInterface fake =
                (commodity, from, to) -> List.of();

        CachedCommodityMarketDataAccessObject cache =
                new CachedCommodityMarketDataAccessObject(fake);

        cache.getPriceHistory("ZW", end, start);
    }
}
