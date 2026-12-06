package view;

import entity.WeatherLocation;
import javafx.scene.control.ListCell;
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

    private final ObservableList<WeatherLocation> cities = FXCollections.observableArrayList();
    private final FilteredList<WeatherLocation> matchingCities = new FilteredList<>(cities);
    private final ListView<WeatherLocation> cityList = new ListView<>(matchingCities);
    private final Label cityPlaceholder = new Label();
    private final Button removeCity = new Button("Remove city");
    private final Button viewWeather = new Button("View weather");

    public WatchlistView() {
        super(8);
        getStyleClass().add("watchlist-root");
        setPadding(new Insets(10, 16, 16, 16));

        TextField search = new TextField();
        search.setPromptText("Search your watchlist");
        search.getStyleClass().add("search-bar");
        search.textProperty().addListener((obs, old, text) -> {
            String query = text.strip().toLowerCase(Locale.ROOT);
            matchingCities.setPredicate(city -> cityLabel(city).toLowerCase(Locale.ROOT).contains(query));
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

        cityList.setId("saved-cities");
        cityList.setPlaceholder(cityPlaceholder);
        setCities(List.of());
        cityList.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(WeatherLocation city, boolean empty) {
                super.updateItem(city, empty);
                setText(empty || city == null ? null : cityLabel(city));
            }
        });
        removeCity.setId("remove-city");
        viewWeather.setId("view-city-weather");
        removeCity.disableProperty().bind(cityList.getSelectionModel().selectedItemProperty().isNull());
        viewWeather.disableProperty().bind(cityList.getSelectionModel().selectedItemProperty().isNull());
        VBox.setVgrow(cityList, Priority.ALWAYS);
        getChildren().addAll(new HBox(8, search, removeButton), new Label("Commodities"), list,
                new HBox(8, new Label("Cities"), viewWeather, removeCity), cityList);
        setCommodities(List.of());
    }

    private static String cityLabel(WeatherLocation city) {
        return city.getName() + ", " + city.getCountry();
    }

    void setCities(List<WeatherLocation> locations) {
        cityPlaceholder.setText(locations.isEmpty() ? "Add cities from Weather to track them here."
                : "No matching saved cities");
        cities.setAll(locations);
        cityList.getSelectionModel().clearSelection();
    }

    public void setOnRemoveCity(Consumer<WeatherLocation> handler) {
        removeCity.setOnAction(event -> handler.accept(cityList.getSelectionModel().getSelectedItem()));
    }

    public void setOnViewWeather(Consumer<WeatherLocation> handler) {
        viewWeather.setOnAction(event -> handler.accept(cityList.getSelectionModel().getSelectedItem()));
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
                ? "Add commodities from Prices to track them here."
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
