package use_case.backtest;

import entity.Strategy;

/**
 * Turns the user's message into a Strategy. Implemented outside the use case
 * (e.g. by an AI-backed class in data_access).
 */
public interface StrategyTranslator {

    /**
     * @param message the user's description of a strategy
     * @return the strategy it describes
     * @throws TranslationException if the message isn't a strategy we can test,
     *         or the translation service can't be reached
     */
    Strategy translate(String message) throws TranslationException;

    /**
     * Thrown when a message can't be turned into a Strategy. The message of the
     * exception is shown to the user, so it should explain what went wrong,
     * e.g. "I can't test MACD yet. I can use price, SMA, EMA and RSI."
     */
    class TranslationException extends Exception {
        private static final long serialVersionUID = 1L;

        public TranslationException(String userMessage) {
            super(userMessage);
        }

        public TranslationException(String userMessage, Throwable cause) {
            super(userMessage, cause);
        }
    }
}
