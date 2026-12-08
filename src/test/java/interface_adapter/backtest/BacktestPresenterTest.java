package interface_adapter.backtest;

import org.junit.Test;
import use_case.backtest.BacktestOutputData;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BacktestPresenterTest {

  private static BacktestOutputData output(List<String> exitRules, Double stopLoss, Double takeProfit,
                                           List<String> assumptions, int years,
                                           double totalReturn, double buyAndHold, double drawdown,
                                           int trades, double winRate) {
    BacktestOutputData.StrategySummary summary = new BacktestOutputData.StrategySummary("ZW", years,
        List.of("SMA(20) crosses above SMA(50)"), exitRules, stopLoss, takeProfit, assumptions);
    BacktestOutputData.Performance performance = new BacktestOutputData.Performance(
        LocalDate.of(2021, 1, 4), LocalDate.of(2025, 11, 21),
        totalReturn, buyAndHold, drawdown, trades, winRate);
    return new BacktestOutputData(summary, performance);
  }

  private static ChatMessage lastReply(BacktestViewModel viewModel) {
    List<ChatMessage> messages = viewModel.getMessages();
    return messages.get(messages.size() - 1);
  }

  @Test
  public void successReplyListsRulesAndResults() {
    BacktestViewModel viewModel = new BacktestViewModel();
    new BacktestPresenter(viewModel).prepareSuccessView(output(
        List.of("SMA(20) crosses below SMA(50)"), 5.0, null, List.of("Long only"), 5,
        18.4, -6.2, 12.7, 14, 100.0 * 6 / 14));

    ChatMessage reply = lastReply(viewModel);
    assertFalse(reply.isFromUser());
    assertFalse(reply.isError());
    assertEquals("Here's how I understood your strategy for ZW:\n"
        + "• Buy when: SMA(20) crosses above SMA(50)\n"
        + "• Sell when: SMA(20) crosses below SMA(50), or the price falls 5% below the buy price (stop loss)\n"
        + "• Assumptions: Long only\n"
        + "\n"
        + "Results from 2021-01-04 to 2025-11-21 (5 years of daily prices):\n"
        + "Total return:  +18.4%\n"
        + "Buy and hold:  -6.2%\n"
        + "Max drawdown:  12.7%\n"
        + "Trades:        14 (43% profitable)\n"
        + "\n"
        + "The strategy beat buy and hold by 24.6 percentage points.", reply.getText());
  }

  @Test
  public void noTradesSaysSoInsteadOfShowingEmptyNumbers() {
    BacktestViewModel viewModel = new BacktestViewModel();
    new BacktestPresenter(viewModel).prepareSuccessView(output(
        List.of(), null, 10.0, List.of(), 1, 0, -3.04, 0, 0, 0));

    String text = lastReply(viewModel).getText();
    assertTrue(text, text.contains("• Sell when: the price rises 10% above the buy price (take profit)\n"));
    assertFalse(text, text.contains("Assumptions"));
    assertTrue(text, text.contains("(1 year of daily prices)"));
    assertTrue(text, text.contains("never completed a trade"));
    assertTrue(text, text.contains("Buy and hold:  -3%"));
    assertFalse(text, text.contains("Total return"));
  }

  @Test
  public void roundingAndTies() {
    BacktestViewModel viewModel = new BacktestViewModel();
    new BacktestPresenter(viewModel).prepareSuccessView(output(
        List.of("RSI(14) above 70"), 2.5, null, List.of(), 5, -0.04, 0.0, 2.25, 3, 100.0 / 3));

    String text = lastReply(viewModel).getText();
    assertTrue(text, text.contains("falls 2.5% below"));
    assertTrue(text, text.contains("Total return:  0%"));
    assertTrue(text, text.contains("Max drawdown:  2.3%"));
    assertTrue(text, text.contains("3 (33% profitable)"));
    assertTrue(text, text.endsWith("The strategy did about the same as buy and hold."));
  }

  @Test
  public void worseThanBuyAndHold() {
    BacktestViewModel viewModel = new BacktestViewModel();
    new BacktestPresenter(viewModel).prepareSuccessView(output(
        List.of("RSI(14) above 70"), null, null, List.of(), 5, -8.3, 59.0, 36.2, 17, 24));

    assertTrue(lastReply(viewModel).getText().endsWith("did worse than buy and hold by 67.3 percentage points."));
  }

  @Test
  public void failureIsAnErrorBubbleWithTheMessageAsIs() {
    BacktestViewModel viewModel = new BacktestViewModel();
    new BacktestPresenter(viewModel).prepareFailView("I can't test MACD yet.");

    ChatMessage reply = lastReply(viewModel);
    assertTrue(reply.isError());
    assertEquals("I can't test MACD yet.", reply.getText());
  }

  @Test
  public void viewModelTracksThinkingAndFiresEventsInOrder() {
    BacktestViewModel viewModel = new BacktestViewModel();
    List<String> events = new ArrayList<>();
    viewModel.addPropertyChangeListener(e -> events.add(e.getPropertyName()));

    assertEquals(1, viewModel.getMessages().size()); // the welcome message
    viewModel.addUserMessage("golden cross on wheat");
    assertTrue(viewModel.isThinking());
    new BacktestPresenter(viewModel).prepareFailView("oops");
    assertFalse(viewModel.isThinking());

    assertEquals(List.of(BacktestViewModel.MESSAGE_ADDED, BacktestViewModel.THINKING,
        BacktestViewModel.MESSAGE_ADDED, BacktestViewModel.THINKING), events);
    assertEquals(3, viewModel.getMessages().size());
    assertTrue(viewModel.getMessages().get(1).isFromUser());
  }
}