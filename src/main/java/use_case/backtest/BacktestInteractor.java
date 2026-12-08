package use_case.backtest;

import entity.BacktestResult;
import entity.Condition;
import entity.PriceBar;
import entity.Strategy;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The backtest use case: user message -> strategy -> past prices -> results.
 */
public class BacktestInteractor implements BacktestInputBoundary {

    /** Days of data needed beyond the longest indicator: one to see a signal, one to trade on. */
    static final int EXTRA_DAYS_NEEDED = 2;
    /** Roughly how many trading days a futures market has in a year. */
    static final double TRADING_DAYS_PER_YEAR = 250.0;

    private final StrategyTranslator translator;
    private final PriceHistoryDataAccessInterface priceHistory;
    private final BacktestEngine engine;
    private final BacktestOutputBoundary presenter;

    public BacktestInteractor(StrategyTranslator translator,
                              PriceHistoryDataAccessInterface priceHistory,
                              BacktestEngine engine,
                              BacktestOutputBoundary presenter) {
        this.translator = translator;
        this.priceHistory = priceHistory;
        this.engine = engine;
        this.presenter = presenter;
    }

    @Override
    public void execute(BacktestInputData backtestInputData) {
        String message = backtestInputData.getMessage();
        if (message == null || message.isBlank()) {
            presenter.prepareFailView("Describe a strategy to test, for example: "
                    + "\"buy wheat when the 20-day average crosses above the 50-day, 5% stop loss\".");
            return;
        }

        // 1. Understand the strategy
        Strategy strategy;
        try {
            strategy = translator.translate(message.strip());
        } catch (TranslationException e) {
            presenter.prepareFailView(e.getMessage());
            return;
        }

        // 2. Get the price history
        int warmUpYears = (int) Math.ceil(longestPeriod(strategy) / TRADING_DAYS_PER_YEAR);
        List<PriceBar> prices;
        try {
            prices = priceHistory.getDailyPrices(strategy.getTicker(), strategy.getYears() + warmUpYears);
        } catch (IOException e) {
            presenter.prepareFailView("I couldn't load the price history for " + strategy.getTicker()
                    + ". Check your internet connection and try again.");
            return;
        }
        if (prices.isEmpty()) {
            presenter.prepareFailView("I couldn't find any price history for " + strategy.getTicker() + ".");
            return;
        }

        int daysNeeded = longestPeriod(strategy) + EXTRA_DAYS_NEEDED;
        if (prices.size() < daysNeeded) {
            presenter.prepareFailView("This strategy needs at least " + daysNeeded + " trading days of history, but only "
                    + prices.size() + " are available for " + strategy.getTicker()
                    + ". Try a longer period or shorter indicators.");
            return;
        }

        // 3. Run the backtest
        BacktestResult result;
        try {
            result = engine.run(strategy, prices);
        } catch (IllegalArgumentException e) {
            presenter.prepareFailView("I couldn't run this strategy: " + e.getMessage());
            return;
        }

        // 4. Report
        presenter.prepareSuccessView(toOutputData(strategy, result));
    }

    /** The most days any indicator in the strategy looks back, e.g. 50 for SMA(50). */
    static int longestPeriod(Strategy strategy) {
        int longest = 0;
        List<Condition> all = new ArrayList<>(strategy.getEntryConditions());
        all.addAll(strategy.getExitConditions());
        for (Condition condition : all) {
            longest = Math.max(longest, condition.getLeft().getPeriod());
            longest = Math.max(longest, condition.getRight().getPeriod());
        }
        return longest;
    }

    private static BacktestOutputData toOutputData(Strategy strategy, BacktestResult result) {
        BacktestOutputData.StrategySummary summary = new BacktestOutputData.StrategySummary(
                strategy.getTicker(),
                strategy.getYears(),
                describe(strategy.getEntryConditions()),
                describe(strategy.getExitConditions()),
                strategy.hasStopLoss() ? strategy.getStopLossPercent() : null,
                strategy.hasTakeProfit() ? strategy.getTakeProfitPercent() : null,
                strategy.getAssumptions());
        BacktestOutputData.Performance performance = new BacktestOutputData.Performance(
                result.getStartDate(),
                result.getEndDate(),
                result.getTotalReturnPercent(),
                result.getBuyAndHoldReturnPercent(),
                result.getMaxDrawdownPercent(),
                result.getNumberOfTrades(),
                result.getWinRatePercent());
        return new BacktestOutputData(summary, performance);
    }

    private static List<String> describe(List<Condition> conditions) {
        return conditions.stream()
                .map(Condition::toString)
                .collect(Collectors.toList());
    }
}
