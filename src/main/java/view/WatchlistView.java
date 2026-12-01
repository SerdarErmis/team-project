package view;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class WatchlistView extends VBox {
    private final ObservableList<CommodityRow> savedRows = FXCollections.observableArrayList();
    private final FilteredList<CommodityRow> matches = new FilteredList<>(savedRows);
    private final ListView<CommodityRow> list = new ListView<>(matches);
    private final Label placeholder = new Label();
    private final Button removeButton = new Button("Remove from Watchlist");

    public WatchlistView() {
        super(8);
        getStyleClass().add("watchlist-root");
        setPadding(new Insets(10, 16, 16, 16));

        TextField search = new TextField();
        search.setPromptText("Search your watchlist");
        search.getStyleClass().add("search-bar");
        search.textProperty().addListener((obs, old, text) -> {
            String query = text.strip().toLowerCase(Locale.ROOT);
            matches.setPredicate(row -> row.matches(query));
        });
        HBox.setHgrow(search, Priority.ALWAYS);

        list.getStyleClass().add("commodity-list");
        list.setCellFactory(view -> new CommodityListCell());
        list.setFixedCellSize(44);
        list.setPlaceholder(placeholder);
        VBox.setVgrow(list, Priority.ALWAYS);
        removeButton.setId("remove-from-watchlist");
        removeButton.getStyleClass().add("watchlist-action");
        removeButton.disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull());

        getChildren().addAll(new HBox(8, search, removeButton), list);
        setCommodities(List.of());
    }

    void setCommodities(List<CommodityRow> rows) {
        CommodityRow selected = list.getSelectionModel().getSelectedItem();
        savedRows.setAll(rows);
        list.getSelectionModel().clearSelection();
        if (selected != null) {
            matches.stream().filter(row -> row.ticker.equals(selected.ticker)).findFirst()
                    .ifPresent(row -> list.getSelectionModel().select(row));
        }
        placeholder.setText(rows.isEmpty()
                ? "Add commodities from Prices to start your watchlist."
                : "No matching saved commodities");
    }

    public void setOnRemoveFromWatchlist(Consumer<String> handler) {
        removeButton.setOnAction(event -> {
            CommodityRow selected = list.getSelectionModel().getSelectedItem();
            if (selected != null) {
                handler.accept(selected.ticker);
            }
        });
    }
}
