package interface_adapter.backtest;

import use_case.backtest.BacktestOutputBoundary;
import use_case.backtest.BacktestOutputData;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Turns the backtest outcome into the bot's chat reply.
 */
public class BacktestPresenter implements BacktestOutputBoundary {
  private final BacktestViewModel viewModel;

  public BacktestPresenter(BacktestViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(BacktestOutputData data) {
    viewModel.addBotReply(formatReply(data), false);
  }

  @Override
  public void prepareFailView(String errorMessage) {
    viewModel.addBotReply(errorMessage, true);
  }

  /**
   * Example (the real reply uses bullet points where this shows "-"):
   * <pre>
   * Here's how I understood your strategy for ZW=F:
   * - Buy when: SMA(20) crosses above SMA(50)
   * - Sell when: SMA(20) crosses below SMA(50), or the price falls 5% below the buy price (stop loss)
   * - Assumptions: Long only
   *
   * Results from 2021-01-04 to 2025-11-21 (5 years of daily prices):
   * Total return:  +18.4%
   * Buy and hold:  -6.2%
   * Max drawdown:  12.7%
   * Trades:        14 (43% profitable)
   *
   * The strategy beat buy and hold by 24.6 percentage points.
   * </pre>
   */
  static String formatReply(BacktestOutputData data) {
    StringBuilder reply = new StringBuilder();

    reply.append("Here's how I understood your strategy for ").append(data.getTicker()).append(":\n");
    reply.append("\u2022 Buy when: ").append(String.join(" and ", data.getEntryRules())).append('\n');
    reply.append("\u2022 Sell when: ").append(String.join(", or ", sellRules(data))).append('\n');
    if (!data.getAssumptions().isEmpty()) {
      reply.append("\u2022 Assumptions: ").append(String.join("; ", data.getAssumptions())).append('\n');
    }

    reply.append('\n')
        .append("Results from ").append(data.getStartDate()).append(" to ").append(data.getEndDate())
        .append(" (").append(data.getYears()).append(data.getYears() == 1 ? " year" : " years")
        .append(" of daily prices):\n");

    if (data.getNumberOfTrades() == 0) {
      reply.append("The strategy never completed a trade in this period, so there's nothing to measure.\n")
          .append("Buy and hold:  ").append(signedPercent(data.getBuyAndHoldReturnPercent())).append('\n')
          .append("\nTry looser conditions or a longer period.");
      return reply.toString();
    }

    reply.append("Total return:  ").append(signedPercent(data.getTotalReturnPercent())).append('\n')
        .append("Buy and hold:  ").append(signedPercent(data.getBuyAndHoldReturnPercent())).append('\n')
        .append("Max drawdown:  ").append(percent(data.getMaxDrawdownPercent())).append('\n')
        .append("Trades:        ").append(data.getNumberOfTrades())
        .append(" (").append(percent(data.getWinRatePercent(), 0)).append(" profitable)\n");

    double difference = data.getTotalReturnPercent() - data.getBuyAndHoldReturnPercent();
    reply.append('\n');
    if (Math.abs(difference) < 0.05) {
      reply.append("The strategy did about the same as buy and hold.");
    } else {
      reply.append("The strategy ").append(difference > 0 ? "beat" : "did worse than")
          .append(" buy and hold by ").append(number(Math.abs(difference), 1))
          .append(" percentage points.");
    }
    return reply.toString();
  }

  private static List<String> sellRules(BacktestOutputData data) {
    List<String> rules = new ArrayList<>(data.getExitRules());
    if (data.getStopLossPercent() != null) {
      rules.add("the price falls " + percent(data.getStopLossPercent())
          + " below the buy price (stop loss)");
    }
    if (data.getTakeProfitPercent() != null) {
      rules.add("the price rises " + percent(data.getTakeProfitPercent())
          + " above the buy price (take profit)");
    }
    return rules;
  }

  /** 18.4 -> "+18.4%", -6.2 -> "-6.2%" */
  private static String signedPercent(double value) {
    double rounded = Math.round(value * 10) / 10.0;
    return (rounded > 0 ? "+" : "") + number(rounded, 1) + "%";
  }

  /** 5.0 -> "5%", 2.5 -> "2.5%" */
  private static String percent(double value) {
    return percent(value, 1);
  }

  private static String percent(double value, int maxDecimals) {
    return number(value, maxDecimals) + "%";
  }

  /** Rounds to at most maxDecimals and drops a trailing ".0". Always uses "." as the decimal point. */
  private static String number(double value, int maxDecimals) {
    String format = String.format(Locale.ROOT, "%%.%df", maxDecimals);
    String text = String.format(Locale.ROOT, format, value);
    int decimalPoint = text.indexOf('.');
    if (decimalPoint >= 0) {
      int end = text.length();
      while (end > decimalPoint && text.charAt(end - 1) == '0') {
        end--;
      }
      text = text.substring(0, end == decimalPoint + 1 ? decimalPoint : end);
    }
    return text.equals("-0") ? "0" : text;
  }

}
