package view;

import interface_adapter.watchlist.WatchlistController;
import interface_adapter.watchlist.WatchlistState;
import interface_adapter.watchlist.WatchlistViewModel;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class PricesView extends BorderPane implements PropertyChangeListener {
    public static class Candle {
        public final double open;
        public final double high;
        public final double low;
        public final double close;

        public Candle(double open, double high,
                      double low, double close) {
            this.open = open;
            this.high = high;
            this.low = low;
            this.close = close;
        }
    }

    private final ListView<CommodityRow> commodityList = new ListView<>();
    private final Label listPlaceholder =
            new Label("No matching commodities");
    private final PriceHistoryPane history = new PriceHistoryPane();
    private final Button addButton = new Button("Add to Watchlist");
    private Set<String> savedTickers = Set.of();
    private Consumer<String> searchHandler = query -> {};
    private Consumer<String> selectionHandler = ticker -> {};
    private boolean updatingCommodityRows = false;

    public PricesView() {
        this(ticker -> {});
    }

    public PricesView(WatchlistViewModel model, WatchlistController controller) {
        this(controller::execute);
        model.addPropertyChangeListener(this);
    }

    private PricesView(Consumer<String> requestDetails) {
        getStyleClass().add("watchlist-root");
        HBox content = new HBox(20, createSidebar(), history);
        content.setPadding(new Insets(10, 16, 16, 16));
        HBox.setHgrow(history, Priority.ALWAYS);
        setCenter(content);

        commodityList.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            updateAddButton(selected);
            if (selected != null && !updatingCommodityRows) {
                history.setHeading(selected.name + " / " + selected.ticker);
                history.showQuote(selected.price);
                selectionHandler.accept(selected.ticker);
                requestDetails.accept(selected.ticker);
            }
        });
    }

    private VBox createSidebar() {
        commodityList.setCellFactory(list -> new CommodityListCell());
        commodityList.setFixedCellSize(44);
        commodityList.getStyleClass().add("commodity-list");
        commodityList.setPlaceholder(listPlaceholder);
        addButton.setId("add-to-watchlist");
        addButton.getStyleClass().add("watchlist-action");
        addButton.setMaxWidth(Double.MAX_VALUE);
        addButton.setDisable(true);
        VBox sidebar = new VBox(8, createSearchBox(), commodityList, addButton);
        sidebar.setMinWidth(320);
        sidebar.setPrefWidth(485);
        sidebar.setMaxWidth(485);
        VBox.setVgrow(commodityList, Priority.ALWAYS);
        return sidebar;
    }

    private StackPane createSearchBox() {
        TextField search = new TextField();
        search.setPromptText("Enter Commodity Name");
        search.getStyleClass().add("search-bar");
        search.textProperty().addListener((obs, old, query) -> searchHandler.accept(query));

        Label icon = new Label("⌕");
        icon.getStyleClass().add("search-icon");
        icon.setMouseTransparent(true);
        StackPane.setAlignment(icon, Pos.CENTER_RIGHT);
        StackPane.setMargin(icon, new Insets(0, 12, 0, 0));
        return new StackPane(search, icon);
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        if (!"state".equals(event.getPropertyName())) {
            return;
        }
        WatchlistState state = (WatchlistState) event.getNewValue();
        if (Platform.isFxApplicationThread()) {
            updateDetails(state);
        } else {
            Platform.runLater(() -> updateDetails(state));
        }
    }

    private void updateDetails(WatchlistState state) {
        CommodityRow selected = commodityList.getSelectionModel().getSelectedItem();
        if (selected != null && selected.ticker.equals(state.ticker)) {
            history.showDetails(state);
        }
    }

    public void setCommodities(List<CommodityRow> rows) {
        CommodityRow selected =
                commodityList.getSelectionModel().getSelectedItem();

        String selectedTicker =
                selected == null ? null : selected.ticker;

        updatingCommodityRows = true;

        try {
            commodityList.getItems().setAll(rows);
            commodityList.getSelectionModel().clearSelection();

            if (selectedTicker != null) {
                for (CommodityRow row : rows) {
                    if (row.ticker.equals(selectedTicker)) {
                        commodityList.getSelectionModel().select(row);
                        break;
                    }
                }
            }
        } finally {
            updatingCommodityRows = false;
        }

        CommodityRow current =
                commodityList.getSelectionModel().getSelectedItem();

        history.showQuote(current == null ? "" : current.price);
    }

    public void setOnAddToWatchlist(Consumer<String> handler) {
        addButton.setOnAction(event -> {
            CommodityRow selected = commodityList.getSelectionModel().getSelectedItem();
            if (selected != null && !savedTickers.contains(selected.ticker)) {
                handler.accept(selected.ticker);
            }
        });
    }

    void setSavedTickers(Set<String> tickers) {
        savedTickers = Set.copyOf(tickers);
        updateAddButton(commodityList.getSelectionModel().getSelectedItem());
    }

    private void updateAddButton(CommodityRow selected) {
        boolean saved = selected != null && savedTickers.contains(selected.ticker);
        addButton.setText(saved ? "In Watchlist" : "Add to Watchlist");
        addButton.setDisable(selected == null || saved);
    }

    public void setListPlaceholder(String message) {
        listPlaceholder.setText(message);
    }

    public void selectCommodity(String ticker) {
        for (CommodityRow row : commodityList.getItems()) {
            if (row.ticker.equals(ticker)) {
                commodityList.getSelectionModel().select(row);
                return;
            }
        }
    }

    public void setPriceHistory(List<Candle> candles) {
        history.setCandles(candles);
    }

    public void setPriceHistoryMessage(String message) {
        history.setEmptyMessage(message);
    }

    public void setChartVisible(boolean visible) {
        history.setVisible(visible);
        history.setManaged(visible);
    }

    public void setOnSearch(Consumer<String> handler) {
        searchHandler = handler;
    }

    public void setOnCommoditySelected(Consumer<String> handler) {
        selectionHandler = handler;
    }

    public void setOnTimeRangeSelected(Consumer<String> handler) {
        history.setOnRangeSelected(handler);
    }
}
