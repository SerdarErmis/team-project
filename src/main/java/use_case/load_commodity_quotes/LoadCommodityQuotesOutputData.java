package use_case.load_commodity_quotes;

import entity.CommodityPriceSnapshot;
import java.util.List;

public class LoadCommodityQuotesOutputData {

    private final List<CommodityPriceSnapshot> snapshots;
    private final List<String> unavailableIds;

    public LoadCommodityQuotesOutputData(
            List<CommodityPriceSnapshot> snapshots,
            List<String> unavailableIds) {

        this.snapshots = List.copyOf(snapshots);
        this.unavailableIds = List.copyOf(unavailableIds);
    }

    public List<CommodityPriceSnapshot> getSnapshots() {
        return snapshots;
    }

    public List<String> getUnavailableIds() {
        return unavailableIds;
    }
}
