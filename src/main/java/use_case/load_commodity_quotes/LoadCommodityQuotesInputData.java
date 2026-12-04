package use_case.load_commodity_quotes;

import java.time.Instant;
import java.util.List;

public class LoadCommodityQuotesInputData {

    private final List<String> commodityIds;
    private final Instant endExclusive;

    public LoadCommodityQuotesInputData(
            List<String> commodityIds,
            Instant endExclusive) {

        this.commodityIds = List.copyOf(commodityIds);
        this.endExclusive = endExclusive;
    }

    public List<String> getCommodityIds() {
        return commodityIds;
    }

    public Instant getEndExclusive() {
        return endExclusive;
    }
}
