package use_case.backtest;

import java.time.LocalDate;
import java.util.List;

/**
 * Everything the presenter needs to write the bot's reply: the strategy as the
 * bot understood it, and the results. Plain values only, no entities, so the
 * presenter doesn't depend on the entity classes.
 */
public class BacktestOutputData {
    // The strategy, as understood
    private final String ticker;
    private final int years;
    private final List<String> entryRules;
    private final List<String> exitRules;
    private final Double stopLossPercent;   // null = none
    private final Double takeProfitPercent; // null = none
    private final List<String> assumptions;

    // The results (percentages in percent: 12.5 = +12.5%)
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final double totalReturnPercent;
    private final double buyAndHoldReturnPercent;
    private final double maxDrawdownPercent;
    private final int numberOfTrades;
    private final double winRatePercent;

    public BacktestOutputData(String ticker, int years, List<String> entryRules, List<String> exitRules,
                              Double stopLossPercent, Double takeProfitPercent, List<String> assumptions,
                              LocalDate startDate, LocalDate endDate,
                              double totalReturnPercent, double buyAndHoldReturnPercent,
                              double maxDrawdownPercent, int numberOfTrades, double winRatePercent) {
        this.ticker = ticker;
        this.years = years;
        this.entryRules = List.copyOf(entryRules);
        this.exitRules = List.copyOf(exitRules);
        this.stopLossPercent = stopLossPercent;
        this.takeProfitPercent = takeProfitPercent;
        this.assumptions = List.copyOf(assumptions);
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalReturnPercent = totalReturnPercent;
        this.buyAndHoldReturnPercent = buyAndHoldReturnPercent;
        this.maxDrawdownPercent = maxDrawdownPercent;
        this.numberOfTrades = numberOfTrades;
        this.winRatePercent = winRatePercent;
    }

    public String getTicker() { return ticker; }
    public int getYears() { return years; }
    /** e.g. ["SMA(20) crosses above SMA(50)"]; all must be true to buy. */
    public List<String> getEntryRules() { return entryRules; }
    /** Any one being true sells. May be empty if only a stop loss / take profit is used. */
    public List<String> getExitRules() { return exitRules; }
    /** null if there's no stop loss. */
    public Double getStopLossPercent() { return stopLossPercent; }
    /** null if there's no take profit. */
    public Double getTakeProfitPercent() { return takeProfitPercent; }
    public List<String> getAssumptions() { return assumptions; }

    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public double getTotalReturnPercent() { return totalReturnPercent; }
    public double getBuyAndHoldReturnPercent() { return buyAndHoldReturnPercent; }
    /** Positive number: 12.7 means the strategy fell 12.7% from a peak at its worst. */
    public double getMaxDrawdownPercent() { return maxDrawdownPercent; }
    public int getNumberOfTrades() { return numberOfTrades; }
    public double getWinRatePercent() { return winRatePercent; }
}
