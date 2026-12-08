package use_case.load_commodity_quotes;

import entity.CommodityPriceSnapshot;
import entity.PriceBar;
import use_case.market_data.CommodityMarketDataAccessInterface;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class LoadCommodityQuotesInteractor
        implements LoadCommodityQuotesInputBoundary {

    private final CommodityMarketDataAccessInterface dataAccess;
    private final LoadCommodityQuotesOutputBoundary presenter;

    public LoadCommodityQuotesInteractor(
            CommodityMarketDataAccessInterface dataAccess,
            LoadCommodityQuotesOutputBoundary presenter) {

        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.presenter = Objects.requireNonNull(presenter);
    }

    @Override
    public void execute(LoadCommodityQuotesInputData inputData) {

        if (inputData == null
                || inputData.getCommodityIds().isEmpty()
                || inputData.getEndExclusive() == null) {
            presenter.prepareFailView("Invalid commodity request.");
            return;
        }

        Instant end = inputData.getEndExclusive();
        Instant start = end.minus(21, ChronoUnit.DAYS);

        List<CommodityPriceSnapshot> snapshots = new ArrayList<>();
        List<String> unavailable = new ArrayList<>();

        for (String commodityId :
                new LinkedHashSet<>(inputData.getCommodityIds())) {

            if (commodityId.isBlank()) {
                unavailable.add(commodityId);
                continue;
            }

            loadSnapshot(commodityId, start, end, snapshots, unavailable);
        }

        if (snapshots.isEmpty()) {
            presenter.prepareFailView(
                    "No commodity prices available.");
            return;
        }

        presenter.prepareSuccessView(
                new LoadCommodityQuotesOutputData(
                        snapshots, unavailable));
    }

    private void loadSnapshot(String commodityId, Instant start, Instant end,
                              List<CommodityPriceSnapshot> snapshots, List<String> unavailable) {
        try {
            List<PriceBar> prices = dataAccess.getPriceHistory(
                    commodityId, start, end);

            if (prices == null || prices.size() < 2) {
                unavailable.add(commodityId);
                return;
            }

            List<PriceBar> sorted = new ArrayList<>(prices);
            sorted.sort(Comparator.comparing(
                    PriceBar::getTimestamp));

            int count = sorted.size();

            PriceBar latest = sorted.get(count - 1);
            PriceBar previous = sorted.get(count - 2);

            List<Double> recentCloses = sorted
                    .subList(Math.max(0, count - 10), count)
                    .stream()
                    .map(PriceBar::getClose)
                    .collect(Collectors.toList());

            CommodityPriceSnapshot snapshot =
                    new CommodityPriceSnapshot(
                            commodityId,
                            latest.getClose(),
                            previous.getClose(),
                            latest.getTimestamp(),
                            recentCloses
                    );

            snapshots.add(snapshot);

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {
            unavailable.add(commodityId);
        }
    }
}
