package use_case.backtest;

import entity.BacktestResult;
import entity.Condition;
import entity.Condition.Comparison;
import entity.Condition.Indicator;
import entity.Condition.Operand;
import entity.PriceBar;
import entity.Strategy;
import org.junit.Test;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Tests the use case with fakes for the AI, the prices and the engine,
 * so every path can be checked without the network or ta4j.
 */
public class BacktestInteractorTest {

  private static final BacktestResult RESULT = new BacktestResult(
      LocalDate.of(2021, 1, 4), LocalDate.of(2025, 11, 21), 18.4, -6.2, 12.7, 14, 6);

  /** Records what the interactor sends to the presenter. */
  private static class FakePresenter implements BacktestOutputBoundary {
    BacktestOutputData success;
    String error;
    int calls;

    @Override
    public void prepareSuccessView(BacktestOutputData outputData) {
      success = outputData;
      calls++;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      error = errorMessage;
      calls++;
    }
  }

  private static Strategy goldenCross(int slowPeriod, int years) {
    Operand fast = Operand.indicator(Indicator.SMA, 20);
    Operand slow = Operand.indicator(Indicator.SMA, slowPeriod);
    return new Strategy("ZW",
        List.of(new Condition(fast, Comparison.CROSSES_ABOVE, slow)),
        List.of(new Condition(Operand.indicator(Indicator.RSI, 14), Comparison.ABOVE, Operand.number(70))),
        5.0, null, years, List.of("Long only"));
  }

  private static Strategy priceOnly() {
    return new Strategy("ZW",
        List.of(new Condition(Operand.price(), Comparison.BELOW, Operand.number(500))),
        List.of(), 5.0, null, 1, List.of());
  }

  private static List<PriceBar> days(int count) {
    List<PriceBar> bars = new ArrayList<>();
    Instant start = Instant.parse("2021-01-01T00:00:00Z");
    for (int i = 0; i < count; i++) {
      bars.add(new PriceBar(start.plus(i, ChronoUnit.DAYS), 1, 1, 1, 1, 0));
    }
    return bars;
  }

  private static FakePresenter run(StrategyTranslator translator, PriceHistoryDataAccessInterface prices,
                                   BacktestEngine engine, String message) {
    FakePresenter presenter = new FakePresenter();
    new BacktestInteractor(translator, prices, engine, presenter).execute(new BacktestInputData(message));
    return presenter;
  }

  private final StrategyTranslator translatesToGoldenCross = message -> goldenCross(50, 5);
  private final PriceHistoryDataAccessInterface plentyOfPrices = (ticker, years) -> days(1200);
  private final BacktestEngine returnsResult = (strategy, prices) -> RESULT;

  // ---------- success ----------

  @Test
  public void successSendsTheStrategyAndResultsToThePresenter() {
    FakePresenter p = run(translatesToGoldenCross, plentyOfPrices, returnsResult, "golden cross on wheat");

    assertEquals(1, p.calls);
    assertNull(p.error);
    BacktestOutputData out = p.success;
    assertEquals("ZW", out.getTicker());
    assertEquals(5, out.getYears());
    assertEquals(List.of("SMA(20) crosses above SMA(50)"), out.getEntryRules());
    assertEquals(List.of("RSI(14) above 70"), out.getExitRules());
    assertEquals(5.0, out.getStopLossPercent(), 0);
    assertNull(out.getTakeProfitPercent());
    assertEquals(List.of("Long only"), out.getAssumptions());
    assertEquals(LocalDate.of(2021, 1, 4), out.getStartDate());
    assertEquals(LocalDate.of(2025, 11, 21), out.getEndDate());
    assertEquals(18.4, out.getTotalReturnPercent(), 0);
    assertEquals(-6.2, out.getBuyAndHoldReturnPercent(), 0);
    assertEquals(12.7, out.getMaxDrawdownPercent(), 0);
    assertEquals(14, out.getNumberOfTrades());
    assertEquals(100.0 * 6 / 14, out.getWinRatePercent(), 1e-9);
  }

