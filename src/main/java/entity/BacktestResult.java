package entity;

import java.time.LocalDate;
import java.util.Objects;

/**
 * The outcome of running a strategy over past prices.
 * All percentages are in % : 12.5 means +12.5%, -3 means -3%.
 */
public class BacktestResult {
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final double totalReturnPercent;
    private final double buyAndHoldReturnPercent;
    private final double maxDrawdownPercent;
    private final int numberOfTrades;
    private final int winningTrades;

    /**
     * @param startDate               first day of the test
     * @param endDate                 last day of the test
     * @param totalReturnPercent      gain or loss of the strategy over the whole period
     * @param buyAndHoldReturnPercent gain or loss from buying on day one and never selling, for comparison
     * @param maxDrawdownPercent      biggest fall from a peak, as a positive number (12.7 = fell 12.7%)
     * @param numberOfTrades          completed buy-then-sell trades
     * @param winningTrades           how many of those made money
     */
    public BacktestResult(LocalDate startDate, LocalDate endDate, double totalReturnPercent,
                          double buyAndHoldReturnPercent, double maxDrawdownPercent,
                          int numberOfTrades, int winningTrades) {
        this.startDate = Objects.requireNonNull(startDate, "startDate");
        this.endDate = Objects.requireNonNull(endDate, "endDate");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date " + endDate + " is before start date " + startDate);
        }
        if (numberOfTrades < 0 || winningTrades < 0 || winningTrades > numberOfTrades) {
            throw new IllegalArgumentException("Invalid trade counts: " + winningTrades + " wins out of " + numberOfTrades);
        }
        if (maxDrawdownPercent < 0) {
            throw new IllegalArgumentException("Max drawdown is a positive number, got " + maxDrawdownPercent);
        }
        this.totalReturnPercent = totalReturnPercent;
        this.buyAndHoldReturnPercent = buyAndHoldReturnPercent;
        this.maxDrawdownPercent = maxDrawdownPercent;
        this.numberOfTrades = numberOfTrades;
        this.winningTrades = winningTrades;
    }

    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public double getTotalReturnPercent() { return totalReturnPercent; }
    public double getBuyAndHoldReturnPercent() { return buyAndHoldReturnPercent; }
    public double getMaxDrawdownPercent() { return maxDrawdownPercent; }
    public int getNumberOfTrades() { return numberOfTrades; }
    public int getWinningTrades() { return winningTrades; }

    /** Share of trades that made money, in percent. 0 if there were no trades. */
    public double getWinRatePercent() {
        return numberOfTrades == 0 ? 0 : 100.0 * winningTrades / numberOfTrades;
    }

    /** True if the strategy did better than simply buying and holding. */
    public boolean beatsBuyAndHold() {
        return totalReturnPercent > buyAndHoldReturnPercent;
    }

}
