package interface_adapter.load_commodity_quotes;

import use_case.load_commodity_quotes.LoadCommodityQuotesInputBoundary;
import use_case.load_commodity_quotes.LoadCommodityQuotesInputData;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public class LoadCommodityQuotesController {

    private final LoadCommodityQuotesInputBoundary interactor;

    public LoadCommodityQuotesController(
            LoadCommodityQuotesInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    public void execute(
            List<String> commodityIds,
            Instant endExclusive) {

        interactor.execute(
                new LoadCommodityQuotesInputData(
                        commodityIds, endExclusive
                )
        );
    }
}