  @Test
  public void messageIsTrimmedBeforeTranslating() {
    String[] seen = {null};
    run(message -> {
      seen[0] = message;
      return goldenCross(50, 5);
    }, plentyOfPrices, returnsResult, "   golden cross   ");
    assertEquals("golden cross", seen[0]);
  }

  // ---------- extra history for warm-up ----------

  @Test
  public void asksForExtraYearsToWarmUpIndicators() {
    assertEquals(6, yearsAskedFor(goldenCross(50, 5)));   // SMA(50): 1 extra year
    assertEquals(6, yearsAskedFor(goldenCross(200, 5)));  // SMA(200): still 1 (< 250 trading days)
    assertEquals(4, yearsAskedFor(goldenCross(300, 2)));  // SMA(300): 2 extra years
    assertEquals(1, yearsAskedFor(priceOnly()));          // no indicator: no extra year
  }

  private int yearsAskedFor(Strategy strategy) {
    int[] asked = {-1};
    run(message -> strategy, (ticker, years) -> {
      asked[0] = years;
      return days(2000);
    }, returnsResult, "x");
    return asked[0];
  }

  // ---------- every failure becomes a message ----------

  @Test
  public void blankOrMissingMessageGetsAnExample() {
    assertTrue(run(translatesToGoldenCross, plentyOfPrices, returnsResult, "   ").error
        .startsWith("Describe a strategy to test"));
    assertTrue(run(translatesToGoldenCross, plentyOfPrices, returnsResult, null).error
        .startsWith("Describe a strategy to test"));
  }

  @Test
  public void translatorErrorIsShownAsIs() {
    FakePresenter p = run(message -> {
      throw new StrategyTranslator.TranslationException("I can't test MACD yet.");
    }, plentyOfPrices, returnsResult, "macd");
    assertEquals("I can't test MACD yet.", p.error);
    assertNull(p.success);
  }

  @Test
  public void priceSourceDownGivesAFriendlyMessage() {
    FakePresenter p = run(translatesToGoldenCross, (ticker, years) -> {
      throw new IOException("timeout");
    }, returnsResult, "x");
    assertTrue(p.error, p.error.contains("couldn't load the price history for ZW"));
  }

  @Test
  public void noPricesForTheCommodity() {
    FakePresenter p = run(translatesToGoldenCross, (ticker, years) -> List.of(), returnsResult, "x");
    assertTrue(p.error, p.error.contains("couldn't find any price history for ZW"));
  }

  @Test
  public void tooLittleHistoryIsExplained() {
    // SMA(50) needs 50 days plus one to see a signal and one to trade: 52.
    FakePresenter p = run(translatesToGoldenCross, (ticker, years) -> days(51), returnsResult, "x");
    assertTrue(p.error, p.error.contains("at least 52 trading days"));
    assertTrue(p.error, p.error.contains("only 51"));

    assertNull(run(translatesToGoldenCross, (ticker, years) -> days(52), returnsResult, "x").error);
  }

  @Test
  public void engineErrorBecomesAMessage() {
    FakePresenter p = run(translatesToGoldenCross, plentyOfPrices, (strategy, prices) -> {
      throw new IllegalArgumentException("bad data");
    }, "x");
    assertEquals("I couldn't run this strategy: bad data", p.error);
  }

  @Test
  public void engineIsNotCalledWhenThereAreNoPrices() {
    int[] engineCalls = {0};
    run(translatesToGoldenCross, (ticker, years) -> List.of(), (strategy, prices) -> {
      engineCalls[0]++;
      return RESULT;
    }, "x");
    assertEquals(0, engineCalls[0]);
  }

  @Test
  public void longestPeriodLooksAtEntryAndExitRules() {
    assertEquals(200, BacktestInteractor.longestPeriod(goldenCross(200, 5)));
    assertEquals(0, BacktestInteractor.longestPeriod(priceOnly()));
  }
}