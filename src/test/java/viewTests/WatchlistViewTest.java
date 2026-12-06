package viewTests;

import app.AppBuilder;
import entity.Commodity;
import entity.WeatherLocation;
import data_access.CsvWatchlistDataAccessObject;
import data_access.HttpTextClient;
import interface_adapter.watchlist.*;
import interface_adapter.load_commodity_quotes.CommodityQuoteRowState;
import interface_adapter.load_commodity_quotes.LoadCommodityQuotesViewModel;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import org.junit.After;
import org.junit.BeforeClass;

import org.junit.Test;
import use_case.watchlist.*;
import view.*;
import view.PricesView.Candle;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.time.Instant;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import org.junit.ClassRule;
import org.junit.rules.TemporaryFolder;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

import use_case.watchlist.WatchlistCommodityDataAccessInterface;
import java.util.Optional;

import javafx.scene.Scene;
import java.util.concurrent.atomic.AtomicInteger;


public class WatchlistViewTest {
    @ClassRule public static TemporaryFolder files = new TemporaryFolder();
    private static Path testFile;
    private final List<AppBuilder> builders = new ArrayList<>();

    private MainLayoutView buildLayout(AppBuilder builder) {
        builders.add(builder);
        return builder.build();
    }

    @After
    public void closeWindows() throws Exception {
        onFx(() -> builders.forEach(AppBuilder::close));
    }

