package interface_adapter.price_history;

import use_case.price_history.PriceHistoryOutputBoundary;
import use_case.price_history.PriceHistoryOutputData;

import java.util.Objects;

public class PriceHistoryPresenter
        implements PriceHistoryOutputBoundary {

    private final PriceHistoryViewModel viewModel;

    public PriceHistoryPresenter(
            PriceHistoryViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void prepareSuccessView(
            PriceHistoryOutputData outputData) {

        viewModel.setHistory(
                outputData.getCommodityId(),
                outputData.getPriceBars()
        );
    }

    @Override
    public void prepareFailView(String errorMessage) {
        viewModel.setError(errorMessage);
    }
}
