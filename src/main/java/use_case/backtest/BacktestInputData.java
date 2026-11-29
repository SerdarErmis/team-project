package use_case.backtest;

/**
 * What the user typed in the chat, e.g. "test buying wheat when SMA 20 crosses above SMA 50".
 */
public class BacktestInputData {
    private final String message;

    public BacktestInputData(String message) {
        this.message = message;
    }

    public String getMessage() { return message; }
}
