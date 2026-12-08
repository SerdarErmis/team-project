package data_access;

import entity.CommodityCatalog;
import entity.CommodityDefinition;
import entity.Condition;
import entity.Condition.Comparison;
import entity.Condition.Indicator;
import entity.Condition.Operand;
import entity.Strategy;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.backtest.TranslationException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Turns the AI's JSON answer into a Strategy.
 *
 * Expected format (the prompt asks the AI for exactly this):
 * <pre>
 * {
 *   "ticker": "ZW",
 *   "years": 5,
 *   "entry": [ { "left":  {"indicator": "SMA", "period": 20},
 *                "comparison": "CROSSES_ABOVE",
 *                "right": {"indicator": "SMA", "period": 50} } ],
 *   "exit":  [ ...same shape... ],
 *   "stopLossPercent": 5,
 *   "takeProfitPercent": null,
 *   "assumptions": ["Long only"]
 * }
 * </pre>
 * An operand is {"indicator": "PRICE"}, {"indicator": "SMA"|"EMA"|"RSI", "period": n}
 * or {"value": 30}. If the request can't be tested, the AI answers {"error": "why"}.
 *
 * Every problem becomes a TranslationException whose message the bot can show the user.
 */
public class StrategyJsonParser {
  private static final String TICKER_KEY = "ticker";


  /** Used when the AI doesn't say how many years to test over. */
  static final int DEFAULT_YEARS = 5;

  static final String NOT_UNDERSTOOD = "Sorry, I couldn't turn that into a strategy I can test. "
      + "Try saying when to buy and when to sell, for example: "
      + "\"buy corn when RSI(14) is below 30, sell when it's above 70\".";

  private static final Map<String, Indicator> INDICATOR_NAMES = Map.of(
      "PRICE", Indicator.PRICE, "CLOSE", Indicator.PRICE, "CLOSEPRICE", Indicator.PRICE,
      "SMA", Indicator.SMA, "SIMPLEMOVINGAVERAGE", Indicator.SMA, "MOVINGAVERAGE", Indicator.SMA,
      "EMA", Indicator.EMA, "EXPONENTIALMOVINGAVERAGE", Indicator.EMA,
      "RSI", Indicator.RSI, "RELATIVESTRENGTHINDEX", Indicator.RSI);

  private static final Map<String, Comparison> COMPARISON_NAMES = Map.of(
      "CROSSESABOVE", Comparison.CROSSES_ABOVE, "CROSSABOVE", Comparison.CROSSES_ABOVE,
      "CROSSESBELOW", Comparison.CROSSES_BELOW, "CROSSBELOW", Comparison.CROSSES_BELOW,
      "ABOVE", Comparison.ABOVE, "GREATERTHAN", Comparison.ABOVE, ">", Comparison.ABOVE,
      "BELOW", Comparison.BELOW, "LESSTHAN", Comparison.BELOW, "<", Comparison.BELOW);

  public Strategy parse(String aiResponse) throws TranslationException {
    JSONObject json = extractJson(aiResponse);

    if (json.has("error")) {
      String reason = json.optString("error", "").strip();
      throw new TranslationException(reason.isEmpty() ? NOT_UNDERSTOOD : reason);
    }

    try {
      List<String> assumptions = parseAssumptions(json);
      int years = DEFAULT_YEARS;
      if (json.isNull("years")) {
        assumptions.add("Tested over the last " + DEFAULT_YEARS + " years");
      } else {
        years = wholeNumber(json.get("years"), "The number of years");
      }
      return new Strategy(
          parseTicker(json),
          parseConditions(json, "entry"),
          parseConditions(json, "exit"),
          optionalNumber(json, "stopLossPercent", "The stop loss"),
          optionalNumber(json, "takeProfitPercent", "The take profit"),
          years,
          assumptions);
    } catch (IllegalArgumentException e) {
      // Our own checks and the entity constructors use readable messages.
      throw new TranslationException(e.getMessage(), e);
    } catch (JSONException e) {
      throw new TranslationException(NOT_UNDERSTOOD, e);
    }
  }

  /** Finds the JSON object in the answer, even if the AI wrapped it in text or a ```json block. */
  private static JSONObject extractJson(String aiResponse) throws TranslationException {
    if (aiResponse == null) {
      throw new TranslationException(NOT_UNDERSTOOD);
    }
    int start = aiResponse.indexOf('{');
    int end = aiResponse.lastIndexOf('}');
    if (start < 0 || end < start) {
      throw new TranslationException(NOT_UNDERSTOOD);
    }
    try {
      return new JSONObject(aiResponse.substring(start, end + 1));
    } catch (JSONException e) {
      throw new TranslationException(NOT_UNDERSTOOD, e);
    }
  }

