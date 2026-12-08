package use_case.backtest;

/**
 * Thrown when a message can't be turned into a Strategy. The message of the
 * exception is shown to the user, so it should explain what went wrong,
 * e.g. "I can't test MACD yet. I can use price, SMA, EMA and RSI."
 */
public class TranslationException extends Exception {
    private static final long serialVersionUID = 1L;

    public TranslationException(String userMessage) {
        super(userMessage);
    }

    public TranslationException(String userMessage, Throwable cause) {
        super(userMessage, cause);
    }
}
