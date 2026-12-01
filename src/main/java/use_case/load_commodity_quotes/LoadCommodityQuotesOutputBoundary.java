package use_case.load_commodity_quotes;

public interface LoadCommodityQuotesOutputBoundary {

    void prepareSuccessView(LoadCommodityQuotesOutputData outputData);

    void prepareFailView(String errorMessage);
}
