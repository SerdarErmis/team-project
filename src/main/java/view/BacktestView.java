package view;

import interface_adapter.backtest.BacktestController;
import interface_adapter.backtest.BacktestViewModel;
import interface_adapter.backtest.ChatMessage;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The Backtest tab: a chat where the user describes a strategy and the bot replies
 * with the results or with why it couldn't test it.
 *
 * Backtests call the AI and download prices, so they run on a background thread;
 * the view model's changes are applied on the JavaFX thread with Platform.runLater.
 */
public final class BacktestView extends BorderPane implements PropertyChangeListener {

    private static final Logger LOGGER = Logger.getLogger(BacktestView.class.getName());

    private final BacktestViewModel viewModel;
    private final BacktestController controller;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "backtest");
        thread.setDaemon(true);
        return thread;
    });

    private final VBox messages = new VBox();
    private final ScrollPane scroll = new ScrollPane(messages);
    private final TextField input = new TextField();
    private final Button send = new Button("Send");
    private final Label thinking = new Label("Testing your strategy... this can take a few seconds.");

    public BacktestView(BacktestViewModel viewModel, BacktestController controller) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
        this.controller = Objects.requireNonNull(controller, "controller");

        getStyleClass().add("watchlist-root");
        getStylesheets().add(Objects.requireNonNull(
            BacktestView.class.getResource("/styles/backtest.css")).toExternalForm());

        setTop(createHeader());
        setCenter(createConversation());
        setBottom(createInputRow());

        for (ChatMessage message : viewModel.getMessages()) {
            addBubble(message); // the welcome message
        }
        viewModel.addPropertyChangeListener(this);
    }

    private VBox createHeader() {
        Label heading = new Label("Backtest");
        heading.getStyleClass().add("section-heading");
        Label subtitle = new Label("Describe a trading strategy and I'll test it on past prices.");
        subtitle.getStyleClass().add("backtest-subtitle");

        VBox header = new VBox(heading, subtitle);
        header.getStyleClass().add("content-section");
        return header;
    }

    private ScrollPane createConversation() {
        messages.setId("backtest-messages");
        messages.getStyleClass().add("backtest-messages");

        scroll.getStyleClass().add("backtest-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        // Keep the newest message in view.
        messages.heightProperty().addListener((observable, oldHeight, newHeight) -> scroll.setVvalue(1.0));
        return scroll;
    }

    private VBox createInputRow() {
        input.setId("backtest-input");
        input.setPromptText("e.g. buy wheat when the 20-day average crosses above the 50-day, 5% stop loss");
        input.getStyleClass().addAll("search-bar", "backtest-input");
        input.setOnAction(event -> sendMessage());
        HBox.setHgrow(input, Priority.ALWAYS);

        send.setId("backtest-send");
        send.getStyleClass().add("watchlist-action");
        send.setOnAction(event -> sendMessage());

        thinking.setId("backtest-thinking");
        thinking.getStyleClass().add("backtest-thinking");
        thinking.setVisible(false);
        thinking.managedProperty().bind(thinking.visibleProperty());

        HBox row = new HBox(input, send);
        row.getStyleClass().add("backtest-input-row");
        VBox bottom = new VBox(thinking, row);
        bottom.getStyleClass().add("backtest-bottom");
        return bottom;
    }

    private void sendMessage() {
        String text = input.getText().strip();
        if (text.isEmpty() || viewModel.isThinking()) {
            return;
        }
        input.clear();
        viewModel.addUserMessage(text);
        worker.submit(() -> {
            try {
                controller.execute(text);
            } catch (RuntimeException e) {
                // The use case reports every expected problem itself; this only catches bugs,
                // so the chat doesn't stay stuck on "Testing your strategy...".
                LOGGER.log(Level.SEVERE, "Backtest failed unexpectedly", e);
                viewModel.addBotReply("Something went wrong while testing that strategy. Please try again.", true);
            }
        });
    }

    /** Called by the view model, possibly from the background thread. */
    @Override
    public void propertyChange(PropertyChangeEvent event) {
        Platform.runLater(() -> {
            if (BacktestViewModel.MESSAGE_ADDED.equals(event.getPropertyName())) {
                addBubble((ChatMessage) event.getNewValue());
            } else if (BacktestViewModel.THINKING.equals(event.getPropertyName())) {
                boolean busy = (Boolean) event.getNewValue();
                thinking.setVisible(busy);
                input.setDisable(busy);
                send.setDisable(busy);
                if (!busy) {
                    input.requestFocus();
                }
            }
        });
    }

    private void addBubble(ChatMessage message) {
        Label bubble = new Label(message.getText());
        bubble.setWrapText(true);
        bubble.maxWidthProperty().bind(scroll.widthProperty().multiply(0.72));
        bubble.getStyleClass().add("chat-bubble");
        if (message.isFromUser()) {
            bubble.getStyleClass().add("user-bubble");
        } else if (message.isError()) {
            bubble.getStyleClass().add("error-bubble");
        } else {
            bubble.getStyleClass().add("bot-bubble");
        }

        HBox line = new HBox(bubble);
        line.setAlignment(message.isFromUser() ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        messages.getChildren().add(line);
    }

    /** Stops the background thread; called when the app closes. */
    public void shutdown() {
        viewModel.removePropertyChangeListener(this);
        worker.shutdownNow();
    }
}