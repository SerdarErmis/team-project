package interface_adapter.backtest;


import java.util.Objects;

/**
 * One message in the backtest chat: who sent it and what it says.
 */

public class ChatMessage {
  public enum Sender { USER, BOT }

  private final Sender sender;
  private final String text;
  private final boolean error;

  private ChatMessage(Sender sender, String text, boolean error) {
    this.sender = Objects.requireNonNull(sender, "sender");
    this.text = Objects.requireNonNull(text, "text");
    this.error = error;
  }

  public static ChatMessage fromUser(String text) {
    return new ChatMessage(Sender.USER, text, false);
  }

  public static ChatMessage fromBot(String text) {
    return new ChatMessage(Sender.BOT, text, false);
  }

  /** A bot message saying something went wrong, so the view can style it differently. */
  public static ChatMessage botError(String text) {
    return new ChatMessage(Sender.BOT, text, true);
  }

  public Sender getSender() { return sender; }
  public String getText() { return text; }
  public boolean isError() { return error; }
  public boolean isFromUser() { return sender == Sender.USER; }
}
