package app;

import interface_adapter.load_commodity_quotes.CommodityQuoteRowState;
import interface_adapter.load_commodity_quotes.LoadCommodityQuotesController;
import interface_adapter.load_commodity_quotes.LoadCommodityQuotesPresenter;
import interface_adapter.load_commodity_quotes.LoadCommodityQuotesViewModel;
import javafx.application.Platform;
import use_case.load_commodity_quotes.LoadCommodityQuotesInteractor;
import use_case.market_data.CommodityMarketDataAccessInterface;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class CommodityQuotesRequestHandler implements AutoCloseable {

    private final CommodityMarketDataAccessInterface gateway;
    private final LoadCommodityQuotesViewModel sharedViewModel;
    private final Clock clock;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(task -> {
                Thread thread = new Thread(task, "commodity-quotes-worker");
                thread.setDaemon(true);
                return thread;
            });

    public CommodityQuotesRequestHandler(
            CommodityMarketDataAccessInterface gateway,
            LoadCommodityQuotesViewModel sharedViewModel,
            Clock clock) {

        this.gateway = Objects.requireNonNull(gateway);
        this.sharedViewModel = Objects.requireNonNull(sharedViewModel);
        this.clock = Objects.requireNonNull(clock);
    }

    public void load(List<String> commodityIds) {
        List<String> requestedIds = List.copyOf(commodityIds);

        Instant end = clock.instant()
                .minus(1, ChronoUnit.DAYS)
                .truncatedTo(ChronoUnit.DAYS);

        executor.execute(() -> {
            LoadCommodityQuotesViewModel resultModel =
                    new LoadCommodityQuotesViewModel();

            LoadCommodityQuotesPresenter presenter =
                    new LoadCommodityQuotesPresenter(resultModel);

            LoadCommodityQuotesInteractor interactor =
                    new LoadCommodityQuotesInteractor(gateway, presenter);

            LoadCommodityQuotesController controller =
                    new LoadCommodityQuotesController(interactor);

            try {
                controller.execute(requestedIds, end);
            } catch (RuntimeException exception) {
                publish(() ->
                        sharedViewModel.setError(
                                "Unable to load commodity quotes."
                        )
                );
                return;
            }

            List<CommodityQuoteRowState> rows =
                    resultModel.getRows();

            List<String> unavailable =
                    resultModel.getUnavailableIds();

            String error = resultModel.getErrorMessage();

            publish(() -> {
                if (!error.isEmpty()) {
                    sharedViewModel.setError(error);
                } else {
                    sharedViewModel.setRows(rows, unavailable);
                }
            });
        });
    }

    private void publish(Runnable update) {
        Platform.runLater(() -> {
            if (!executor.isShutdown()) {
                update.run();
            }
        });
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
