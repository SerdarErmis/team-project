package data_access;

import entity.PriceBar;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import entity.CommodityCatalog;
import entity.CommodityDefinition;
import java.util.Map;

public final class DemoCommodityMarketData {

    private DemoCommodityMarketData() {
    }

    public static InMemoryCommodityMarketDataAccessObject create(
            Clock clock) {

        Objects.requireNonNull(clock);

        InMemoryCommodityMarketDataAccessObject dao =
                new InMemoryCommodityMarketDataAccessObject();

        Instant today = clock.instant()
                .truncatedTo(ChronoUnit.DAYS);

        Map<String, Double> demoBasePrices = Map.of(
                "ZW", 500.0,
                "ZC", 420.0,
                "ZS", 1000.0,
                "ZO", 340.0,
                "ZR", 13.0,
                "KE", 580.0,
                "ZM", 310.0,
                "ZL", 45.0
        );

        for (CommodityDefinition commodity : CommodityCatalog.getAll()) {
            addSeries(
                    dao,
                    commodity.getId(),
                    demoBasePrices.get(commodity.getId()),
                    today
            );
        }

        return dao;
    }

    private static void addSeries(
            InMemoryCommodityMarketDataAccessObject dao,
            String commodityId,
            double basePrice,
            Instant today) {

        for (int daysAgo = 45; daysAgo >= 1; daysAgo--) {
            int index = 45 - daysAgo;

            double open = basePrice
                    + index * 0.5
                    + Math.sin(index * 0.6) * 5;

            double close = open + Math.cos(index * 0.7) * 3;
            double high = Math.max(open, close) + 2;
            double low = Math.min(open, close) - 2;

            Instant timestamp =
                    today.minus(daysAgo, ChronoUnit.DAYS);

            dao.addPriceBar(
                    commodityId,
                    new PriceBar(
                            timestamp,
                            open,
                            high,
                            low,
                            close,
                            1000L + index * 100L
                    )
            );
        }
    }
}
