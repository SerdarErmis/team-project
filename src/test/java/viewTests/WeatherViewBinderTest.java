package viewTests;

import entity.DailyWeather;
import entity.WeatherLocation;
import entity.WeatherTimeRange;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.control.ListView;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.junit.BeforeClass;
import org.junit.Test;

import use_case.view_weather_history.ViewWeatherHistoryOutputData;
import view.WeatherView;
import view.WeatherViewBinder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

import interface_adapter.view_weather_history.ViewWeatherHistoryPresenter;
import interface_adapter.view_weather_history.ViewWeatherHistoryViewModel;

public class WeatherViewBinderTest {

    private static final WeatherLocation LONDON =
            new WeatherLocation(
                    "London",
                    "United Kingdom",
                    51.51,
                    -0.13,
                    "Europe/London"
            );

    @BeforeClass
    public static void startToolkit() {
        try {
            Platform.startup(
                    () -> Platform.setImplicitExit(false)
            );
        } catch (IllegalStateException exception) {
            if (!"Toolkit already initialized".equals(
                    exception.getMessage())) {
                throw exception;
            }
        }
    }

    private static void onFx(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        Platform.runLater(task);
        task.get(10, TimeUnit.SECONDS);
    }

    @SuppressWarnings("unchecked")
    private static ListView<WeatherLocation> cityResults(
            WeatherView view) {

        VBox sidebar = (VBox) view.getLeft();

        for (Node node : sidebar.getChildren()) {
            if (node instanceof ListView
                    && !node.getStyleClass()
                    .contains("weather-indicators")) {
                return (ListView<WeatherLocation>) node;
            }
        }

        throw new AssertionError("City results list not found");
    }

    private static ListView<?> indicatorList(WeatherView view) {
        VBox sidebar = (VBox) view.getLeft();

        for (Node node : sidebar.getChildren()) {
            if (node.getStyleClass()
                    .contains("weather-indicators")) {
                return (ListView<?>) node;
            }
        }

        throw new AssertionError("Indicator list not found");
    }

    @Test
    public void testCityAndRangeSelectionRequestsHistory()
            throws Exception {

        onFx(() -> {
            WeatherView view = new WeatherView();
            WeatherViewBinder binder = new WeatherViewBinder(view);

            List<String> requests = new ArrayList<>();

            binder.setOnHistoryRequested((city, range) ->
                    requests.add(
                            city.getName() + ":" + range.getLabel()
                    )
            );

            view.setSearchResults(List.of(LONDON));
            cityResults(view).getSelectionModel().selectFirst();

            assertEquals(
                    List.of("London:1m"),
                    requests
            );

            VBox panel = (VBox) view.getCenter();
            HBox buttons = (HBox) panel.getChildren().get(3);

            for (Node node : buttons.getChildren()) {
                ToggleButton button = (ToggleButton) node;

                if ("1y".equals(button.getText())) {
                    button.fire();
                    break;
                }
            }

            assertEquals(
                    List.of("London:1m", "London:1y"),
                    requests
            );
        });
    }

    @Test
    public void testIndicatorSwitchReusesLoadedData()
            throws Exception {

        onFx(() -> {
            WeatherView view = new WeatherView();
            WeatherViewBinder binder = new WeatherViewBinder(view);

            List<String> requests = new ArrayList<>();

            binder.setOnHistoryRequested((city, range) ->
                    requests.add(city.getName())
            );

            view.setSearchResults(List.of(LONDON));
            cityResults(view).getSelectionModel().selectFirst();

            DailyWeather observation = new DailyWeather(
                    LocalDate.of(2026, 10, 1),
                    20.0, 10.0, 5.0, 25.0, 70.0
            );

            binder.showHistory(new ViewWeatherHistoryOutputData(
                    LONDON,
                    WeatherTimeRange.ONE_MONTH,
                    List.of(observation),
                    List.of()
            ));

            VBox panel = (VBox) view.getCenter();
            StackPane chartHost =
                    (StackPane) panel.getChildren().get(2);

            assertTrue(
                    chartHost.getChildren().get(0)
                            instanceof LineChart
            );

            int initialRequests = requests.size();

            @SuppressWarnings("unchecked")
            ListView<String> indicators =
                    (ListView<String>) indicatorList(view);

            indicators.getSelectionModel().select("Rainfall");

            assertTrue(
                    chartHost.getChildren().get(0)
                            instanceof BarChart
            );

            assertEquals(initialRequests, requests.size());
        });
    }

    @Test
    public void testPresenterUpdatesChartThroughViewModel()
            throws Exception {

        onFx(() -> {
            WeatherView view = new WeatherView();
            WeatherViewBinder binder = new WeatherViewBinder(view);

            ViewWeatherHistoryViewModel viewModel =
                    new ViewWeatherHistoryViewModel();

            ViewWeatherHistoryPresenter presenter =
                    new ViewWeatherHistoryPresenter(viewModel);

            binder.bindHistoryViewModel(viewModel);

            DailyWeather observation = new DailyWeather(
                    LocalDate.of(2026, 10, 1),
                    20.0,
                    10.0,
                    5.0,
                    25.0,
                    70.0
            );

            presenter.present(new ViewWeatherHistoryOutputData(
                    LONDON,
                    WeatherTimeRange.ONE_MONTH,
                    List.of(observation),
                    List.of()
            ));

            VBox panel = (VBox) view.getCenter();

            StackPane chartHost =
                    (StackPane) panel.getChildren().get(2);

            // The Presenter updated the ViewModel,
            // which notified the Binder.
            assertTrue(
                    chartHost.getChildren().get(0)
                            instanceof LineChart
            );

            // Switching indicators reuses the loaded data.
            ListView<?> indicators = indicatorList(view);

            int rainfallIndex =
                    indicators.getItems().indexOf("Rainfall");

            assertTrue(rainfallIndex >= 0);

            indicators.getSelectionModel().select(rainfallIndex);

            assertTrue(
                    chartHost.getChildren().get(0)
                            instanceof BarChart
            );
        });
    }
}
