package view;

import entity.WeatherLocation;
import entity.WeatherTimeRange;

import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class WeatherView extends BorderPane {

    private final Button saveCity = new Button("Add to Watchlist");
    private final TextField citySearch = new TextField();
    private final ListView<WeatherLocation> cityResults =
            new ListView<>();
    private final ListView<String> indicators = new ListView<>();

    private final Label title = new Label("Weather");
    private final Label subtitle = new Label(
            "Select a city to view historical weather data");
    private final StackPane chartHost = new StackPane();

    private Consumer<String> searchHandler = query -> {};
    private Consumer<WeatherLocation> cityHandler = city -> {};
    private Consumer<String> indicatorHandler = indicator -> {};
    private Consumer<WeatherTimeRange> rangeHandler = range -> {};

    public WeatherView() {
        getStyleClass().add("watchlist-root");

        getStylesheets().add(
                Objects.requireNonNull(
                        WeatherView.class.getResource("/styles/weather.css")
                ).toExternalForm()
        );

        setLeft(createSidebar());
        setCenter(createChartPanel());
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox();
        sidebar.setPrefWidth(300);
        sidebar.getStyleClass().addAll("weather-sidebar", "content-section");

        Label cityHeading = new Label("City");
        cityHeading.getStyleClass().add("section-heading");

        citySearch.setPromptText("Search for a city...");
        citySearch.getStyleClass().add("search-bar");

        citySearch.setOnAction(event ->
                searchHandler.accept(citySearch.getText().strip()));

        saveCity.setId("add-city-to-watchlist");
        saveCity.getStyleClass().add("watchlist-action");
        saveCity.setMaxWidth(Double.MAX_VALUE);
        saveCity.setDisable(true);
        cityResults.setId("city-search-results");
        cityResults.getStyleClass().add("text-list");
        cityResults.prefHeightProperty().bind(Bindings.min(4, Bindings.size(cityResults.getItems()))
                .multiply(cityResults.fixedCellSizeProperty()).add(2));
        cityResults.setVisible(false);
        cityResults.managedProperty().bind(
                cityResults.visibleProperty());

        cityResults.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(
                    WeatherLocation location,
                    boolean empty) {

                super.updateItem(location, empty);

                setText(empty || location == null
                        ? null
                        : location.getName()
                        + ", " + location.getCountry());
            }
        });

        cityResults.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, city) -> {
                    if (city != null) {
                        selectCity(city);
                    }
                });

        Label indicatorHeading =
                new Label("Weather indicator");

        indicatorHeading.getStyleClass()
                .add("section-heading");

        indicators.getItems().setAll(
                "Temperature",
                "Rainfall",
                "Wind Speed",
                "Humidity"
        );


        indicators.setPrefHeight(156);
        indicators.setMaxHeight(156);
        indicators.getStyleClass().addAll("text-list", "weather-indicators");

        indicators.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, selected) -> {
                    if (selected != null) {
                        indicatorHandler.accept(selected);
                    }
                });

        indicators.getSelectionModel().selectFirst();

        sidebar.getChildren().addAll(
                cityHeading,
                citySearch,
                cityResults,
                saveCity,
                indicatorHeading,
                indicators
        );

        return sidebar;
    }

    private VBox createChartPanel() {
        VBox panel = new VBox();
        panel.getStyleClass().addAll("weather-chart-panel", "content-section");

        title.getStyleClass().add("weather-chart-title");

        subtitle.getStyleClass().add("weather-chart-subtitle");

        Label placeholder = new Label(
                "Search for a city to begin");
        placeholder.getStyleClass().add("weather-placeholder");

        chartHost.getChildren().add(placeholder);
        chartHost.getStyleClass().add("weather-chart-host");

        VBox.setVgrow(chartHost, Priority.ALWAYS);

        HBox rangeButtons = new HBox(8);
        rangeButtons.setAlignment(Pos.CENTER_RIGHT);

        ToggleGroup group = new ToggleGroup();

        for (WeatherTimeRange range : WeatherTimeRange.values()) {
            ToggleButton button =
                    new ToggleButton(range.getLabel());

            button.setToggleGroup(group);
            button.getStyleClass().add("range-button");

            button.setOnAction(event ->
                    rangeHandler.accept(range));

            if (range == WeatherTimeRange.ONE_MONTH) {
                button.setSelected(true);
            }

            rangeButtons.getChildren().add(button);
        }

        panel.getChildren().addAll(
                title,
                subtitle,
                chartHost,
                rangeButtons
        );

        return panel;
    }

    public void selectCity(WeatherLocation city) {
        cityResults.setVisible(false);
        title.setText(city.getName() + ", " + city.getCountry());
        subtitle.setText("Historical weather data");
        cityHandler.accept(city);
    }

    void setCitySaveState(boolean selected, boolean saved) {
        saveCity.setText(saved ? "In Watchlist" : "Add to Watchlist");
        saveCity.setDisable(!selected || saved);
    }

    void setOnSaveCity(Runnable handler) {
        saveCity.setOnAction(event -> handler.run());
    }

    public void setSearchResults(List<WeatherLocation> locations) {
        cityResults.getItems().setAll(
                Objects.requireNonNull(locations));

        cityResults.getSelectionModel().clearSelection();
        cityResults.setVisible(!locations.isEmpty());
    }

    public void setChart(Node chart) {
        chartHost.getChildren().setAll(
                Objects.requireNonNull(chart));
    }

    public void setOnSearch(Consumer<String> handler) {
        searchHandler = Objects.requireNonNull(handler);
    }

    public void setOnCitySelected(
            Consumer<WeatherLocation> handler) {
        cityHandler = Objects.requireNonNull(handler);
    }

    public void setOnIndicatorSelected(
            Consumer<String> handler) {
        indicatorHandler = Objects.requireNonNull(handler);
    }

    public void setOnRangeSelected(
            Consumer<WeatherTimeRange> handler) {
        rangeHandler = Objects.requireNonNull(handler);
    }
}
