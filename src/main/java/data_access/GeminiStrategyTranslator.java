package data_access;

import entity.CommodityCatalog;
import entity.Strategy;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.backtest.StrategyTranslator;
import use_case.backtest.TranslationException;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Turns the user's chat message into a Strategy using Google's Gemini API.
 *
 * It sends the message together with the instructions in
 * resources/prompts/strategy_prompt.txt, asks for a JSON answer, and hands
 * that answer to StrategyJsonParser. Every failure (no key, no internet,
 * quota reached...) becomes a TranslationException the bot can show the user.
 *
 * Gemini sometimes answers "overloaded" (503) or "too many requests" (429) for a
 * moment; those requests are retried after 1 and then 3 seconds before giving up.
 * Every failure is also printed to the console with Gemini's own explanation.
 */
public class GeminiStrategyTranslator implements StrategyTranslator {
  private static final String PARTS_KEY = "parts";


  /** Free-tier, stable, fast model. Can be overridden with the GEMINI_MODEL environment variable. */
  public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";

  static final URI DEFAULT_ENDPOINT = URI.create("https://generativelanguage.googleapis.com/v1beta/models/");
  static final String PROMPT_RESOURCE = "/prompts/strategy_prompt.txt";
  static final int MAX_MESSAGE_LENGTH = 2000;
  /** Waits before each retry of a temporary error (Google's advice for 429/500/503). */
  static final long[] DEFAULT_RETRY_DELAYS_MILLIS = {1000, 3000};

  private static final Logger LOGGER = Logger.getLogger(GeminiStrategyTranslator.class.getName());

  private final HttpClient client;
  private final URI endpoint;
  private final String apiKey;
  private final String model;
  private final String systemPrompt;
  private final StrategyJsonParser parser;
  private final long[] retryDelaysMillis;

