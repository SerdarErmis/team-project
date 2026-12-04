package view;

import entity.CommodityCatalog;
import entity.CommodityDefinition;
import interface_adapter.load_commodity_quotes.LoadCommodityQuotesViewModel;
import javafx.application.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class CommodityQuotesViewBinder {
    private final PricesView prices;
    private final WatchlistView watchlist;
    private List<CommodityRow> allRows = List.of();
    private Set<String> savedTickers = Set.of();
    private String searchQuery = "";
    private boolean initialSelectionPending = true;
    private boolean quotesPending = true;

    public CommodityQuotesViewBinder(LoadCommodityQuotesViewModel viewModel, PricesView prices,
                                     WatchlistView watchlist) {
        this.prices = prices;
        this.watchlist = watchlist;
        viewModel.addPropertyChangeListener(event -> {
            if ("state".equals(event.getPropertyName())) {
                List<CommodityRow> rows = CommodityQuoteRowMapper.toRows(viewModel.getRows());
                String error = viewModel.getErrorMessage();
                Runnable update = () -> {
                    prices.setListPlaceholder(error.isEmpty() ? "No matching commodities" : error);
                    setInitialRows(rows);
                };
                if (Platform.isFxApplicationThread()) {
                    update.run();
                } else {
                    Platform.runLater(update);
                }
            }
        });
    }

    public void setInitialRows(List<CommodityRow> rows) {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("Commodity rows must be updated on the JavaFX thread.");
        }
        quotesPending = false;
        allRows = List.copyOf(rows);
        applyFilter();
        updateWatchlist();
    }

    public void setSearchQuery(String query) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> setSearchQuery(query));
            return;
        }
        searchQuery = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        applyFilter();
    }

    public void setSavedTickers(Set<String> tickers) {
        savedTickers = Set.copyOf(tickers);
        prices.setSavedTickers(savedTickers);
        updateWatchlist();
    }

    private void applyFilter() {
        List<CommodityRow> filtered = allRows.stream().filter(row -> row.matches(searchQuery))
                .collect(Collectors.toList());
        prices.setCommodities(filtered);
        if (initialSelectionPending && !filtered.isEmpty()) {
            initialSelectionPending = false;
            String initialTicker = filtered.stream().anyMatch(row -> row.ticker.equals("ZW=F"))
                    ? "ZW=F" : filtered.get(0).ticker;
            prices.selectCommodity(initialTicker);
        }
    }

    private void updateWatchlist() {
        Map<String, CommodityRow> quotes = allRows.stream()
                .collect(Collectors.toMap(row -> row.ticker, Function.identity()));
        List<CommodityRow> saved = new ArrayList<>();
        for (CommodityDefinition commodity : CommodityCatalog.getAll()) {
            String ticker = commodity.getId() + "=F";
            if (savedTickers.contains(ticker)) {
                CommodityRow row = quotes.get(ticker);
                if (row == null) {
                    String price = quotesPending ? "Loading..." : "Unavailable";
                    row = new CommodityRow(commodity.getName(), ticker, price, Double.NaN, new double[0]);
                }
                saved.add(row);
            }
        }
        watchlist.setCommodities(saved);
    }
}
