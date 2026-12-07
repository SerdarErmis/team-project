package data_access;

import com.sun.net.httpserver.HttpServer;
import entity.Strategy;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import use_case.backtest.StrategyTranslator.TranslationException;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Tests the translator against a fake Gemini server running on this computer,
 * so no API key or internet connection is needed.
 */
public class GeminiStrategyTranslatorTest {

  private static final String STRATEGY_JSON = "{\"ticker\":\"ZW\",\"years\":3,"
      + "\"entry\":[{\"left\":{\"indicator\":\"SMA\",\"period\":20},\"comparison\":\"CROSSES_ABOVE\","
      + "\"right\":{\"indicator\":\"SMA\",\"period\":50}}],\"exit\":[],\"stopLossPercent\":5,"
      + "\"takeProfitPercent\":null,\"assumptions\":[]}";

  private HttpServer server;
  private URI endpoint;

  // What the fake server received and what it answers
  private String receivedPath;
  private String receivedKey;
  private JSONObject receivedBody;
  private int status;
  private String reply;
  /** Statuses to answer before the normal status/reply, one per request (to test retries). */
  private final java.util.ArrayDeque<Integer> firstStatuses = new java.util.ArrayDeque<>();
  private int requests;

  @Before
  public void startFakeGemini() throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", exchange -> {
      receivedPath = exchange.getRequestURI().getPath();
      receivedKey = exchange.getRequestHeaders().getFirst("x-goog-api-key");
      receivedBody = new JSONObject(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
      requests++;
      Integer early = firstStatuses.poll();
      byte[] bytes = (early == null ? reply : "{\"error\":{\"code\":" + early + ",\"message\":\"busy\"}}")
          .getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(early == null ? status : early, bytes.length);
      try (OutputStream out = exchange.getResponseBody()) {
        out.write(bytes);
      }
    });
    server.start();
    endpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta/models/");
  }

  @After
  public void stopFakeGemini() {
    server.stop(0);
  }

  private GeminiStrategyTranslator translator(String apiKey) {
    return new GeminiStrategyTranslator(HttpClient.newHttpClient(), endpoint, apiKey, null,
        "SYSTEM PROMPT", new StrategyJsonParser(), new long[]{0, 0});
  }

  /** A successful Gemini response whose answer is the given text. */
  private void answer(String... partsText) {
    JSONArray parts = new JSONArray();
    for (String text : partsText) {
      parts.put(new JSONObject().put("text", text));
    }
    status = 200;
    reply = new JSONObject().put("candidates", new JSONArray().put(new JSONObject()
        .put("content", new JSONObject().put("role", "model").put("parts", parts))
        .put("finishReason", "STOP"))).toString();
  }

  private String failureMessage(String apiKey, String message) {
    return assertThrows(TranslationException.class, () -> translator(apiKey).translate(message)).getMessage();
  }

  // ---------- the request ----------

  @Test
  public void sendsMessageAndPromptToTheRightModelWithTheKey() throws TranslationException {
    answer(STRATEGY_JSON);
    translator("my-key").translate("golden cross on wheat");

    assertEquals("/v1beta/models/" + GeminiStrategyTranslator.DEFAULT_MODEL + ":generateContent", receivedPath);
    assertEquals("my-key", receivedKey);
    assertEquals("SYSTEM PROMPT", receivedBody.getJSONObject("systemInstruction")
        .getJSONArray("parts").getJSONObject(0).getString("text"));
    JSONObject content = receivedBody.getJSONArray("contents").getJSONObject(0);
    assertEquals("user", content.getString("role"));
    assertEquals("golden cross on wheat", content.getJSONArray("parts").getJSONObject(0).getString("text"));
    assertEquals("application/json",
        receivedBody.getJSONObject("generationConfig").getString("responseMimeType"));
  }

  @Test
  public void customModelIsUsedInTheUrl() throws TranslationException {
    answer(STRATEGY_JSON);
    new GeminiStrategyTranslator(HttpClient.newHttpClient(), endpoint, "k", "gemini-3.8-flash",
        "P", new StrategyJsonParser(), new long[]{0, 0}).translate("x");
    assertEquals("/v1beta/models/gemini-3.8-flash:generateContent", receivedPath);
  }

  // ---------- good answers ----------

  @Test
  public void turnsTheAnswerIntoAStrategy() throws TranslationException {
    answer(STRATEGY_JSON);
    Strategy s = translator("k").translate("x");

    assertEquals("ZW", s.getTicker());
    assertEquals(3, s.getYears());
    assertEquals("SMA(20) crosses above SMA(50)", s.getEntryConditions().get(0).toString());
    assertEquals(5.0, s.getStopLossPercent(), 0);
  }

  @Test
  public void skipsThinkingPartsAndJoinsTheRest() throws TranslationException {
    JSONArray parts = new JSONArray()
        .put(new JSONObject().put("text", "Let me think about moving averages...").put("thought", true))
        .put(new JSONObject().put("text", STRATEGY_JSON.substring(0, 40)).put("thoughtSignature", "abc"))
        .put(new JSONObject().put("text", STRATEGY_JSON.substring(40)));
    status = 200;
    reply = new JSONObject().put("candidates", new JSONArray().put(new JSONObject()
        .put("content", new JSONObject().put("parts", parts)))).toString();

    assertEquals("ZW", translator("k").translate("x").getTicker());
  }

  @Test
  public void errorFromTheModelIsShownToTheUser() {
    answer("{\"error\":\"I can't test short selling yet.\"}");
    assertEquals("I can't test short selling yet.", failureMessage("k", "short wheat"));
  }

  // ---------- problems ----------

  @Test
  public void missingKeyExplainsHowToFixItWithoutCallingGemini() {
    receivedPath = null;
    assertTrue(failureMessage(null, "x").contains("GEMINI_API_KEY"));
    assertTrue(failureMessage("  ", "x").contains("GEMINI_API_KEY"));
    assertNull(receivedPath);
  }

  @Test
  public void tooLongMessageIsRefusedWithoutCallingGemini() {
    receivedPath = null;
    String longMessage = "a".repeat(GeminiStrategyTranslator.MAX_MESSAGE_LENGTH + 1);
    assertTrue(failureMessage("k", longMessage).startsWith("That message is too long"));
    assertNull(receivedPath);
  }

  @Test
  public void overloadedThenOkIsRetried() throws TranslationException {
    answer(STRATEGY_JSON);
    firstStatuses.add(503);
    firstStatuses.add(429);

    assertEquals("ZW", translator("k").translate("x").getTicker());
    assertEquals(3, requests); // 503, 429, then the real answer
  }

  @Test
  public void givesUpAfterTwoRetries() {
    status = 503;
    reply = "{\"error\":{\"code\":503,\"message\":\"The model is overloaded.\",\"status\":\"UNAVAILABLE\"}}";

    assertTrue(failureMessage("k", "x").contains("having trouble"));
    assertEquals(3, requests); // first try + 2 retries
  }

  @Test
  public void badKeyIsNotRetried() {
    status = 400;
    reply = "{\"error\":{\"code\":400,\"message\":\"API key not valid.\",\"status\":\"INVALID_ARGUMENT\"}}";

    assertTrue(failureMessage("bad", "x").startsWith("The Gemini API key was refused"));
    assertEquals(1, requests);
  }

  @Test
  public void httpErrorsBecomeHelpfulMessages() {
    status = 400;
    reply = "{\"error\":{\"code\":400,\"message\":\"API key not valid. Please pass a valid API key.\","
        + "\"status\":\"INVALID_ARGUMENT\"}}";
    assertTrue(failureMessage("bad", "x").startsWith("The Gemini API key was refused"));

    status = 429;
    reply = "{\"error\":{\"code\":429,\"message\":\"Quota exceeded\",\"status\":\"RESOURCE_EXHAUSTED\"}}";
    assertTrue(failureMessage("k", "x").contains("too many requests"));

    status = 503;
    reply = "{\"error\":{\"code\":503,\"message\":\"The model is overloaded.\",\"status\":\"UNAVAILABLE\"}}";
    assertTrue(failureMessage("k", "x").contains("having trouble"));

    status = 404;
    reply = "not json at all";
    assertTrue(failureMessage("k", "x").startsWith("The AI model wasn't found"));
  }

  @Test
  public void blockedOrEmptyAnswer() {
    status = 200;
    reply = "{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}";
    assertTrue(failureMessage("k", "x").startsWith("The AI wouldn't answer"));

    answer("   ");
    assertTrue(failureMessage("k", "x").startsWith("The AI wouldn't answer"));
  }

  @Test
  public void noConnectionBecomesAFriendlyMessage() {
    server.stop(0); // nothing is listening anymore
    assertTrue(failureMessage("k", "x").startsWith("I couldn't reach the AI"));
  }

  // ---------- the real prompt file ----------

  @Test
  public void promptFileListsEveryCommodity() {
    String prompt = GeminiStrategyTranslator.loadPrompt();
    assertFalse(prompt.contains("{{COMMODITIES}}"));
    for (String line : new String[]{"- ZW: Chicago Wheat", "- ZC: Corn", "- ZS: Soybeans", "- ZO: Oats",
        "- ZR: Rough Rice", "- KE: Kansas City Wheat", "- ZM: Soybean Meal", "- ZL: Soybean Oil"}) {
      assertTrue(line, prompt.contains(line));
    }
  }
}