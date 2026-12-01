package interface_adapter.load_commodity_quotes;

import entity.CommodityPriceSnapshot;
import use_case.load_commodity_quotes.LoadCommodityQuotesOutputBoundary;
import use_case.load_commodity_quotes.LoadCommodityQuotesOutputData;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class LoadCommodityQuotesPresenter
        implements LoadCommodityQuotesOutputBoundary {

    private final LoadCommodityQuotesViewModel viewModel;

    public LoadCommodityQuotesPresenter(
            LoadCommodityQuotesViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(
            LoadCommodityQuotesOutputData outputData) {

        List<CommodityQuoteRowState> rows = new ArrayList<>();

        for (CommodityPriceSnapshot snapshot :
                outputData.getSnapshots()) {

            String price = String.format(
                    Locale.US,
                    "%.2f",
                    snapshot.getLatestClose()
            );

            rows.add(new CommodityQuoteRowState(
                    snapshot.getCommodityId(),
                    price,
                    snapshot.getChangePercent(),
                    snapshot.getUpdatedAt(),
                    snapshot.getRecentCloses()
            ));
        }

        viewModel.setRows(
                rows,
                outputData.getUnavailableIds()
        );
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setError(errorMessage);
    }
}
