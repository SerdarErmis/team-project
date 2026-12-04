package view;

import interface_adapter.price_history.PriceHistoryViewModel;
import javafx.application.Platform;

import java.util.List;
import java.util.Objects;

public class PriceHistoryViewBinder {

    public PriceHistoryViewBinder(
            PriceHistoryViewModel viewModel,
            PricesView pricesView) {

        Objects.requireNonNull(viewModel);
        Objects.requireNonNull(pricesView);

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
                    pricesView.setPriceHistoryMessage("Loading prices...");
                    pricesView.setPriceHistory(List.of());

                } else if (!error.isEmpty()) {
                    pricesView.setPriceHistoryMessage(error);
                    pricesView.setPriceHistory(List.of());

                } else {
                    pricesView.setPriceHistoryMessage("Select a commodity");
                    pricesView.setPriceHistory(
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
