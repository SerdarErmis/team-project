package use_case.price_history;

import java.time.Instant;

public class PriceHistoryInputData {

    private final String commodityId;
    private final Instant startInclusive;
    private final Instant endExclusive;

    public PriceHistoryInputData(
            String commodityId,
            Instant startInclusive,
            Instant endExclusive) {

        this.commodityId = commodityId;
        this.startInclusive = startInclusive;
        this.endExclusive = endExclusive;
    }

    public String getCommodityId() {
        return commodityId;
    }

    public Instant getStartInclusive() {
        return startInclusive;
    }

    public Instant getEndExclusive() {
        return endExclusive;
    }
}
