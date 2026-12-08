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
}
