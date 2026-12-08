package backtest_engine;

import entity.BacktestResult;
import entity.Condition;
import entity.PriceBar;
import entity.Strategy;
import org.ta4j.core.BarSeries;
import org.ta4j.core.BaseBarSeriesBuilder;
import org.ta4j.core.BaseStrategy;
import org.ta4j.core.Indicator;
import org.ta4j.core.Position;
import org.ta4j.core.Rule;
import org.ta4j.core.TradingRecord;
import org.ta4j.core.backtest.BarSeriesManager;
import org.ta4j.core.criteria.MaximumDrawdownCriterion;
import org.ta4j.core.criteria.pnl.ReturnCriterion;
import org.ta4j.core.indicators.EMAIndicator;
import org.ta4j.core.indicators.RSIIndicator;
import org.ta4j.core.indicators.SMAIndicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.ConstantIndicator;
import org.ta4j.core.num.Num;
import org.ta4j.core.rules.CrossedDownIndicatorRule;
import org.ta4j.core.rules.CrossedUpIndicatorRule;
import org.ta4j.core.rules.OverIndicatorRule;
import org.ta4j.core.rules.StopGainRule;
import org.ta4j.core.rules.StopLossRule;
import org.ta4j.core.rules.UnderIndicatorRule;
import use_case.backtest.BacktestEngine;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Runs a Strategy over daily prices using the ta4j library (version 0.17).
 * How trades are simulated:
 * - Rules are checked once per day, after the close, using closing prices.
 * - A signal on day N is traded at the OPEN of day N+1 (no look-ahead).
 *   A signal on the very last day is therefore never traded.
 * - Stop loss and take profit are also checked at the close and sold at the
 *   next open, so a loss can be bigger than the stop loss % if prices gap.
 * - The test period is the last N years of the prices (N = the strategy's years).
 *   Older prices are only used to warm up the indicators, so e.g. SMA(50) already
 *   has 50 days of data on the first day of the period. If there isn't enough
 *   older data, the period starts once the longest indicator has enough days.
 * - Buy and hold is measured over the same period: bought at the close of the
 *   period's first day, held until the last close.
 * - A trade still open on the last day is closed at that day's closing price,
 *   so its gain or loss counts in the results.
 * - One unit is bought per trade and all gains are reinvested; no fees.
 */
public class Ta4jBacktestEngine implements BacktestEngine {

  private static final Duration ONE_DAY = Duration.ofDays(1);

  @Override
  public BacktestResult run(Strategy strategy, List<PriceBar> prices) {
    if (strategy == null) {
      throw new IllegalArgumentException("No strategy to run");
    }
    if (prices == null || prices.isEmpty()) {
      throw new IllegalArgumentException("No prices to run the strategy on");
    }

    BarSeries series = toSeries(strategy.getTicker(), prices);
    ClosePriceIndicator close = new ClosePriceIndicator(series);

    Rule entry = allOf(strategy.getEntryConditions(), series, close);
    Rule exit = exitRule(strategy, series, close);
    int firstDay = firstDayOfTestPeriod(series, strategy);
    // Signals before firstDay are ignored ("unstable" in ta4j's words).
    BaseStrategy ta4jStrategy = new BaseStrategy(entry, exit, firstDay);

    // Default trade model: signal on day N -> trade at day N+1's open.
    TradingRecord tradingRecord = new BarSeriesManager(series).run(ta4jStrategy);
    closeOpenTradeAtEnd(series, tradingRecord);

    double firstClose = series.getBar(firstDay).getClosePrice().doubleValue();
    double lastClose = series.getLastBar().getClosePrice().doubleValue();

    return new BacktestResult(
        dateOf(series.getBar(firstDay).getEndTime()),
        dateOf(series.getLastBar().getEndTime()),
        percentChange(new ReturnCriterion().calculate(series, tradingRecord)),
        (lastClose / firstClose - 1) * 100,
        new MaximumDrawdownCriterion().calculate(series, tradingRecord).doubleValue() * 100,
        tradingRecord.getPositionCount(),
        countWinningTrades(tradingRecord));
  }

  /**
   * Index of the first day the strategy may act on: the start of the last N years,
   * or later if the longest indicator doesn't have enough days of data by then.
   */
  private static int firstDayOfTestPeriod(BarSeries series, Strategy strategy) {
    LocalDate periodStart = dateOf(series.getLastBar().getEndTime()).minusYears(strategy.getYears());
    int first = series.getEndIndex();
    for (int i = series.getBeginIndex(); i <= series.getEndIndex(); i++) {
      if (!dateOf(series.getBar(i).getEndTime()).isBefore(periodStart)) {
        first = i;
        break;
      }
    }
    return Math.min(Math.max(first, longestPeriod(strategy)), series.getEndIndex());
  }

  /** Puts the prices into a ta4j series, oldest first, one bar per day. */
  private static BarSeries toSeries(String name, List<PriceBar> prices) {
    List<PriceBar> sorted = new ArrayList<>(prices);
    sorted.sort(Comparator.comparing(PriceBar::getTimestamp));

    BarSeries series = new BaseBarSeriesBuilder().withName(name).build();
    ZonedDateTime previousEnd = null;
    for (PriceBar bar : sorted) {
      // A PriceBar's timestamp is the start of its day; ta4j wants the end.
      ZonedDateTime end = bar.getTimestamp().atZone(ZoneOffset.UTC).plus(ONE_DAY);
      if (previousEnd != null && !end.isAfter(previousEnd)) {
        continue; // skip a duplicate day rather than fail the whole backtest
      }
      series.addBar(ONE_DAY, end, bar.getOpen(), bar.getHigh(), bar.getLow(),
          bar.getClose(), bar.getVolume());
      previousEnd = end;
    }
    return series;
  }

  /** Buy only when every entry condition is true. */
  private static Rule allOf(List<Condition> conditions, BarSeries series, ClosePriceIndicator close) {
    Rule combined = null;
    for (Condition condition : conditions) {
      Rule rule = toRule(condition, series, close);
      combined = combined == null ? rule : combined.and(rule);
    }
    return combined;
  }

  /** Sell when any exit condition is true, or the stop loss or take profit is hit. */
  private static Rule exitRule(Strategy strategy, BarSeries series, ClosePriceIndicator close) {
    List<Rule> rules = strategy.getExitConditions().stream()
        .map(condition -> toRule(condition, series, close))
        .collect(Collectors.toCollection(ArrayList::new));
    if (strategy.hasStopLoss()) {
      rules.add(new StopLossRule(close, strategy.getStopLossPercent()));
    }
    if (strategy.hasTakeProfit()) {
      rules.add(new StopGainRule(close, strategy.getTakeProfitPercent()));
    }

    Rule combined = rules.get(0); // Strategy guarantees at least one way to sell
    for (int i = 1; i < rules.size(); i++) {
      combined = combined.or(rules.get(i));
    }
    return combined;
  }

  private static Rule toRule(Condition condition, BarSeries series, ClosePriceIndicator close) {
    Indicator<Num> left = toIndicator(condition.getLeft(), series, close);
    Indicator<Num> right = toIndicator(condition.getRight(), series, close);
    switch (condition.getComparison()) {
      case CROSSES_ABOVE:
        return new CrossedUpIndicatorRule(left, right);
      case CROSSES_BELOW:
        return new CrossedDownIndicatorRule(left, right);
      case ABOVE:
        return new OverIndicatorRule(left, right);
      case BELOW:
        return new UnderIndicatorRule(left, right);
      default:
        throw new IllegalArgumentException("Unsupported comparison: " + condition.getComparison());
    }
  }

  private static Indicator<Num> toIndicator(Condition.Operand operand, BarSeries series,
                                            ClosePriceIndicator close) {
    if (operand.isNumber()) {
      return new ConstantIndicator<>(series, series.numOf(operand.getValue()));
    }
    switch (operand.getIndicator()) {
      case PRICE:
        return close;
      case SMA:
        return new SMAIndicator(close, operand.getPeriod());
      case EMA:
        return new EMAIndicator(close, operand.getPeriod());
      case RSI:
        return new RSIIndicator(close, operand.getPeriod());
      default:
        throw new IllegalArgumentException("Unsupported indicator: " + operand.getIndicator());
    }
  }

  /** Days of data the longest indicator needs before its values mean anything. */
  private static int longestPeriod(Strategy strategy) {
    int longest = 0;
    List<Condition> all = new ArrayList<>(strategy.getEntryConditions());
    all.addAll(strategy.getExitConditions());
    for (Condition condition : all) {
      longest = Math.max(longest, condition.getLeft().getPeriod());
      longest = Math.max(longest, condition.getRight().getPeriod());
    }
    return longest;
  }

  /**
   * ta4j ignores a trade that is still open when the data ends. Close it at the
   * last closing price so its gain or loss is counted.
   */
  private static void closeOpenTradeAtEnd(BarSeries series, TradingRecord tradingRecord) {
    Position current = tradingRecord.getCurrentPosition();
    if (current.isOpened()) {
      tradingRecord.exit(series.getEndIndex(), series.getLastBar().getClosePrice(),
          current.getEntry().getAmount());
    }
  }

  private static int countWinningTrades(TradingRecord tradingRecord) {
    int wins = 0;
    for (Position position : tradingRecord.getPositions()) {
      if (position.hasProfit()) {
        wins++;
      }
    }
    return wins;
  }

  /** ta4j returns 1.18 for +18%; we want 18.0. */
  private static double percentChange(Num ratio) {
    return (ratio.doubleValue() - 1) * 100;
  }

  /** The trading day of a bar: one day before its end time. */
  private static LocalDate dateOf(ZonedDateTime barEnd) {
    return barEnd.minus(ONE_DAY).toLocalDate();
  }
}