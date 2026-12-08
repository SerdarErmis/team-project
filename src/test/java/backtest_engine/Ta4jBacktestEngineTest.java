package backtest_engine;

import entity.BacktestResult;
import entity.Condition;
import entity.Condition.Comparison;
import entity.Condition.Indicator;
import entity.Condition.Operand;
import entity.PriceBar;
import entity.Strategy;
import org.junit.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

/**
 * Every expected number below is worked out by hand in the comments.
 * Reminder of the rules: a signal on day N trades at day N+1's OPEN,
 * and a trade still open at the end is closed at the last CLOSE.
 */
public class Ta4jBacktestEngineTest {

  private static final double DELTA = 1e-6;
  private static final Instant DAY_0 = Instant.parse("2025-01-01T00:00:00Z");

  private final Ta4jBacktestEngine engine = new Ta4jBacktestEngine();

  // ---------- helpers ----------

  /** One bar per day starting 2025-01-01; high and low are set just outside open/close. */
  private static List<PriceBar> bars(double[] opens, double[] closes) {
    List<PriceBar> bars = new ArrayList<>();
    for (int i = 0; i < opens.length; i++) {
      double high = Math.max(opens[i], closes[i]) + 1;
      double low = Math.min(opens[i], closes[i]) - 1;
      bars.add(new PriceBar(DAY_0.plus(i, ChronoUnit.DAYS), opens[i], high, low, closes[i], 100));
    }
    return bars;
  }

  private static Condition priceVs(Comparison comparison, Operand right) {
    return new Condition(Operand.price(), comparison, right);
  }

  private static Strategy strategy(List<Condition> entry, List<Condition> exit,
                                   Double stopLoss, Double takeProfit) {
    return new Strategy("ZW", entry, exit, stopLoss, takeProfit, 1, List.of());
  }

  // ---------- tests ----------

  @Test
  public void crossSignalBuysAtNextOpenAndOpenTradeIsClosedAtLastClose() {
    // day:      0    1    2    3    4
    // open:   100   98   99  104  106
    // close:  100   97  105  107  108
    // SMA(2): 100 98.5  101  106 107.5
    // Day 2: close 105 goes above SMA 101 (day 1 was below) -> signal -> buy day 3 open = 104.
    // Never sells, so closed at day 4 close = 108: 108/104 - 1 = +3.846%.
    // There's no older data, so the test period starts once SMA(2) has 2 days: day 2.
    // Buy and hold: day 2 close 105 -> 108 = +2.857%.
    List<PriceBar> prices = bars(new double[]{100, 98, 99, 104, 106}, new double[]{100, 97, 105, 107, 108});
    Operand sma2 = Operand.indicator(Indicator.SMA, 2);
    Strategy s = strategy(List.of(priceVs(Comparison.CROSSES_ABOVE, sma2)),
        List.of(priceVs(Comparison.CROSSES_BELOW, sma2)), null, null);

    BacktestResult r = engine.run(s, prices);

    assertEquals(1, r.getNumberOfTrades());
    assertEquals(1, r.getWinningTrades());
    assertEquals((108.0 / 104 - 1) * 100, r.getTotalReturnPercent(), DELTA);
    assertEquals((108.0 / 105 - 1) * 100, r.getBuyAndHoldReturnPercent(), DELTA);
    assertEquals(0.0, r.getMaxDrawdownPercent(), DELTA);
    assertEquals(LocalDate.of(2025, 1, 3), r.getStartDate());
    assertEquals(LocalDate.of(2025, 1, 5), r.getEndDate());
  }

  @Test
  public void signalsDuringWarmUpAreIgnored() {
    // close:  100   90  110  111  112  113
    // SMA(3): 100   95  100 110.3  111  112
    // The only cross above SMA(3) is on day 2, but SMA(3) needs 3 days of data,
    // so days 0-2 are warm-up and the signal is ignored -> no trades.
    // Buy and hold starts on day 3 too: 111 -> 113.
    List<PriceBar> prices = bars(new double[]{100, 90, 110, 111, 112, 113},
        new double[]{100, 90, 110, 111, 112, 113});
    Operand sma3 = Operand.indicator(Indicator.SMA, 3);
    Strategy s = strategy(List.of(priceVs(Comparison.CROSSES_ABOVE, sma3)),
        List.of(priceVs(Comparison.CROSSES_BELOW, sma3)), null, null);

    BacktestResult r = engine.run(s, prices);

    assertEquals(0, r.getNumberOfTrades());
    assertEquals(0.0, r.getTotalReturnPercent(), DELTA);
    assertEquals(0.0, r.getMaxDrawdownPercent(), DELTA);
    assertEquals(0.0, r.getWinRatePercent(), DELTA);
    assertEquals((113.0 / 111 - 1) * 100, r.getBuyAndHoldReturnPercent(), DELTA);
  }