    @BeforeClass
    public static void startToolkit() {
        testFile = files.getRoot().toPath().resolve("watchlist.csv");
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

    private static Node openTab(MainLayoutView layout, String title) {
        ToggleButton tab = layout.lookupAll(".nav-tab").stream().map(ToggleButton.class::cast)
                .filter(button -> title.equals(button.getText())).findFirst().orElseThrow();
        tab.fire();
        return ((ViewManager) layout.getCenter()).getChildren().get(0);
    }

    @SuppressWarnings("unchecked")
    private static ListView<CommodityRow> commodityList(Node page) {
        return (ListView<CommodityRow>) page.lookup(".commodity-list");
    }

    @Test
    public void addFromPricesThenReopenAndRemoveFromWatchlist() throws Exception {
        Path preferences = files.getRoot().toPath().resolve("membership.csv");
        AtomicReference<MainLayoutView> window = new AtomicReference<>();
        CountDownLatch quotesReady = new CountDownLatch(1);
        onFx(() -> {
            MainLayoutView layout = buildLayout(new AppBuilder(preferences));
            window.set(layout);
            assertTrue(commodityList(openTab(layout, "Watchlist")).getItems().isEmpty());
            Button add = (Button) openTab(layout, "Prices").lookup("#add-to-watchlist");
            assertTrue(add.isDisabled());
            add.disabledProperty().addListener((obs, old, disabled) -> {
                if (!disabled) {
                    quotesReady.countDown();
                }
            });
        });
        assertTrue("Expected initial commodity selection", quotesReady.await(10, TimeUnit.SECONDS));

        onFx(() -> {
            MainLayoutView layout = window.get();
            PricesView prices = (PricesView) openTab(layout, "Prices");
            TextField search = (TextField) prices.lookup(".search-bar");
            Button add = (Button) prices.lookup("#add-to-watchlist");
            search.setText("Corn");
            assertTrue(add.isDisabled());
            prices.selectCommodity("ZC=F");
            CommodityRow corn = commodityList(prices).getSelectionModel().getSelectedItem();
            add.fire();
            assertTrue(add.isDisabled());
            assertEquals("In Watchlist", add.getText());
            add.fire();
            search.setText("Oats");

            ListView<CommodityRow> saved = commodityList(openTab(layout, "Watchlist"));
            assertEquals(1, saved.getItems().size());
            assertEquals(corn.ticker, saved.getItems().get(0).ticker);
            assertEquals(corn.price, saved.getItems().get(0).price);
            assertArrayEquals(corn.trend, saved.getItems().get(0).trend, 0);

            MainLayoutView reopened = buildLayout(new AppBuilder(preferences));
            Node page = openTab(reopened, "Watchlist");
            saved = commodityList(page);
            assertEquals("ZC=F", saved.getItems().get(0).ticker);
            saved.getSelectionModel().selectFirst();
            ((Button) page.lookup("#remove-from-watchlist")).fire();
            assertTrue(saved.getItems().isEmpty());
            assertTrue(commodityList(openTab(buildLayout(new AppBuilder(preferences)), "Watchlist")).getItems().isEmpty());
        });
    }

    @Test
    public void saveCityReopenWeatherAndRemoveAcrossRestarts() throws Exception {
        Path file = files.getRoot().toPath().resolve("cities.csv");
        CsvWatchlistDataAccessObject store = new CsvWatchlistDataAccessObject(file);
        store.setSaved("ZC=F", true);
        CountDownLatch historyRequests = new CountDownLatch(2);
        HttpTextClient weatherClient = uri -> {
            if (uri.getQuery().contains("latitude=43.65") && uri.getQuery().contains("longitude=-79.38")) {
                historyRequests.countDown();
            }
            return "{\"daily\":{\"time\":[\"2026-12-01\"],\"temperature_2m_max\":[9],"
                    + "\"temperature_2m_min\":[3],\"precipitation_sum\":[0],"
                    + "\"wind_speed_10m_max\":[12],\"relative_humidity_2m_mean\":[70]}}";
        };
        WeatherLocation toronto = new WeatherLocation("Toronto", "Canada", 43.65, -79.38, "America/Toronto");
        onFx(() -> {
            MainLayoutView layout = buildLayout(new AppBuilder(store, weatherClient));
            WeatherView weather = (WeatherView) openTab(layout, "Weather");
            Button add = (Button) weather.lookup("#add-city-to-watchlist");
            assertTrue(add.isDisabled());
            weather.setSearchResults(List.of(toronto));
            ((ListView<?>) weather.lookup("#city-search-results")).getSelectionModel().selectFirst();
            add.fire();
            assertEquals("In Watchlist", add.getText());
            assertTrue(add.isDisabled());

            MainLayoutView reopened = buildLayout(new AppBuilder(new CsvWatchlistDataAccessObject(file), weatherClient));
            Node watchlist = openTab(reopened, "Watchlist");
            ListView<?> cities = (ListView<?>) watchlist.lookup("#saved-cities");
            assertEquals(1, cities.getItems().size());
            cities.getSelectionModel().selectFirst();
            ((Button) watchlist.lookup("#view-city-weather")).fire();
            Node opened = ((ViewManager) reopened.getCenter()).getChildren().get(0);
            assertTrue(opened instanceof WeatherView);
            assertEquals("Toronto, Canada", ((Label) opened.lookup(".weather-chart-title")).getText());
            assertTrue(opened.lookup("#add-city-to-watchlist").isDisabled());
            openTab(reopened, "Watchlist");
            ((Button) watchlist.lookup("#remove-city")).fire();
            assertTrue(cities.getItems().isEmpty());
            assertFalse(opened.lookup("#add-city-to-watchlist").isDisabled());

            MainLayoutView last = buildLayout(new AppBuilder(new CsvWatchlistDataAccessObject(file), weatherClient));
            Node page = openTab(last, "Watchlist");
            assertTrue(((ListView<?>) page.lookup("#saved-cities")).getItems().isEmpty());
            assertEquals("ZC=F", commodityList(page).getItems().get(0).ticker);
        });
        assertTrue("Expected weather requests for the selected and restored city",
                historyRequests.await(5, TimeUnit.SECONDS));
    }

    @Test
    public void closingWindowInterruptsAnActiveWeatherRequest() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch interrupted = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        HttpTextClient weatherClient = uri -> {
            started.countDown();
            try {
                release.await();
            } catch (InterruptedException exception) {
                interrupted.countDown();
                throw exception;
            }
            return "{}";
        };
        FutureTask<Void> windowLifecycle = new FutureTask<>(() -> {
            try (AppBuilder builder = new AppBuilder(new CsvWatchlistDataAccessObject(testFile), weatherClient)) {
                WeatherView weather = (WeatherView) openTab(builder.build(), "Weather");
                weather.selectCity(new WeatherLocation("Toronto", "Canada", 43.65, -79.38, "America/Toronto"));
                assertTrue("Weather request did not start", started.await(5, TimeUnit.SECONDS));
            }
            return null;
        });
        try {
            Platform.runLater(windowLifecycle);
            windowLifecycle.get(10, TimeUnit.SECONDS);
            assertTrue("Weather request survived shutdown", interrupted.await(5, TimeUnit.SECONDS));
        } finally {
            release.countDown();
        }
    }

