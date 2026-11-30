package interface_adapter.load_commodity_quotes;

import java.time.Instant;
import java.util.List;

public final class CommodityQuoteRowState {

    private final String commodityId;
    private final String formattedPrice;
    private final double changePercent;
    private final Instant updatedAt;
    private final List<Double> trend;

    public CommodityQuoteRowState(
            String commodityId,
            String formattedPrice,
            double changePercent,
            Instant updatedAt,
            List<Double> trend) {

        this.commodityId = commodityId;
        this.formattedPrice = formattedPrice;
        this.changePercent = changePercent;
        this.updatedAt = updatedAt;
        this.trend = List.copyOf(trend);
    }

    public String getCommodityId() {
        return commodityId;
    }

    public String getFormattedPrice() {
        return formattedPrice;
    }

    public double getChangePercent() {
        return changePercent;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<Double> getTrend() {
        return trend;
    }
}
