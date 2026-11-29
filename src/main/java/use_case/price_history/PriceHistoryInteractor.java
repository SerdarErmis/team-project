package use_case.price_history;

import entity.PriceBar;
import use_case.market_data.CommodityMarketDataAccessInterface;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public class PriceHistoryInteractor
        implements PriceHistoryInputBoundary {

    private final CommodityMarketDataAccessInterface dataAccess;
    private final PriceHistoryOutputBoundary presenter;

    public PriceHistoryInteractor(
            CommodityMarketDataAccessInterface dataAccess,
            PriceHistoryOutputBoundary presenter) {

        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void execute(PriceHistoryInputData inputData) {

        if (inputData == null) {
            presenter.prepareFailView("Missing price history request.");
            return;
        }

        String commodityId = inputData.getCommodityId();
        Instant start = inputData.getStartInclusive();
        Instant end = inputData.getEndExclusive();

        if (commodityId == null || commodityId.isBlank()) {
            presenter.prepareFailView("Please select a commodity.");
            return;
        }

        if (start == null || end == null
                || !start.isBefore(end)) {
            presenter.prepareFailView("Invalid date range.");
            return;
        }

        try {
            List<PriceBar> prices =
                    dataAccess.getPriceHistory(
                            commodityId, start, end);

            if (prices == null || prices.isEmpty()) {
                presenter.prepareFailView(
                        "No price data available for this period.");
                return;
            }

            PriceHistoryOutputData outputData =
                    new PriceHistoryOutputData(
                            commodityId, prices);

            presenter.prepareSuccessView(outputData);

        } catch (IllegalArgumentException
                 | IllegalStateException e) {

            presenter.prepareFailView(
                    "Unable to retrieve price history: "
                            + e.getMessage());
        }
    }
}