  /**
   * @param apiKey your Gemini API key (from the GEMINI_API_KEY environment variable); may be null,
   *               in which case every message gets a "not set up" reply instead of crashing the app
   * @param model  the Gemini model to use, or null for DEFAULT_MODEL
   */
  public GeminiStrategyTranslator(String apiKey, String model) {
    this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
        DEFAULT_ENDPOINT, apiKey, model, loadPrompt(), new StrategyJsonParser(),
        DEFAULT_RETRY_DELAYS_MILLIS);
  }

  /** Lets tests point the translator at a fake server, and retry without waiting. */
  GeminiStrategyTranslator(HttpClient client, URI endpoint, String apiKey, String model,
                           String systemPrompt, StrategyJsonParser parser, long[] retryDelaysMillis) {
    this.client = Objects.requireNonNull(client);
    this.endpoint = Objects.requireNonNull(endpoint);
    this.apiKey = apiKey == null ? "" : apiKey.strip();
    this.model = model == null || model.isBlank() ? DEFAULT_MODEL : model.strip();
    this.systemPrompt = Objects.requireNonNull(systemPrompt);
    this.parser = Objects.requireNonNull(parser);
    this.retryDelaysMillis = retryDelaysMillis.clone();
  }

  @Override
  public Strategy translate(String message) throws TranslationException {
    if (apiKey.isEmpty()) {
      throw new TranslationException("The AI isn't set up yet: the GEMINI_API_KEY environment variable "
          + "is missing. See the README for how to add your key.");
    }
    if (message.length() > MAX_MESSAGE_LENGTH) {
      throw new TranslationException("That message is too long. Please describe your strategy in fewer "
          + "than " + MAX_MESSAGE_LENGTH + " characters.");
    }

    String body = requestBody(message);
    HttpResponse<String> response = send(body);
    for (int retry = 0; isTemporary(response.statusCode()) && retry < retryDelaysMillis.length; retry++) {
      log(response, "retrying in " + retryDelaysMillis[retry] + " ms");
      pause(retryDelaysMillis[retry]);
      response = send(body);
    }
    if (response.statusCode() != 200) {
      log(response, "giving up");
      throw new TranslationException(errorMessage(response.statusCode(), response.body()));
    }
    return parser.parse(answerText(response.body()));
  }

  /** Errors that usually go away if you try again a moment later. */
  static boolean isTemporary(int status) {
    return status == 429 || status == 500 || status == 502 || status == 503 || status == 504;
  }

  private void log(HttpResponse<String> response, String whatNext) {
    if (!LOGGER.isLoggable(Level.WARNING)) {
      return;
    }
    String detail = response.body() == null ? "" : response.body().strip();
    if (detail.length() > 500) {
      detail = detail.substring(0, 500) + "...";
    }
    LOGGER.log(Level.WARNING, "Gemini ({0}) answered HTTP {1}, {2}{3}",
        new Object[]{model, Integer.toString(response.statusCode()), whatNext,
            detail.isEmpty() ? "" : ": " + detail});
  }

  private static void pause(long millis) throws TranslationException {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new TranslationException("The request to the AI was interrupted. Please try again.", e);
    }
  }

  // ---------- the request ----------

  private String requestBody(String message) {
    JSONObject body = new JSONObject();
    body.put("systemInstruction", new JSONObject()
        .put(PARTS_KEY, new JSONArray().put(new JSONObject().put("text", systemPrompt))));
    body.put("contents", new JSONArray().put(new JSONObject()
        .put("role", "user")
        .put(PARTS_KEY, new JSONArray().put(new JSONObject().put("text", message)))));
    // Ask for JSON only. (Gemini 3.x ignores temperature, so the prompt's rules keep answers consistent.)
    body.put("generationConfig", new JSONObject().put("responseMimeType", "application/json"));
    return body.toString();
  }

  private HttpResponse<String> send(String body) throws TranslationException {
    // Built as text: URI.resolve would read "gemini-...:generateContent" as a scheme like "https:".
    URI url = URI.create(endpoint.toString() + model + ":generateContent");
    HttpRequest request = HttpRequest.newBuilder(url)
        .header("Content-Type", "application/json")
        .header("x-goog-api-key", apiKey)
        .timeout(Duration.ofSeconds(30))
        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
        .build();
    try {
      return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    } catch (IOException e) {
      LOGGER.log(Level.WARNING, e, () -> "Could not reach Gemini (" + model + ")");
      throw new TranslationException("I couldn't reach the AI. Check your internet connection and try again.", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new TranslationException("The request to the AI was interrupted. Please try again.", e);
    }
  }

  // ---------- the response ----------

  /** The model's answer: the text of its first candidate, without any "thinking" parts. */
  static String answerText(String responseBody) throws TranslationException {
    try {
      JSONObject json = new JSONObject(responseBody);
      JSONArray candidates = json.optJSONArray("candidates");
      if (candidates == null || candidates.isEmpty()) {
        throw new TranslationException("The AI wouldn't answer that message. Try describing your strategy differently.");
      }
      JSONArray parts = candidates.getJSONObject(0).optJSONObject("content") == null ? null
          : candidates.getJSONObject(0).getJSONObject("content").optJSONArray(PARTS_KEY);
      StringBuilder text = new StringBuilder();
      for (int i = 0; parts != null && i < parts.length(); i++) {
        JSONObject part = parts.getJSONObject(i);
        if (!part.optBoolean("thought", false)) {
          text.append(part.optString("text", ""));
        }
      }
      if (text.toString().isBlank()) {
        throw new TranslationException("The AI wouldn't answer that message. Try describing your strategy differently.");
      }
      return text.toString();
    } catch (JSONException e) {
      throw new TranslationException("The AI sent back an answer I couldn't read. Please try again.", e);
    }
  }

  /** A sentence the user can act on, for each kind of error Gemini returns. */
  static String errorMessage(int status, String responseBody) {
    String detail = "";
    try {
      JSONObject error = new JSONObject(responseBody).optJSONObject("error");
      detail = error == null ? "" : error.optString("message", "");
    } catch (JSONException ignored) {
      // not JSON; fall back to the status code alone
    }

    if ((status == 400 && detail.toLowerCase(Locale.ROOT).contains("api key")) || status == 401 || status == 403) {
      return "The Gemini API key was refused. Check that GEMINI_API_KEY is set to a valid key.";
    }
    if (status == 404) {
      return "The AI model wasn't found. Check the GEMINI_MODEL setting, or remove it to use "
          + DEFAULT_MODEL + ".";
    }
    if (status == 429) {
      return "The AI is getting too many requests right now (free tier limit). Wait a minute and try again.";
    }
    if (status >= 500) {
      return "The AI service is having trouble right now. Please try again in a moment.";
    }
    return "The AI couldn't handle that request (error " + status + "). Please try rephrasing your strategy.";
  }

  // ---------- the prompt ----------

  /** Reads strategy_prompt.txt and fills in the list of commodities the app has data for. */
  static String loadPrompt() {
    try (InputStream in = GeminiStrategyTranslator.class.getResourceAsStream(PROMPT_RESOURCE)) {
      if (in == null) {
        throw new IllegalStateException("Missing resource " + PROMPT_RESOURCE);
      }
      String template = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      String commodities = CommodityCatalog.getAll().stream()
          .map(c -> "- " + c.getId() + ": " + c.getName())
          .collect(Collectors.joining("\n"));
      return template.replace("{{COMMODITIES}}", commodities);
    } catch (IOException e) {
      throw new IllegalStateException("Could not read " + PROMPT_RESOURCE, e);
    }
  }
}