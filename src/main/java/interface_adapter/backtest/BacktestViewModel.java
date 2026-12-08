package interface_adapter.backtest;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * State of the backtest chat screen: the conversation so far, and whether the bot
 * is busy answering. The view listens for changes and redraws.
 */

public class BacktestViewModel {

  /** Fired with the new ChatMessage as the new value. */
  public static final String MESSAGE_ADDED = "messageAdded";
  /** Fired with the new Boolean as the new value. */
  public static final String THINKING = "thinking";

  static final String WELCOME = "Hi! Describe a trading strategy and I'll backtest it on past prices.\n"
      + "I can use the price, SMA, EMA and RSI, with an optional stop loss and take profit.\n"
      + "For example: \"buy wheat when the 20-day average crosses above the 50-day, "
      + "sell when it crosses below, 5% stop loss\".";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);
  private final List<ChatMessage> messages = new CopyOnWriteArrayList<>();
  private volatile boolean awaitingReply = false;

  public BacktestViewModel() {
    messages.add(ChatMessage.fromBot(WELCOME));
  }

  /** The conversation so far, oldest first. A snapshot: it won't change after you get it. */
  public List<ChatMessage> getMessages() {
    return List.copyOf(messages);
  }

  /** True while the bot is working on an answer. */
  public boolean isThinking() {
    return awaitingReply;
  }

  /** Called by the view when the user sends a message: shows it and marks the bot as busy. */
  public void addUserMessage(String text) {
    addMessage(ChatMessage.fromUser(text));
    setThinking(true);
  }

  /** Called by the presenter with the bot's answer: shows it and marks the bot as done. */
  public void addBotReply(String text, boolean isError) {
    addMessage(isError ? ChatMessage.botError(text) : ChatMessage.fromBot(text));
    setThinking(false);
  }

  private void addMessage(ChatMessage message) {
    messages.add(message);
    support.firePropertyChange(MESSAGE_ADDED, null, message);
  }

  private void setThinking(boolean newValue) {
    boolean old = awaitingReply;
    awaitingReply = newValue;
    support.firePropertyChange(THINKING, old, newValue);
  }

  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }

  public void removePropertyChangeListener(PropertyChangeListener listener) {
    support.removePropertyChangeListener(listener);
  }
}
