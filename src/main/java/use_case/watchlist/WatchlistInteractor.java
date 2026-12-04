package use_case.watchlist;

import entity.Commodity;

import java.util.Objects;
import java.util.Optional;

public class WatchlistInteractor implements WatchlistInputBoundary {

    private final WatchlistCommodityDataAccessInterface commodityDAO;
    private final WatchlistOutputBoundary presenter;

    public WatchlistInteractor(
            WatchlistCommodityDataAccessInterface commodityDAO,
            WatchlistOutputBoundary presenter) {

        this.commodityDAO = Objects.requireNonNull(commodityDAO);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void execute(WatchlistInputData input) {

        String ticker = input == null ? null : input.getTicker();

        if (ticker == null || ticker.isBlank()) {
            presenter.prepareFailView(ticker, "No ticker provided.");
            return;
        }

        String normalizedTicker = ticker.strip();

        Optional<Commodity> maybeCommodity =
                commodityDAO.getCommodity(normalizedTicker);

        if (maybeCommodity.isEmpty()) {
            presenter.prepareFailView(
                    normalizedTicker,
                    "No commodity exists with ticker " + normalizedTicker
            );
            return;
        }

        Commodity commodity = maybeCommodity.get();

        WatchlistOutputData outputData = new WatchlistOutputData(
                commodity.getTicker(),
                commodity.getPrice(),
                commodity.getCurrency()
        );

        presenter.prepareSuccessView(outputData);
    }
}
