package use_case.price_history;

import entity.PriceBar;
import java.util.List;

public class PriceHistoryOutputData {

    private final String commodityId;
    private final List<PriceBar> priceBars;

    public PriceHistoryOutputData(
            String commodityId,
            List<PriceBar> priceBars) {

        this.commodityId = commodityId;
        this.priceBars = List.copyOf(priceBars);
    }

    public String getCommodityId() {
        return commodityId;
    }

    public List<PriceBar> getPriceBars() {
        return priceBars;
    }
}
