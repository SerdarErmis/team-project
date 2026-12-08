package view;

import entity.WeatherLocation;
import javafx.scene.control.ListCell;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.Button;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class WatchlistView extends VBox {
    private static final String WATCHLIST_ACTION_STYLE = "watchlist-action";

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
        getStyleClass().addAll("watchlist-root", "content-section");

        TextField search = new TextField();
        search.setPromptText("Search your watchlist");
        search.getStyleClass().add("search-bar");
        search.textProperty().addListener((obs, old, text) -> {
            String query = text.strip().toLowerCase(Locale.ROOT);
            matchingCities.setPredicate(city -> cityLabel(city).toLowerCase(Locale.ROOT).contains(query));
            matches.setPredicate(row -> row.matches(query));
        });

        list.getStyleClass().add("commodity-list");
        list.setCellFactory(view -> new CommodityListCell());
        list.setFixedCellSize(44);
        list.setPlaceholder(placeholder);

        removeButton.setId("remove-from-watchlist");
        removeButton.getStyleClass().add(WATCHLIST_ACTION_STYLE);
        removeButton.disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull());

        cityList.setId("saved-cities");
        cityList.getStyleClass().add("text-list");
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
        removeCity.getStyleClass().add(WATCHLIST_ACTION_STYLE);
        viewWeather.getStyleClass().add(WATCHLIST_ACTION_STYLE);
        removeCity.disableProperty().bind(cityList.getSelectionModel().selectedItemProperty().isNull());
        viewWeather.disableProperty().bind(cityList.getSelectionModel().selectedItemProperty().isNull());
        VBox commoditiesPane = new VBox(8,
                sectionHeader("Commodities", removeButton),
                list);

        VBox citiesPane = new VBox(8,
                sectionHeader("Cities", viewWeather, removeCity),
                cityList);

        VBox.setVgrow(list, Priority.ALWAYS);
        VBox.setVgrow(cityList, Priority.ALWAYS);

        SplitPane sections = new SplitPane(commoditiesPane, citiesPane);
        sections.setDividerPositions(0.65);
        VBox.setVgrow(sections, Priority.ALWAYS);

        getChildren().addAll(search, sections);
        setCommodities(List.of());
    }

    private static HBox sectionHeader(String title, Button... actions) {
        Label heading = new Label(title);
        heading.getStyleClass().add("section-heading");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(heading, spacer);
        header.getStyleClass().add("section-header");
        header.getChildren().addAll(actions);
        return header;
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