  @Test
  public void stopLossSellsAtNextOpenSoTheLossCanBeBiggerThanTheStop() {
    // Entry "price above 0" is always true: signal day 0 -> buy day 1 open = 100.
    // day:    0    1    2    3
    // open: 100  100   97   90
    // close:100   98   94   91
    // Day 2 close 94 is 6% below 100 -> 5% stop triggers -> sell day 3 open = 90 -> -10%.
    List<PriceBar> prices = bars(new double[]{100, 100, 97, 90}, new double[]{100, 98, 94, 91});
    Strategy s = strategy(List.of(priceVs(Comparison.ABOVE, Operand.number(0))), List.of(), 5.0, null);

    BacktestResult r = engine.run(s, prices);

    assertEquals(1, r.getNumberOfTrades());
    assertEquals(0, r.getWinningTrades());
    assertEquals(-10.0, r.getTotalReturnPercent(), DELTA);
    assertEquals(10.0, r.getMaxDrawdownPercent(), DELTA);
    assertEquals(-9.0, r.getBuyAndHoldReturnPercent(), DELTA);
  }

  @Test
  public void takeProfitSellsAtNextOpen() {
    // Buy day 1 open = 100. Day 2 close 111 is 11% above -> 10% take profit triggers
    // -> sell day 3 open = 112 -> +12%.
    List<PriceBar> prices = bars(new double[]{100, 100, 106, 112}, new double[]{100, 105, 111, 113});
    Strategy s = strategy(List.of(priceVs(Comparison.ABOVE, Operand.number(0))), List.of(), null, 10.0);

    BacktestResult r = engine.run(s, prices);

    assertEquals(1, r.getNumberOfTrades());
    assertEquals(1, r.getWinningTrades());
    assertEquals(12.0, r.getTotalReturnPercent(), DELTA);
  }

  @Test
  public void twoTradesCompoundAndCountWins() {
    // Buy when price below 95, sell when price above 105.
    // day:    0    1    2    3    4    5    6    7    8
    // open: 100   95   90  100   99   99  100  101   90
    // close:100   94  100  106   99   94  100  106   90
    // Trade 1: signal day 1 -> buy day 2 open 90; exit signal day 3 -> sell day 4 open 99 -> +10%
    // Trade 2: signal day 5 -> buy day 6 open 100; exit signal day 7 -> sell day 8 open 90 -> -10%
    // Day 8 is also an entry signal, but it's the last day, so nothing is bought.
    // Total: 1.10 * 0.90 - 1 = -1%. Win rate 1/2.
    List<PriceBar> prices = bars(new double[]{100, 95, 90, 100, 99, 99, 100, 101, 90},
        new double[]{100, 94, 100, 106, 99, 94, 100, 106, 90});
    Strategy s = strategy(List.of(priceVs(Comparison.BELOW, Operand.number(95))),
        List.of(priceVs(Comparison.ABOVE, Operand.number(105))), null, null);

    BacktestResult r = engine.run(s, prices);

    assertEquals(2, r.getNumberOfTrades());
    assertEquals(1, r.getWinningTrades());
    assertEquals(50.0, r.getWinRatePercent(), DELTA);
    assertEquals((1.10 * 0.90 - 1) * 100, r.getTotalReturnPercent(), DELTA);
    assertEquals(-10.0, r.getBuyAndHoldReturnPercent(), DELTA);
  }

  @Test
  public void allEntryConditionsMustBeTrue() {
    // Same prices as above; "price below 95" is true on days 1, 5, 8,
    // but "price above 200" never is, so nothing is ever bought.
    List<PriceBar> prices = bars(new double[]{100, 95, 90, 100, 99, 99, 100, 101, 90},
        new double[]{100, 94, 100, 106, 99, 94, 100, 106, 90});
    Strategy s = strategy(
        List.of(priceVs(Comparison.BELOW, Operand.number(95)), priceVs(Comparison.ABOVE, Operand.number(200))),
        List.of(priceVs(Comparison.ABOVE, Operand.number(105))), null, null);

    assertEquals(0, engine.run(s, prices).getNumberOfTrades());
  }

