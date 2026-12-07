package interface_adapter.backtest;

import use_case.backtest.BacktestInputBoundary;
import use_case.backtest.BacktestInputData;

/**
 * Passes the user's chat message to the backtest use case.
 */

public class BacktestController {
  private final BacktestInputBoundary interactor;

  public BacktestController(BacktestInputBoundary interactor) {
    this.interactor = interactor;
  }

  public void execute(String message) {
    interactor.execute(new BacktestInputData(message));
  }
}
