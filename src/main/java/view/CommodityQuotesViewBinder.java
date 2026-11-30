package view;

import interface_adapter.load_commodity_quotes.LoadCommodityQuotesViewModel;
import javafx.application.Platform;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public final class CommodityQuotesViewBinder {

    private final WatchlistView watchlistView;

    private List<WatchlistView.CommodityRow> allRows = List.of();
    private String searchQuery = "";
    private boolean initialSelectionPending = true;

    public CommodityQuotesViewBinder(
            LoadCommodityQuotesViewModel viewModel,
            WatchlistView watchlistView) {

        Objects.requireNonNull(viewModel);
        this.watchlistView = Objects.requireNonNull(watchlistView);

        viewModel.addPropertyChangeListener(event -> {

            if (!"state".equals(event.getPropertyName())) {
                return;
            }

            List<WatchlistView.CommodityRow> updatedRows =
                    CommodityQuoteRowMapper.toRows(
                            viewModel.getRows()
                    );

            String errorMessage = viewModel.getErrorMessage();

            Runnable update = () -> {
                allRows = updatedRows;

                if (!errorMessage.isEmpty()) {
                    watchlistView.setListPlaceholder(errorMessage);
                } else {
                    watchlistView.setListPlaceholder(
                            "No matching commodities"
                    );
                }

                applyFilter();
            };

            if (Platform.isFxApplicationThread()) {
                update.run();
            } else {
                Platform.runLater(update);
            }
        });
    }

    public void setSearchQuery(String query) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> setSearchQuery(query));
            return;
        }

        searchQuery = query == null
                ? ""
                : query.trim().toLowerCase(Locale.ROOT);

        applyFilter();
    }

    private void applyFilter() {
        List<WatchlistView.CommodityRow> filtered =
                allRows.stream()
                        .filter(row ->
                                row.name.toLowerCase(Locale.ROOT)
                                        .contains(searchQuery)
                                        || row.ticker.toLowerCase(Locale.ROOT)
                                        .contains(searchQuery))
                        .collect(Collectors.toList());

        watchlistView.setCommodities(filtered);

        // Automatically select a commodity after the first load.
        if (initialSelectionPending && !filtered.isEmpty()) {
            String initialTicker = filtered.stream()
                    .anyMatch(row -> row.ticker.equals("ZW=F"))
                    ? "ZW=F"
                    : filtered.get(0).ticker;

            initialSelectionPending = false;
            watchlistView.selectCommodity(initialTicker);
        }
    }

    public void setInitialRows(
            List<WatchlistView.CommodityRow> rows) {

        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException(
                    "Commodity rows must be updated on the JavaFX thread."
            );
        }

        allRows = List.copyOf(rows);
        applyFilter();
    }
}
