package view;

import entity.WeatherLocation;
import entity.WatchlistEntry;
import java.util.Set;
import java.util.function.Consumer;
import entity.WeatherTimeRange;

import javafx.scene.control.Label;

import use_case.view_weather_history.ViewWeatherHistoryOutputData;

import java.util.Objects;
import java.util.function.BiConsumer;

import interface_adapter.view_weather_history.ViewWeatherHistoryViewModel;

public final class WeatherViewBinder {

    private final WeatherView weatherView;

    private WeatherLocation selectedCity;
    private Set<WatchlistEntry> savedEntries = Set.of();
    private WeatherTimeRange selectedRange =
            WeatherTimeRange.ONE_MONTH;
    private String selectedIndicator = "Temperature";

    private ViewWeatherHistoryOutputData latestWeatherHistory;

    private BiConsumer<WeatherLocation, WeatherTimeRange>
            historyRequester;

    public WeatherViewBinder(WeatherView weatherView) {
        this.weatherView = Objects.requireNonNull(weatherView);

        weatherView.setOnCitySelected(this::onCitySelected);
        weatherView.setOnRangeSelected(this::onRangeSelected);
        weatherView.setOnIndicatorSelected(
                this::onIndicatorSelected
        );
    }

    public void bindHistoryViewModel(
            ViewWeatherHistoryViewModel viewModel) {

        Objects.requireNonNull(viewModel);

        viewModel.addPropertyChangeListener(event -> {
            if (!"weatherHistory".equals(event.getPropertyName())) {
                return;
            }

            ViewWeatherHistoryOutputData data =
                    new ViewWeatherHistoryOutputData(
                            viewModel.getLocation(),
                            viewModel.getRange(),
                            viewModel.getDailyWeather(),
                            viewModel.getHourlyWeather()
                    );

            showHistory(data);
        });
    }

    public void setOnHistoryRequested(
            BiConsumer<WeatherLocation, WeatherTimeRange> handler) {

        this.historyRequester = Objects.requireNonNull(handler);
    }

    public void showLoading() {
        latestWeatherHistory = null;
        showMessage("Loading historical weather...");
    }

    public void showHistory(ViewWeatherHistoryOutputData data) {
        latestWeatherHistory = Objects.requireNonNull(data);

        boolean empty = data.getRange().usesHourlyData()
                ? data.getHourlyWeather().isEmpty()
                : data.getDailyWeather().isEmpty();

        if (empty) {
            showMessage(
                    "No observations available for this period."
            );
        } else {
            renderChart();
        }
    }

    public void showError(String message) {
        latestWeatherHistory = null;
        showMessage(Objects.requireNonNull(message));
    }

    public void setOnSaveCity(Consumer<WeatherLocation> handler) {
        weatherView.setOnSaveCity(() -> handler.accept(selectedCity));
    }

    void setSavedEntries(Set<WatchlistEntry> entries) {
        savedEntries = Set.copyOf(entries);
        updateSaveButton();
    }

    private void updateSaveButton() {
        boolean selected = selectedCity != null;
        weatherView.setCitySaveState(selected, selected && savedEntries.contains(WatchlistEntry.city(selectedCity)));
    }

    private void onCitySelected(WeatherLocation city) {
        selectedCity = Objects.requireNonNull(city);
        updateSaveButton();
        latestWeatherHistory = null;

        requestHistory();
    }

    private void onRangeSelected(WeatherTimeRange range) {
        selectedRange = Objects.requireNonNull(range);

        if (selectedCity != null) {
            latestWeatherHistory = null;
            requestHistory();
        }
    }

    private void onIndicatorSelected(String indicator) {
        selectedIndicator = Objects.requireNonNull(indicator);

        if (latestWeatherHistory != null) {
            renderChart();
        }
    }

    private void requestHistory() {
        if (historyRequester == null) {
            throw new IllegalStateException(
                    "Weather history requester is not configured."
            );
        }

        historyRequester.accept(selectedCity, selectedRange);
    }

    private void renderChart() {
        weatherView.setChart(
                WeatherChartFactory.createChart(
                        latestWeatherHistory,
                        selectedIndicator
                )
        );
    }

    private void showMessage(String message) {
        Label label = new Label(message);
        label.getStyleClass().add("weather-placeholder");

        weatherView.setChart(label);
    }
}