    @Test
    public void savedTickerSurvivesMissingQuotesAndGetsNewPrices() throws Exception {
        onFx(() -> {
            LoadCommodityQuotesViewModel model = new LoadCommodityQuotesViewModel();
            WatchlistView saved = new WatchlistView();
            CommodityQuotesViewBinder binder = new CommodityQuotesViewBinder(model, new PricesView(), saved);
            binder.setSavedTickers(Set.of("ZC=F"));
            ListView<CommodityRow> list = commodityList(saved);
            assertEquals("Loading...", list.getItems().get(0).price);
            model.setError("No prices available");
            assertEquals("Unavailable", list.getItems().get(0).price);
            model.setRows(List.of(new CommodityQuoteRowState("ZC", "425.50", 1.3, Instant.EPOCH,
                    List.of(420.0, 425.5))), List.of());
            assertEquals("425.50", list.getItems().get(0).price);
            assertEquals(1.3, list.getItems().get(0).changePercent, 0);
        });
    }

    @Test
    public void navigationDisplaysRegisteredPages() throws Exception {
        onFx(() -> {
            MainLayoutView layout = buildLayout(new AppBuilder(testFile));
            ViewManager manager = (ViewManager) layout.getCenter();
            assertTrue(manager.getChildren().get(0) instanceof PricesView);
            assertEquals(5, layout.lookupAll(".nav-tab").size());
            for (var node : layout.lookupAll(".nav-tab")) {
                ToggleButton tab = (ToggleButton) node;
                tab.fire();
                assertTrue(tab.isSelected());
                String expected = "Map".equals(tab.getText()) ? "CommodityMapView" : tab.getText() + "View";
                assertEquals(expected, manager.getChildren().get(0).getClass().getSimpleName());
            }
            assertThrows(IllegalArgumentException.class, () -> manager.showView("Missing"));
        });
    }


