package view;

import java.util.Locale;

public final class CommodityRow {
    public final String name;
    public final String ticker;
    public final String price;
    public final double changePercent;
    public final double[] trend;

    public CommodityRow(String name, String ticker,
                        String price, double changePercent,
                        double[] trend) {
        this.name = name;
        this.ticker = ticker;
        this.price = price;
        this.changePercent = changePercent;
        this.trend = trend.clone();
    }

    boolean matches(String query) {
        return name.toLowerCase(Locale.ROOT).contains(query) || ticker.toLowerCase(Locale.ROOT).contains(query);
    }
}
