package viewTests;

import app.AppBuilder;
import entity.Commodity;
import interface_adapter.watchlist.*;
import javafx.application.Platform;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import org.junit.BeforeClass;
import org.junit.Test;
import use_case.watchlist.*;
import view.*;
import view.WatchlistView.Candle;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

import use_case.watchlist.WatchlistCommodityDataAccessInterface;
import java.util.Optional;

import java.util.concurrent.atomic.AtomicBoolean;
import javafx.scene.Scene;
import java.util.concurrent.atomic.AtomicInteger;


public class WatchlistViewTest {
    @BeforeClass
    public static void startToolkit() {
        Platform.startup(() -> Platform.setImplicitExit(false));
    }

    private static void onFx(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        Platform.runLater(task);
        task.get(10, TimeUnit.SECONDS);
    }

    @Test
    public void navigationDisplaysRegisteredPages() throws Exception {
        onFx(() -> {
            MainLayoutView layout = new AppBuilder().build();
            ViewManager manager = (ViewManager) layout.getCenter();
            assertTrue(manager.getChildren().get(0) instanceof WatchlistView);
            assertEquals(4, layout.lookupAll(".nav-tab").size());
            for (var node : layout.lookupAll(".nav-tab")) {
                ToggleButton tab = (ToggleButton) node;
                tab.fire();
                assertTrue(tab.isSelected());
                assertEquals(tab.getText() + "View", manager.getChildren().get(0).getClass().getSimpleName());
            }
            assertThrows(IllegalArgumentException.class, () -> manager.showView("Missing"));
        });
    }


    @Test
    public void previewUsesLocalQuotesAndCandles() throws Exception {
        AtomicReference<WatchlistView> pageRef = new AtomicReference<>();
        AtomicReference<ListView<WatchlistView.CommodityRow>> listRef =
                new AtomicReference<>();
        AtomicReference<TextField> searchRef = new AtomicReference<>();
        AtomicReference<Canvas> chartRef = new AtomicReference<>();

        // First verify the initial loading state.
        onFx(() -> {
            ViewManager manager = (ViewManager)
                    new AppBuilder().build().getCenter();

            WatchlistView page =
                    (WatchlistView) manager.getChildren().get(0);

            @SuppressWarnings("unchecked")
            ListView<WatchlistView.CommodityRow> list =
                    (ListView<WatchlistView.CommodityRow>)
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
        });

        // Wait for the asynchronous quote request.
        AtomicBoolean loaded = new AtomicBoolean(false);
        long deadline =
                System.nanoTime() + TimeUnit.SECONDS.toNanos(10);

        while (System.nanoTime() < deadline) {
            onFx(() -> {
                ListView<WatchlistView.CommodityRow> list =
                        listRef.get();

                WatchlistView.CommodityRow selected =
                        list.getSelectionModel().getSelectedItem();

                loaded.set(
                        list.getItems().size() == 8
                                && selected != null
                                && "ZW=F".equals(selected.ticker)
                );
            });

            if (loaded.get()) {
                break;
            }

            Thread.sleep(50);
        }

        assertTrue("Commodity quotes did not load", loaded.get());

        // Verify the loaded rows, search, and selection.
        onFx(() -> {
            WatchlistView page = pageRef.get();
            ListView<WatchlistView.CommodityRow> list =
                    listRef.get();

            assertEquals(8, list.getItems().size());

            assertEquals("ZW=F", list.getItems().get(0).ticker);
            assertEquals("ZC=F", list.getItems().get(1).ticker);
            assertEquals("ZS=F", list.getItems().get(2).ticker);

            for (WatchlistView.CommodityRow row : list.getItems()) {
                assertTrue(Double.parseDouble(row.price) > 0);
                assertTrue(row.trend.length >= 2);
            }

            TextField search = searchRef.get();

            search.setText("Corn");

            assertEquals(1, list.getItems().size());
            assertEquals("ZC=F", list.getItems().get(0).ticker);

            page.selectCommodity("ZC=F");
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

        // Wait for the selected commodity's chart to render.
        AtomicBoolean green = new AtomicBoolean(false);
        AtomicBoolean red = new AtomicBoolean(false);

        deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);

        while (System.nanoTime() < deadline) {
            onFx(() -> {
                Canvas chart = chartRef.get();

                green.set(containsColor(
                        chart, Color.web("#50c600")));

                red.set(containsColor(
                        chart, Color.web("#ff1616")));
            });

            if (green.get() && red.get()) {
                break;
            }

            Thread.sleep(50);
        }

        assertTrue("Expected rising candles", green.get());
        assertTrue("Expected falling candles", red.get());
    }

    @Test
    public void selectionDispatchesTickerAndRendersBackgroundState() throws Exception {
        WatchlistViewModel model = new WatchlistViewModel();
        AtomicReference<WatchlistView> page = new AtomicReference<>();
        onFx(() -> {
            List<String> calls = new ArrayList<>();
            WatchlistView view = new WatchlistView(model,
                    new WatchlistController(input -> calls.add("details " + input.getTicker())));
            view.setOnCommoditySelected(ticker -> calls.add("selected " + ticker));
            page.set(view);
            view.setCommodities(List.of(new WatchlistView.CommodityRow("Corn", "ZC=F", "", 0, new double[0])));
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
            WatchlistView page = new WatchlistView();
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
            WatchlistView page = new WatchlistView();
            page.setCommodities(List.of(
                    new WatchlistView.CommodityRow("Wheat", "ZW=F", "500", 1, new double[]{2, 4, 3}),
                    new WatchlistView.CommodityRow("Corn", "ZC=F", "Unavailable", Double.NaN, new double[0])));
            @SuppressWarnings("unchecked")
            ListView<WatchlistView.CommodityRow> list = (ListView<WatchlistView.CommodityRow>) page.lookup(".commodity-list");
            ListCell<WatchlistView.CommodityRow> cell = list.getCellFactory().call(list);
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
            WatchlistView view = new WatchlistView();
            new Scene(view, 1000, 600);

            AtomicInteger selections = new AtomicInteger();

            view.setOnCommoditySelected(
                    ticker -> selections.incrementAndGet()
            );

            view.setCommodities(List.of(
                    new WatchlistView.CommodityRow(
                            "Wheat", "ZW=F", "500.00",
                            0.0, new double[]{500, 501}
                    )
            ));

            view.selectCommodity("ZW=F");

            assertEquals(1, selections.get());

            // Simulate an updated market quote.
            view.setCommodities(List.of(
                    new WatchlistView.CommodityRow(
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
