package use_case.price_history;

public interface PriceHistoryOutputBoundary {

    void prepareSuccessView(PriceHistoryOutputData outputData);

    void prepareFailView(String errorMessage);
}
