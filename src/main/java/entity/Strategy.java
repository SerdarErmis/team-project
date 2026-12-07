package entity;

import java.util.List;
import java.util.Objects;

/**
 * A trading strategy.
 * The strategy buys when ALL entry conditions are true, and sells when ANY exit
 * condition is true, or when the stop loss or take profit is hit.
 */

public class Strategy {
    private final String ticker;
    private final List<Condition> entryConditions;
    private final List<Condition> exitConditions;
    private final Double stopLossPercent;    // null = no stop loss
    private final Double takeProfitPercent;  // null = no take profit
    private final int years;
    private final List<String> assumptions;

    /**
     * @param ticker            Yahoo ticker, e.g. "ZW=F"
     * @param entryConditions   all must be true to buy; takes at least one condition
     * @param exitConditions    any one being true sells; may be empty if a stop loss or take profit is set
     * @param stopLossPercent   sell if the price falls this % below the buy price, or null
     * @param takeProfitPercent sell if the price rises this % above the buy price, or null
     * @param years             how many years of history to test over, 1 to 20
     * @param assumptions       anything the bot assumed that the user didn't say, shown back to them
     */

    public Strategy(String ticker, List<Condition> entryConditions, List<Condition> exitConditions,
                    Double stopLossPercent, Double takeProfitPercent, int years, List<String> assumptions) {
        if (ticker == null || ticker.isBlank()) {
            throw new IllegalArgumentException("A strategy needs a ticker");
        }
        if (entryConditions == null || entryConditions.isEmpty()) {
            throw new IllegalArgumentException("A strategy needs at least one entry condition");
        }
        if (exitConditions == null) {
            exitConditions = List.of();
        }
        if (stopLossPercent != null && (stopLossPercent <= 0 || stopLossPercent >= 100)) {
            throw new IllegalArgumentException("Stop loss must be between 0 and 100%, got " + stopLossPercent);
        }
        if (takeProfitPercent != null && takeProfitPercent <= 0) {
            throw new IllegalArgumentException("Take profit must be above 0%, got " + takeProfitPercent);
        }
        if (exitConditions.isEmpty() && stopLossPercent == null && takeProfitPercent == null) {
            throw new IllegalArgumentException("A strategy needs a way to sell: an exit condition, a stop loss or a take profit");
        }
        if (years < 1 || years > 20) {
            throw new IllegalArgumentException("Years must be between 1 and 20, got " + years);
        }

        this.ticker = ticker.strip();
        this.entryConditions = List.copyOf(entryConditions);
        this.exitConditions = List.copyOf(exitConditions);
        this.stopLossPercent = stopLossPercent;
        this.takeProfitPercent = takeProfitPercent;
        this.years = years;
        this.assumptions = assumptions == null ? List.of() : List.copyOf(assumptions);
    }

    public String getTicker() { return ticker; }
    public List<Condition> getEntryConditions() { return entryConditions; }
    public List<Condition> getExitConditions() { return exitConditions; }
    public int getYears() { return years; }
    public List<String> getAssumptions() { return assumptions; }

    public boolean hasStopLoss() { return stopLossPercent != null; }
    public boolean hasTakeProfit() { return takeProfitPercent != null; }

    public double getStopLossPercent() { return hasStopLoss() ? stopLossPercent : 0; }

    public double getTakeProfitPercent() { return hasTakeProfit() ? takeProfitPercent : 0; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Strategy)) return false;
        Strategy other = (Strategy) o;
        return years == other.years && ticker.equals(other.ticker)
                && entryConditions.equals(other.entryConditions)
                && exitConditions.equals(other.exitConditions)
                && Objects.equals(stopLossPercent, other.stopLossPercent)
                && Objects.equals(takeProfitPercent, other.takeProfitPercent)
                && assumptions.equals(other.assumptions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ticker, entryConditions, exitConditions, stopLossPercent,
                takeProfitPercent, years, assumptions);
    }
}
