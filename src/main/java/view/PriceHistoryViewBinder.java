package view;

import interface_adapter.price_history.PriceHistoryViewModel;
import javafx.application.Platform;

import java.util.List;
import java.util.Objects;

public class PriceHistoryViewBinder {

    public PriceHistoryViewBinder(
            PriceHistoryViewModel viewModel,
            WatchlistView watchlistView) {

        Objects.requireNonNull(viewModel);
        Objects.requireNonNull(watchlistView);

        viewModel.addPropertyChangeListener(event -> {

            if (!"state".equals(event.getPropertyName())) {
                return;
            }

            // Capture the state when the notification arrives.
            List<entity.PriceBar> bars = viewModel.getPriceBars();
            String error = viewModel.getErrorMessage();
            boolean loading = viewModel.isLoading();

            Runnable updateChart = () -> {
                if (loading) {
                    watchlistView.setPriceHistoryMessage("Loading prices...");
                    watchlistView.setPriceHistory(List.of());

                } else if (!error.isEmpty()) {
                    watchlistView.setPriceHistoryMessage(error);
                    watchlistView.setPriceHistory(List.of());

                } else {
                    watchlistView.setPriceHistoryMessage("Select a commodity");
                    watchlistView.setPriceHistory(
                            PriceHistoryCandleMapper.toCandles(bars)
                    );
                }
            };

            if (Platform.isFxApplicationThread()) {
                updateChart.run();
            } else {
                Platform.runLater(updateChart);
            }
        });
    }
}