  @Test
  public void signalOnTheLastDayIsNotTraded() {
    // Only day 3 (the last day) closes below 95 -> no next day to buy on.
    List<PriceBar> prices = bars(new double[]{100, 100, 100, 100}, new double[]{100, 100, 100, 94});
    Strategy s = strategy(List.of(priceVs(Comparison.BELOW, Operand.number(95))), List.of(), 5.0, null);

    assertEquals(0, engine.run(s, prices).getNumberOfTrades());
  }

  @Test
  public void rsiAndEmaRulesRun() {
    // A steady rise then a steady fall. RSI(3) goes above 70 while rising and
    // below 30 while falling, so "buy when RSI(3) above 70, sell when RSI(3) below 30"
    // makes exactly one trade, and EMA(2) above EMA(4) holds during the rise.
    double[] closes = {100, 101, 102, 103, 104, 105, 106, 105, 104, 103, 102, 101, 100};
    List<PriceBar> prices = bars(closes, closes);
    Operand rsi3 = Operand.indicator(Indicator.RSI, 3);
    Strategy s = strategy(
        List.of(new Condition(rsi3, Comparison.ABOVE, Operand.number(70)),
            new Condition(Operand.indicator(Indicator.EMA, 2), Comparison.ABOVE,
                Operand.indicator(Indicator.EMA, 4))),
        List.of(new Condition(rsi3, Comparison.BELOW, Operand.number(30))), null, null);

    BacktestResult r = engine.run(s, prices);

    assertEquals(1, r.getNumberOfTrades());
  }

  @Test
  public void realWheatPrices() {
    // Real Chicago wheat futures prices (ZW=F, Yahoo Finance), 22 trading days in Oct-Nov 2026.
    // Dates are replaced by consecutive days; only the order matters here.
    double[] open = {625.0, 616.75, 610.5, 599.5, 605.0, 603.0, 606.0, 598.5, 599.25, 600.0, 591.0,
        587.5, 592.5, 600.0, 582.75, 596.0, 587.5, 595.25, 571.5, 579.0, 576.0, 595.75};
    double[] high = {627.5, 618.5, 614.75, 610.0, 610.0, 609.5, 608.5, 606.25, 606.5, 602.25, 594.0,
        599.75, 603.75, 603.0, 600.0, 596.25, 600.25, 596.5, 583.5, 581.25, 579.0, 597.25};
    double[] low = {612.5, 609.75, 593.25, 595.25, 598.25, 601.0, 596.5, 591.0, 596.0, 585.0, 586.25,
        585.25, 589.5, 582.25, 582.0, 585.25, 585.0, 569.0, 565.25, 570.5, 569.0, 586.0};
    double[] close = {616.0, 610.25, 599.0, 603.75, 603.5, 606.5, 599.75, 598.5, 599.25, 591.25, 588.0,
        592.75, 599.5, 584.25, 593.25, 587.0, 595.25, 570.0, 578.25, 574.25, 577.0, 591.5};
    List<PriceBar> prices = new ArrayList<>();
    for (int i = 0; i < open.length; i++) {
      prices.add(new PriceBar(DAY_0.plus(i, ChronoUnit.DAYS), open[i], high[i], low[i], close[i], 1000));
    }
    Operand sma3 = Operand.indicator(Indicator.SMA, 3);
    Operand sma8 = Operand.indicator(Indicator.SMA, 8);
    Strategy s = strategy(List.of(new Condition(sma3, Comparison.CROSSES_ABOVE, sma8)),
        List.of(new Condition(sma3, Comparison.CROSSES_BELOW, sma8)), null, null);

    BacktestResult r = engine.run(s, prices);

    // One trade: buy day 17 open 595.25, sell day 18 open 571.5.
    assertEquals(1, r.getNumberOfTrades());
    assertEquals((571.5 / 595.25 - 1) * 100, r.getTotalReturnPercent(), DELTA);
    // Buy and hold from day 8 (first day SMA(8) has 8 days): close 599.25 -> 591.5.
    assertEquals((591.5 / 599.25 - 1) * 100, r.getBuyAndHoldReturnPercent(), DELTA);
  }

