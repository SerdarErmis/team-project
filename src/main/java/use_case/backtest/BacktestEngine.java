package use_case.backtest;

import entity.BacktestResult;
import entity.PriceBar;
import entity.Strategy;

import java.util.List;

/**
 * Runs a strategy over past prices. Implemented in backtest_engine (e.g. with ta4j),
 * so the use case doesn't depend on any specific backtesting library.
 */
public interface BacktestEngine {

    /**
     * @param strategy the rules to follow
     * @param prices   daily prices, oldest first
     * @return how the strategy performed
     * @throws IllegalArgumentException if the strategy can't be run on these prices
     */
    BacktestResult run(Strategy strategy, List<PriceBar> prices);
}