  private static String parseTicker(JSONObject json) {
    if (json.isNull(TICKER_KEY) || json.optString(TICKER_KEY).isBlank()) {
      throw new IllegalArgumentException("Which commodity should I test this on? " + availableCommodities());
    }
    String ticker = json.optString(TICKER_KEY).strip().toUpperCase(Locale.ROOT);
    String id = ticker.endsWith("=F") ? ticker.substring(0, ticker.length() - 2) : ticker;
    return CommodityCatalog.findById(id)
        .map(CommodityDefinition::getId)
        .orElseThrow(() -> new IllegalArgumentException(
            "I don't have price data for " + ticker + ". " + availableCommodities()));
  }

  private static String availableCommodities() {
    return "I can test: " + CommodityCatalog.getAll().stream()
        .map(c -> c.getName() + " (" + c.getId() + ")")
        .collect(Collectors.joining(", ")) + ".";
  }

  /** Reads "entry" or "exit". Missing means none; the Strategy decides if that's allowed. */
  private static List<Condition> parseConditions(JSONObject json, String key) {
    List<Condition> conditions = new ArrayList<>();
    if (json.isNull(key)) {
      return conditions;
    }
    Object raw = json.get(key);
    JSONArray array;
    if (raw instanceof JSONArray) {
      array = (JSONArray) raw;
    } else if (raw instanceof JSONObject) {
      array = new JSONArray().put(raw); // a single condition without the [ ]
    } else {
      throw new JSONException(key + " is not a list");
    }
    for (int i = 0; i < array.length(); i++) {
      JSONObject condition = array.getJSONObject(i);
      conditions.add(new Condition(
          parseOperand(condition.opt("left")),
          parseComparison(condition.optString("comparison", "")),
          parseOperand(condition.opt("right"))));
    }
    return conditions;
  }

  private static Operand parseOperand(Object raw) {
    if (raw == null || raw == JSONObject.NULL) {
      throw new JSONException("missing side of a condition");
    }
    if (!(raw instanceof JSONObject)) {
      return Operand.number(number(raw, "A value in a condition")); // e.g. "right": 30
    }
    JSONObject operand = (JSONObject) raw;
    if (!operand.isNull("value")) {
      return Operand.number(number(operand.get("value"), "A value in a condition"));
    }
    Indicator indicator = parseIndicator(operand.optString("indicator", ""));
    if (indicator == Indicator.PRICE) {
      return Operand.price();
    }
    if (operand.isNull("period")) {
      throw new IllegalArgumentException(indicator + " needs a number of days, for example "
          + indicator + "(14).");
    }
    return Operand.indicator(indicator, wholeNumber(operand.get("period"), indicator + "'s number of days"));
  }

  private static Indicator parseIndicator(String name) {
    Indicator indicator = INDICATOR_NAMES.get(lettersOnly(name));
    if (indicator == null) {
      String shown = name.isBlank() ? "that indicator" : name.strip();
      throw new IllegalArgumentException("I can't use " + shown + " yet. "
          + "I can use the price, SMA, EMA and RSI.");
    }
    return indicator;
  }

  private static Comparison parseComparison(String name) {
    String key = name.strip().equals(">") || name.strip().equals("<") ? name.strip() : lettersOnly(name);
    Comparison comparison = COMPARISON_NAMES.get(key);
    if (comparison == null) {
      throw new IllegalArgumentException("I don't know how to compare with \"" + name.strip() + "\". "
          + "I can use: crosses above, crosses below, above, below.");
    }
    return comparison;
  }

  private static List<String> parseAssumptions(JSONObject json) {
    List<String> assumptions = new ArrayList<>();
    JSONArray array = json.optJSONArray("assumptions");
    if (array != null) {
      for (int i = 0; i < array.length(); i++) {
        String text = array.optString(i, "").strip();
        if (!text.isEmpty()) {
          assumptions.add(text);
        }
      }
    }
    return assumptions;
  }

  private static Double optionalNumber(JSONObject json, String key, String what) {
    return json.isNull(key) ? null : number(json.get(key), what);
  }

  /** Accepts 5, 5.0 and "5". */
  private static double number(Object raw, String what) {
    if (raw instanceof Number) {
      return ((Number) raw).doubleValue();
    }
    try {
      return Double.parseDouble(String.valueOf(raw).strip().replace("%", ""));
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(what + " should be a number, not \"" + raw + "\".");
    }
  }

  private static int wholeNumber(Object raw, String what) {
    double value = number(raw, what);
    if (value != Math.rint(value) || Math.abs(value) > Integer.MAX_VALUE) {
      throw new IllegalArgumentException(what + " should be a whole number, not " + raw + ".");
    }
    return (int) value;
  }

  /** "crosses above", "crossesAbove", "CROSSES_ABOVE" -> "CROSSESABOVE" */
  private static String lettersOnly(String text) {
    return text.replaceAll("[^A-Za-z]", "").toUpperCase(Locale.ROOT);
  }
}