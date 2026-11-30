package data_access;

import entity.PriceBar;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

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

        addSeries(dao, "ZW", 500, today);
        addSeries(dao, "ZC", 420, today);
        addSeries(dao, "ZS", 1000, today);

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
                            1000 + index * 100
                    )
            );
        }
    }
}
