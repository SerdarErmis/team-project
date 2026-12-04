
package data_access;

import entity.PriceBar;
import use_case.market_data.CommodityMarketDataAccessInterface;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class InMemoryCommodityMarketDataAccessObject
        implements CommodityMarketDataAccessInterface {

    private final Map<String, List<PriceBar>> priceData = new HashMap<>();

    public void addPriceBar(String commodityId, PriceBar bar) {
        Objects.requireNonNull(commodityId);
        Objects.requireNonNull(bar);

        priceData.computeIfAbsent(
                commodityId, key -> new ArrayList<>()
        ).add(bar);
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

        return priceData.getOrDefault(
                        commodityId, Collections.emptyList()
                ).stream()
                .filter(bar ->
                        !bar.getTimestamp().isBefore(startInclusive)
                                && bar.getTimestamp().isBefore(endExclusive))
                .sorted(Comparator.comparing(PriceBar::getTimestamp))
                .collect(Collectors.toList());
    }
}
