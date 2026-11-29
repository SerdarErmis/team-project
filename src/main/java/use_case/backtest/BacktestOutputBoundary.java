package use_case.backtest;

/**
 * Called by the interactor with the outcome. Implemented by BacktestPresenter.
 */
public interface BacktestOutputBoundary {
    void prepareSuccessView(BacktestOutputData outputData);

    /** @param errorMessage a sentence the bot can say to the user as-is */
    void prepareFailView(String errorMessage);
}
