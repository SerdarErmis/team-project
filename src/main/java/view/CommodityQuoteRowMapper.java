package view;

import interface_adapter.load_commodity_quotes.CommodityQuoteRowState;

import java.util.ArrayList;
import java.util.List;

public final class CommodityQuoteRowMapper {

    private CommodityQuoteRowMapper() {
    }

    public static List<WatchlistView.CommodityRow> toRows(
            List<CommodityQuoteRowState> states) {

        List<WatchlistView.CommodityRow> rows = new ArrayList<>();

        for (CommodityQuoteRowState state : states) {

            String name;
            String displayTicker;

            switch (state.getCommodityId()) {
                case "ZW":
                    name = "Wheat";
                    displayTicker = "ZW=F";
                    break;
                case "ZC":
                    name = "Corn";
                    displayTicker = "ZC=F";
                    break;
                case "ZS":
                    name = "Soybeans";
                    displayTicker = "ZS=F";
                    break;
                default:
                    continue;
            }

            double[] trend = state.getTrend().stream()
                    .mapToDouble(Double::doubleValue)
                    .toArray();

            rows.add(new WatchlistView.CommodityRow(
                    name,
                    displayTicker,
                    state.getFormattedPrice(),
                    state.getChangePercent(),
                    trend
            ));
        }

        return List.copyOf(rows);
    }
}
