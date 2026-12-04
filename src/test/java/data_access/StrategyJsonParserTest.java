package data_access;

import entity.Condition;
import entity.Condition.Comparison;
import entity.Condition.Indicator;
import entity.Condition.Operand;
import entity.Strategy;
import org.junit.Test;
import use_case.backtest.StrategyTranslator.TranslationException;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class StrategyJsonParserTest {

  private final StrategyJsonParser parser = new StrategyJsonParser();

  private static final String GOLDEN_CROSS = "{"
      + "\"ticker\": \"ZW\", \"years\": 3,"
      + "\"entry\": [{\"left\": {\"indicator\": \"SMA\", \"period\": 20},"
      + "            \"comparison\": \"CROSSES_ABOVE\","
      + "            \"right\": {\"indicator\": \"SMA\", \"period\": 50}}],"
      + "\"exit\":  [{\"left\": {\"indicator\": \"SMA\", \"period\": 20},"
      + "            \"comparison\": \"CROSSES_BELOW\","
      + "            \"right\": {\"indicator\": \"SMA\", \"period\": 50}}],"
      + "\"stopLossPercent\": 5, \"takeProfitPercent\": null,"
      + "\"assumptions\": [\"Long only\"]}";

  private static String message(ThrowingRunnable call) {
    return assertThrows(TranslationException.class, call::run).getMessage();
  }

  private interface ThrowingRunnable {
    void run() throws Exception;
  }

  // ---------- valid answers ----------

  @Test
  public void parsesAFullStrategy() throws TranslationException {
    Strategy s = parser.parse(GOLDEN_CROSS);

    Operand sma20 = Operand.indicator(Indicator.SMA, 20);
    Operand sma50 = Operand.indicator(Indicator.SMA, 50);
    assertEquals("ZW", s.getTicker());
    assertEquals(3, s.getYears());
    assertEquals(List.of(new Condition(sma20, Comparison.CROSSES_ABOVE, sma50)), s.getEntryConditions());
    assertEquals(List.of(new Condition(sma20, Comparison.CROSSES_BELOW, sma50)), s.getExitConditions());
    assertTrue(s.hasStopLoss());
    assertEquals(5.0, s.getStopLossPercent(), 0);
    assertFalse(s.hasTakeProfit());
    assertEquals(List.of("Long only"), s.getAssumptions());
  }

  @Test
  public void acceptsJsonWrappedInTextOrACodeBlock() throws TranslationException {
    String wrapped = "Sure! Here is the strategy:\n```json\n" + GOLDEN_CROSS + "\n```\nGood luck!";
    assertEquals(parser.parse(GOLDEN_CROSS), parser.parse(wrapped));
  }

  @Test
  public void acceptsNumbersPriceAndLooseSpellings() throws TranslationException {
    String json = "{\"ticker\": \"zc=f\", \"years\": \"2\","
        + "\"entry\": [{\"left\": {\"indicator\": \"rsi\", \"period\": \"14\"},"
        + "            \"comparison\": \"below\", \"right\": {\"value\": 30}},"
        + "           {\"left\": {\"indicator\": \"close\"}, \"comparison\": \"crossesAbove\","
        + "            \"right\": {\"indicator\": \"Ema\", \"period\": 10}}],"
        + "\"exit\": {\"left\": {\"indicator\": \"RSI\", \"period\": 14},"
        + "          \"comparison\": \"crosses above\", \"right\": 70},"
        + "\"takeProfitPercent\": \"10%\"}";

    Strategy s = parser.parse(json);

    assertEquals("ZC", s.getTicker());
    assertEquals(2, s.getYears());
    assertEquals("RSI(14) below 30", s.getEntryConditions().get(0).toString());
    assertEquals("price crosses above EMA(10)", s.getEntryConditions().get(1).toString());
    assertEquals("RSI(14) crosses above 70", s.getExitConditions().get(0).toString());
    assertEquals(10.0, s.getTakeProfitPercent(), 0);
    assertFalse(s.hasStopLoss());
  }

  @Test
  public void missingYearsDefaultsToFiveAndSaysSo() throws TranslationException {
    String json = GOLDEN_CROSS.replace("\"years\": 3,", "");
    Strategy s = parser.parse(json);

    assertEquals(5, s.getYears());
    assertEquals(List.of("Long only", "Tested over the last 5 years"), s.getAssumptions());
  }

  @Test
  public void stopLossAloneIsAWayToSell() throws TranslationException {
    String json = "{\"ticker\": \"ZS\", \"years\": 1,"
        + "\"entry\": [{\"left\": {\"indicator\": \"PRICE\"}, \"comparison\": \"ABOVE\","
        + "            \"right\": {\"indicator\": \"SMA\", \"period\": 200}}],"
        + "\"stopLossPercent\": 8}";
    Strategy s = parser.parse(json);

    assertTrue(s.getExitConditions().isEmpty());
    assertEquals(8.0, s.getStopLossPercent(), 0);
  }

  // ---------- answers that must be refused, with a readable reason ----------

  @Test
  public void errorFromTheAiIsShownAsIs() {
    assertEquals("I can't test MACD yet. I can use the price, SMA, EMA and RSI.",
        message(() -> parser.parse("{\"error\": \"I can't test MACD yet. I can use the price, SMA, EMA and RSI.\"}")));
  }

  @Test
  public void notJsonAtAll() {
    assertEquals(StrategyJsonParser.NOT_UNDERSTOOD, message(() -> parser.parse("I'm not sure what you mean.")));
    assertEquals(StrategyJsonParser.NOT_UNDERSTOOD, message(() -> parser.parse("{ broken json ")));
    assertEquals(StrategyJsonParser.NOT_UNDERSTOOD, message(() -> parser.parse(null)));
    assertEquals(StrategyJsonParser.NOT_UNDERSTOOD, message(() -> parser.parse("{\"error\": \"\"}")));
  }

  @Test
  public void unknownCommodityListsTheOnesAvailable() {
    String m = message(() -> parser.parse(GOLDEN_CROSS.replace("\"ZW\"", "\"GC=F\"")));
    assertTrue(m, m.startsWith("I don't have price data for GC=F. I can test: Chicago Wheat (ZW), Corn (ZC)"));
  }

  @Test
  public void missingCommodityAsksWhichOne() {
    String m = message(() -> parser.parse(GOLDEN_CROSS.replace("\"ticker\": \"ZW\",", "")));
    assertTrue(m, m.startsWith("Which commodity should I test this on?"));
  }

  @Test
  public void unsupportedIndicator() {
    String m = message(() -> parser.parse(GOLDEN_CROSS.replaceFirst("\"SMA\", \"period\": 20", "\"MACD\", \"period\": 12")));
    assertEquals("I can't use MACD yet. I can use the price, SMA, EMA and RSI.", m);
  }

  @Test
  public void unknownComparison() {
    String m = message(() -> parser.parse(GOLDEN_CROSS.replace("CROSSES_ABOVE", "TOUCHES")));
    assertTrue(m, m.startsWith("I don't know how to compare with \"TOUCHES\""));
  }

  @Test
  public void indicatorWithoutPeriod() {
    String m = message(() -> parser.parse(GOLDEN_CROSS.replaceFirst(", \"period\": 20", "")));
    assertEquals("SMA needs a number of days, for example SMA(14).", m);
  }

  @Test
  public void badNumbers() {
    assertEquals("The stop loss should be a number, not \"five\".",
        message(() -> parser.parse(GOLDEN_CROSS.replace("\"stopLossPercent\": 5", "\"stopLossPercent\": \"five\""))));
    assertEquals("SMA's number of days should be a whole number, not 20.5.",
        message(() -> parser.parse(GOLDEN_CROSS.replaceFirst("\"period\": 20", "\"period\": 20.5"))));
  }

  @Test
  public void strategyRulesAreEnforced() {
    // No way to sell
    String noExit = GOLDEN_CROSS.replaceAll("\"exit\":.*?\\}\\}\\],", "").replace("\"stopLossPercent\": 5", "\"stopLossPercent\": null");
    assertTrue(message(() -> parser.parse(noExit)).startsWith("A strategy needs a way to sell"));
    // Too many years
    assertTrue(message(() -> parser.parse(GOLDEN_CROSS.replace("\"years\": 3", "\"years\": 50"))).startsWith("Years must be between 1 and 20"));
    // Stop loss over 100%
    assertTrue(message(() -> parser.parse(GOLDEN_CROSS.replace("\"stopLossPercent\": 5", "\"stopLossPercent\": 150"))).startsWith("Stop loss must be between 0 and 100%"));
  }
}