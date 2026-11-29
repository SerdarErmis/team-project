package data_access;

import entity.PriceBar;
import use_case.market_data.CommodityMarketDataAccessInterface;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class CachedCommodityMarketDataAccessObject
        implements CommodityMarketDataAccessInterface {

    private final CommodityMarketDataAccessInterface delegate;

    private final Map<CacheKey, List<PriceBar>> cache =
            new ConcurrentHashMap<>();

    public CachedCommodityMarketDataAccessObject(
            CommodityMarketDataAccessInterface delegate) {
        this.delegate = Objects.requireNonNull(delegate);
    }

    @Override
    public List<PriceBar> getPriceHistory(
            String commodityId,
            Instant startInclusive,
            Instant endExclusive) {

        Objects.requireNonNull(commodityId);
        Objects.requireNonNull(startInclusive);
        Objects.requireNonNull(endExclusive);

        if (!startInclusive.isBefore(endExclusive)) {
            throw new IllegalArgumentException("Invalid date range");
        }

        CacheKey key = new CacheKey(
                commodityId, startInclusive, endExclusive
        );

        return cache.computeIfAbsent(key, ignored ->
                List.copyOf(delegate.getPriceHistory(
                        commodityId,
                        startInclusive,
                        endExclusive
                ))
        );
    }

    private static class CacheKey {
        private final String commodityId;
        private final Instant start;
        private final Instant end;

        CacheKey(String commodityId, Instant start, Instant end) {
            this.commodityId = commodityId;
            this.start = start;
            this.end = end;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof CacheKey)) {
                return false;
            }

            CacheKey other = (CacheKey) obj;

            return commodityId.equals(other.commodityId)
                    && start.equals(other.start)
                    && end.equals(other.end);
        }

        @Override
        public int hashCode() {
            return Objects.hash(commodityId, start, end);
        }
    }
}
