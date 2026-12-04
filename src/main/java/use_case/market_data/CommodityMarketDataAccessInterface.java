package use_case.market_data;

import entity.PriceBar;
import java.time.Instant;
import java.util.List;

public interface CommodityMarketDataAccessInterface {

    List<PriceBar> getPriceHistory(
            String commodityId,
            Instant startInclusive,
            Instant endExclusive
    );
}
