package view;

import interface_adapter.load_commodity_quotes.CommodityQuoteRowState;

import java.util.ArrayList;
import java.util.List;

import entity.CommodityCatalog;
import entity.CommodityDefinition;

public final class CommodityQuoteRowMapper {

    private CommodityQuoteRowMapper() {
    }

    public static List<WatchlistView.CommodityRow> toRows(
            List<CommodityQuoteRowState> states) {

        List<WatchlistView.CommodityRow> rows = new ArrayList<>();

        for (CommodityQuoteRowState state : states) {

            CommodityDefinition definition =
                    CommodityCatalog.findById(state.getCommodityId())
                            .orElse(null);

            if (definition == null) {
                continue;
            }

            String name = definition.getName();
            String displayTicker = definition.getId() + "=F";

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