  @Test
  public void unsortedAndDuplicateDaysAreHandled() {
    List<PriceBar> prices = new ArrayList<>(bars(new double[]{100, 98, 99, 104, 106},
        new double[]{100, 97, 105, 107, 108}));
    prices.add(prices.get(2)); // duplicate day 2
    java.util.Collections.reverse(prices);
    Operand sma2 = Operand.indicator(Indicator.SMA, 2);
    Strategy s = strategy(List.of(priceVs(Comparison.CROSSES_ABOVE, sma2)),
        List.of(priceVs(Comparison.CROSSES_BELOW, sma2)), null, null);

    BacktestResult r = engine.run(s, prices);

    assertEquals(1, r.getNumberOfTrades());
    assertEquals((108.0 / 104 - 1) * 100, r.getTotalReturnPercent(), DELTA);
  }

  @Test
  public void olderPricesAreOnlyUsedForWarmUp() {
    // 400 days of prices, strategy tests 1 year. Last day is 2026-02-04 (day 399),
    // so the test period starts 2025-02-04 (day 34). Days 0-33 are warm-up only.
    // Entry "price above 0" is true every day, but the first signal that counts is
    // day 34 -> buy day 35 open = 134.5. Never sells -> closed at day 399 close = 499.
    // Buy and hold: day 34 close 134 -> 499.
    int days = 400;
    double[] opens = new double[days];
    double[] closes = new double[days];
    for (int i = 0; i < days; i++) {
      closes[i] = 100 + i;
      opens[i] = 99.5 + i;
    }
    Strategy s = strategy(List.of(priceVs(Comparison.ABOVE, Operand.number(0))),
        List.of(priceVs(Comparison.BELOW, Operand.number(0))), null, null);

    BacktestResult r = engine.run(s, bars(opens, closes));

    assertEquals(LocalDate.of(2025, 2, 4), r.getStartDate());
    assertEquals(LocalDate.of(2026, 2, 4), r.getEndDate());
    assertEquals(1, r.getNumberOfTrades());
    assertEquals((499 / 134.5 - 1) * 100, r.getTotalReturnPercent(), DELTA);
    assertEquals((499.0 / 134 - 1) * 100, r.getBuyAndHoldReturnPercent(), DELTA);
  }

  @Test
  public void indicatorsAreWarmOnTheFirstDayOfThePeriod() {
    // Same calendar: the test period starts on day 34. Prices are flat at 100, except:
    // - day 30 closes at 110: crosses above SMA(20), but it's before the period -> ignored
    // - day 34 closes at 110 and stays there: crosses above SMA(20) on the period's first
    //   day. SMA(20) already has 20 days of older data, so this signal counts.
    // Buy day 35 open = 109, closed at the last close 110 -> +0.917%.
    int days = 400;
    double[] opens = new double[days];
    double[] closes = new double[days];
    for (int i = 0; i < days; i++) {
      closes[i] = i >= 34 || i == 30 ? 110 : 100;
      opens[i] = closes[i];
    }
    opens[35] = 109;
    Operand sma20 = Operand.indicator(Indicator.SMA, 20);
    Strategy s = strategy(List.of(priceVs(Comparison.CROSSES_ABOVE, sma20)),
        List.of(priceVs(Comparison.BELOW, Operand.number(0))), null, null);

    BacktestResult r = engine.run(s, bars(opens, closes));

    assertEquals(LocalDate.of(2025, 2, 4), r.getStartDate());
    assertEquals(1, r.getNumberOfTrades());
    assertEquals((110.0 / 109 - 1) * 100, r.getTotalReturnPercent(), DELTA);
    assertEquals(0.0, r.getBuyAndHoldReturnPercent(), DELTA);
  }

  @Test
  public void noPricesIsRejected() {
    Strategy s = strategy(List.of(priceVs(Comparison.ABOVE, Operand.number(0))), List.of(), 5.0, null);
    List<PriceBar> emptyPrices = List.of();
    assertThrows(IllegalArgumentException.class, () -> engine.run(s, emptyPrices));
    assertThrows(IllegalArgumentException.class, () -> engine.run(s, null));
    List<PriceBar> prices = bars(new double[]{1}, new double[]{1});
    assertThrows(IllegalArgumentException.class, () -> engine.run(null, prices));
  }
}