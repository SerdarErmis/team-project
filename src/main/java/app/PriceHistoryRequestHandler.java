package app;

import entity.PriceBar;
import interface_adapter.price_history.PriceHistoryController;
import interface_adapter.price_history.PriceHistoryPresenter;
import interface_adapter.price_history.PriceHistoryViewModel;
import javafx.application.Platform;
import use_case.market_data.CommodityMarketDataAccessInterface;
import use_case.price_history.PriceHistoryInteractor;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

import entity.CommodityCatalog;
import entity.CommodityDefinition;
import java.util.Locale;

public final class PriceHistoryRequestHandler implements AutoCloseable {

    private final CommodityMarketDataAccessInterface gateway;
    private final PriceHistoryViewModel sharedViewModel;
    private final Clock clock;
    private final AtomicLong latestRequest = new AtomicLong();

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(task -> {
                Thread thread = new Thread(task, "price-history-worker");
                thread.setDaemon(true);
                return thread;
            });

    public PriceHistoryRequestHandler(
            CommodityMarketDataAccessInterface gateway,
            PriceHistoryViewModel sharedViewModel,
            Clock clock) {

        this.gateway = Objects.requireNonNull(gateway);
        this.sharedViewModel = Objects.requireNonNull(sharedViewModel);
        this.clock = Objects.requireNonNull(clock);
    }

    public void request(String displayTicker, String range) {
        long requestId = latestRequest.incrementAndGet();

        sharedViewModel.setLoading(displayTicker);

        String commodityId = normalizeTicker(displayTicker);

        if (commodityId == null) {
            publishError(requestId, "Unsupported commodity.");
            return;
        }

        if ("1d".equals(range)) {
            publishError(requestId,
                    "Intraday prices are not available yet.");
            return;
        }

        Instant end = clock.instant()
                .minus(1, ChronoUnit.DAYS)
                .truncatedTo(ChronoUnit.DAYS);

        Instant start;

        switch (range) {
            case "1w":
                start = end.minus(7, ChronoUnit.DAYS);
                break;
            case "1m":
                start = end.minus(30, ChronoUnit.DAYS);
                break;
            case "1y":
                start = end.minus(365, ChronoUnit.DAYS);
                break;
            default:
                publishError(requestId, "Unsupported date range.");
                return;
        }

        executor.execute(() -> {
            if (requestId != latestRequest.get()) {
                return;
            }

            // Each request has its own result holder.
            PriceHistoryViewModel result = new PriceHistoryViewModel();

            PriceHistoryPresenter presenter =
                    new PriceHistoryPresenter(result);

            PriceHistoryInteractor interactor =
                    new PriceHistoryInteractor(gateway, presenter);

            PriceHistoryController controller =
                    new PriceHistoryController(interactor);

            controller.execute(commodityId, start, end);

            List<PriceBar> bars = result.getPriceBars();
            String error = result.getErrorMessage();

            Platform.runLater(() -> {
                if (requestId != latestRequest.get()) {
                    return;
                }

                if (!error.isEmpty()) {
                    sharedViewModel.setError(error);
                } else {
                    sharedViewModel.setHistory(commodityId, bars);
                }
            });
        });
    }

    private void publishError(long requestId, String message) {
        Platform.runLater(() -> {
            if (requestId == latestRequest.get()) {
                sharedViewModel.setError(message);
            }
        });
    }

    private static String normalizeTicker(String ticker) {
        if (ticker == null || ticker.isBlank()) {
            return null;
        }

        String normalized = ticker.strip()
                .toUpperCase(Locale.ROOT);

        // Convert AgriBerg display tickers to internal IDs.
        if (normalized.endsWith("=F")) {
            normalized = normalized.substring(
                    0, normalized.length() - 2
            );
        }

        return CommodityCatalog.findById(normalized)
                .map(CommodityDefinition::getId)
                .orElse(null);
    }

    @Override
    public void close() {
        latestRequest.incrementAndGet();
        executor.shutdownNow();
    }
}