    @Test
    public void previewUsesLocalQuotesAndCandles() throws Exception {
        AtomicReference<PricesView> pageRef = new AtomicReference<>();
        AtomicReference<ListView<CommodityRow>> listRef =
                new AtomicReference<>();
        AtomicReference<TextField> searchRef = new AtomicReference<>();
        AtomicReference<Canvas> chartRef = new AtomicReference<>();
        CountDownLatch wheatSelected = new CountDownLatch(1);
        CountDownLatch cornChartUpdated = new CountDownLatch(1);

        // First verify the initial loading state.
        onFx(() -> {
            ViewManager manager = (ViewManager)
                    buildLayout(new AppBuilder(testFile)).getCenter();

            PricesView page =
                    (PricesView) manager.getChildren().get(0);

            @SuppressWarnings("unchecked")
            ListView<CommodityRow> list =
                    (ListView<CommodityRow>)
                            page.lookup(".commodity-list");

            TextField search =
                    (TextField) page.lookup(".search-bar");

            assertTrue(list.getItems().isEmpty());
            assertEquals(
                    "Loading commodity prices...",
                    ((Label) list.getPlaceholder()).getText()
            );

            pageRef.set(page);
            listRef.set(list);
            searchRef.set(search);
            chartRef.set((Canvas)
                    page.lookup(".chart-panel").lookup("Canvas"));
            list.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
                if (selected != null && "ZW=F".equals(selected.ticker)) {
                    wheatSelected.countDown();
                }
            });
        });

        assertTrue("Expected initial wheat selection", wheatSelected.await(10, TimeUnit.SECONDS));

        // Verify the loaded rows, search, and selection.
        onFx(() -> {
            PricesView page = pageRef.get();
            ListView<CommodityRow> list =
                    listRef.get();

            assertEquals(8, list.getItems().size());

            assertEquals("ZW=F", list.getItems().get(0).ticker);
            assertEquals("ZC=F", list.getItems().get(1).ticker);
            assertEquals("ZS=F", list.getItems().get(2).ticker);

            for (CommodityRow row : list.getItems()) {
                assertTrue(Double.parseDouble(row.price) > 0);
                assertTrue(row.trend.length >= 2);
            }

            TextField search = searchRef.get();

            search.setText("Corn");

            assertEquals(1, list.getItems().size());
            assertEquals("ZC=F", list.getItems().get(0).ticker);

            page.selectCommodity("ZC=F");
            // Selection displays the loading state synchronously. The next update is the result.
            chartRef.get().accessibleTextProperty().addListener((obs, old, text) -> cornChartUpdated.countDown());
            search.clear();

            assertEquals(8, list.getItems().size());
            assertEquals(
                    "ZC=F",
                    list.getSelectionModel().getSelectedItem().ticker
            );

            String selectedPrice =
                    list.getSelectionModel().getSelectedItem().price;

            assertTrue(page.lookupAll(".label").stream()
                    .filter(Label.class::isInstance)
                    .map(Label.class::cast)
                    .anyMatch(label ->
                            ("Last available close: " + selectedPrice)
                                    .equals(label.getText())));
        });

        assertTrue("Expected corn price history", cornChartUpdated.await(10, TimeUnit.SECONDS));
        onFx(() -> {
            Canvas chart = chartRef.get();
            assertTrue("Expected rising candles", containsColor(chart, Color.web("#50c600")));
            assertTrue("Expected falling candles", containsColor(chart, Color.web("#ff1616")));
        });
    }

    @Test
    public void selectionDispatchesTickerAndRendersBackgroundState() throws Exception {
        WatchlistViewModel model = new WatchlistViewModel();
        AtomicReference<PricesView> page = new AtomicReference<>();
        onFx(() -> {
            List<String> calls = new ArrayList<>();
            PricesView view = new PricesView(model,
                    new WatchlistController(input -> calls.add("details " + input.getTicker())));
            view.setOnCommoditySelected(ticker -> calls.add("selected " + ticker));
            page.set(view);
            view.setCommodities(List.of(new CommodityRow("Corn", "ZC=F", "", 0, new double[0])));
            view.selectCommodity("ZC=F");
            assertEquals(List.of("selected ZC=F", "details ZC=F"), calls);
        });
        WatchlistPresenter presenter = new WatchlistPresenter(model);
        presenter.prepareSuccessView(new WatchlistOutputData("ZC=F", 456.5, "USD"));
        onFx(() -> assertTrue(page.get().lookupAll(".label").stream()
                .anyMatch(n -> ((Label)n).getText().equals("456.50 USD"))));
    }

    @Test
    public void chartRespondsToRangeAndSearchCallbacks() throws Exception {
        onFx(() -> {
            PricesView page = new PricesView();
            var panel = page.lookup(".chart-panel");
            page.setOnSearch(query -> page.setChartVisible(query.isEmpty()));
            TextField search = (TextField) page.lookup(".search-bar");
            search.setText("Corn");
            assertFalse(panel.isManaged());
            assertFalse(panel.isVisible());
            search.clear();
            assertTrue(panel.isManaged());
            assertTrue(panel.isVisible());

            page.setOnTimeRangeSelected(range -> {
                assertEquals("1d", range);
                page.setPriceHistory(List.of(new Candle(10, 14, 9, 13), new Candle(13, 15, 9, 10)));
            });
            ToggleButton day = page.lookupAll(".range-button").stream().map(ToggleButton.class::cast)
                    .filter(button -> button.getText().equals("1d")).findFirst().orElseThrow();
            day.fire();
            Canvas chart = (Canvas) panel.lookup("Canvas");
            assertTrue(containsColor(chart, Color.web("#50c600")));
            assertTrue(containsColor(chart, Color.web("#ff1616")));
        });
    }

    @Test
    public void reusedCellClearsOldTrendForUnavailableQuote() throws Exception {
        onFx(() -> {
            PricesView page = new PricesView();
            page.setCommodities(List.of(
                    new CommodityRow("Wheat", "ZW=F", "500", 1, new double[]{2, 4, 3}),
                    new CommodityRow("Corn", "ZC=F", "Unavailable", Double.NaN, new double[0])));
            @SuppressWarnings("unchecked")
            ListView<CommodityRow> list = (ListView<CommodityRow>) page.lookup(".commodity-list");
            ListCell<CommodityRow> cell = list.getCellFactory().call(list);
            cell.updateListView(list);
            cell.updateIndex(0);
            Canvas sparkline = (Canvas) cell.getGraphic().lookup("Canvas");
            assertTrue(containsColor(sparkline, Color.WHITE));
            cell.updateIndex(1);
            assertSame(sparkline, cell.getGraphic().lookup("Canvas"));
            assertTrue(cell.getGraphic().getStyleClass().contains("neutral-row"));
            assertFalse(containsColor(sparkline, Color.WHITE));
        });
    }

    private static boolean containsColor(Canvas canvas, Color color) {
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        WritableImage image = canvas.snapshot(params, null);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (color.equals(image.getPixelReader().getColor(x, y))) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    public void useCasePublishesStructuredStates() {
        WatchlistViewModel model = new WatchlistViewModel();
        List<WatchlistState> events = new ArrayList<>();
        java.beans.PropertyChangeListener listener = e -> events.add((WatchlistState)e.getNewValue());
        model.addPropertyChangeListener(listener);
        WatchlistPresenter presenter = new WatchlistPresenter(model);

        Map<String, Commodity> commodities = Map.of(
                "ZW=F", new Commodity("ZW=F", 12.5, "USD")
        );

        WatchlistCommodityDataAccessInterface gateway =
                ticker -> Optional.ofNullable(commodities.get(ticker));

        WatchlistInteractor interactor =
                new WatchlistInteractor(gateway, presenter);
        interactor.execute(new WatchlistInputData("ZW=F"));
        interactor.execute(new WatchlistInputData("ZC=F"));
        interactor.execute(new WatchlistInputData("  "));
        assertEquals("12.50", events.get(0).formattedPrice);
        assertEquals("ZC=F", events.get(1).ticker);
        assertEquals("No commodity exists with ticker ZC=F", events.get(1).errorMessage);
        assertEquals("No ticker provided.", model.getState().errorMessage);
        model.removePropertyChangeListener(listener);
        interactor.execute(new WatchlistInputData("ZW=F"));
        assertEquals(3, events.size());
    }

    @Test
    public void quoteRefreshPreservesSelectionAndUpdatesPrice()
            throws Exception {

        onFx(() -> {
            PricesView view = new PricesView();
            new Scene(view, 1000, 600);

            AtomicInteger selections = new AtomicInteger();

            view.setOnCommoditySelected(
                    ticker -> selections.incrementAndGet()
            );

            view.setCommodities(List.of(
                    new CommodityRow(
                            "Wheat", "ZW=F", "500.00",
                            0.0, new double[]{500, 501}
                    )
            ));

            view.selectCommodity("ZW=F");

            assertEquals(1, selections.get());

            // Simulate an updated market quote.
            view.setCommodities(List.of(
                    new CommodityRow(
                            "Wheat", "ZW=F", "525.35",
                            1.0, new double[]{500, 525.35}
                    )
            ));

            // Refresh must not trigger another selection.
            assertEquals(1, selections.get());

            // The chart's detail label must show the new price.
            assertTrue(view.lookupAll(".label").stream()
                    .filter(Label.class::isInstance)
                    .map(Label.class::cast)
                    .anyMatch(label ->
                            "Last available close: 525.35"
                                    .equals(label.getText())));
        });
    }
}
