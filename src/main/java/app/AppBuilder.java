package app;

import data_access.*;
import entity.CommodityCatalog;
import entity.CommodityDefinition;
import interface_adapter.commodity_map.CommodityMapController;
import interface_adapter.commodity_map.CommodityMapPresenter;
import interface_adapter.commodity_map.CommodityMapViewModel;
import interface_adapter.load_commodity_quotes.LoadCommodityQuotesViewModel;
import interface_adapter.price_history.PriceHistoryViewModel;
import javafx.application.Platform;
import interface_adapter.search_weather_locations.SearchWeatherLocationsController;
import interface_adapter.search_weather_locations.SearchWeatherLocationsPresenter;
import interface_adapter.search_weather_locations.SearchWeatherLocationsViewModel;
import interface_adapter.view_weather_history.ViewWeatherHistoryController;
import javafx.scene.control.Alert;
import use_case.commodity_map.CommodityMapInteractor;
import use_case.market_data.CommodityMarketDataAccessInterface;
import use_case.search_weather_locations.SearchWeatherLocationsInteractor;
import use_case.view_weather_history.ViewWeatherHistoryInteractor;
import view.*;

import java.time.Clock;
import java.util.List;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

import interface_adapter.view_weather_history.ViewWeatherHistoryPresenter;
import interface_adapter.view_weather_history.ViewWeatherHistoryViewModel;

public class AppBuilder {
    private String ticker = "ZW=F";
    private String period = "1m";

    private final CsvWatchlistDataAccessObject savedCommodities;

    public AppBuilder() {
        savedCommodities = new CsvWatchlistDataAccessObject(
                Path.of("data", "watchlist.csv"),
                Preferences.userRoot().node("/agriberg/watchlist"));
    }

    public AppBuilder(Path watchlistFile) {
        savedCommodities = new CsvWatchlistDataAccessObject(watchlistFile);
    }

    public MainLayoutView build() {
        PricesView prices = new PricesView();
        WatchlistView watchlist = new WatchlistView();

        PriceHistoryViewModel priceHistoryViewModel =
                new PriceHistoryViewModel();

        new PriceHistoryViewBinder(
                priceHistoryViewModel,
                prices
        );

        Clock clock = Clock.systemUTC();

        CommodityMarketDataAccessInterface marketData;

        String dataSource = System.getenv("AGRIBERG_DATA_SOURCE");

        if (dataSource == null || dataSource.isBlank()
                || "databento".equalsIgnoreCase(dataSource)) {
            String apiKey = System.getenv("DATABENTO_API_KEY");

            if (apiKey == null || apiKey.isBlank()) {
                throw new IllegalStateException(
                        "Set DATABENTO_API_KEY in your run configuration to load Databento prices."
                );
            }

            DatabentoHttpClient client =
                    new DatabentoHttpClient(apiKey);

            DatabentoPriceParser parser =
                    new DatabentoPriceParser();

            DatabentoCommodityMarketDataAccessObject databentoDAO =
                    new DatabentoCommodityMarketDataAccessObject(
                            client, parser
                    );

            marketData =
                    new CachedCommodityMarketDataAccessObject(
                            databentoDAO
                    );

        } else if ("demo".equalsIgnoreCase(dataSource)) {
            marketData = DemoCommodityMarketData.create(clock);
        } else {
            throw new IllegalStateException(
                    "AGRIBERG_DATA_SOURCE must be databento or demo."
            );
        }

        PriceHistoryRequestHandler historyHandler =
                new PriceHistoryRequestHandler(
                        marketData,
                        priceHistoryViewModel,
                        clock
                );

        LoadCommodityQuotesViewModel quotesViewModel =
                new LoadCommodityQuotesViewModel();

        CommodityQuotesViewBinder quotesBinder =
                new CommodityQuotesViewBinder(
                        quotesViewModel,
                        prices,
                        watchlist
                );

        CommodityQuotesRequestHandler quotesHandler =
                new CommodityQuotesRequestHandler(
                        marketData,
                        quotesViewModel,
                        clock
                );

        prices.setOnCommoditySelected(selected -> {
            ticker = selected;
            prices.setChartVisible(true);
            historyHandler.request(ticker, period);
        });

        prices.setOnTimeRangeSelected(selected -> {
            period = selected;
            historyHandler.request(ticker, period);
        });

        prices.setOnSearch(quotesBinder::setSearchQuery);
        prices.setOnAddToWatchlist(ticker -> setSaved(quotesBinder, ticker, true));
        watchlist.setOnRemoveFromWatchlist(ticker -> setSaved(quotesBinder, ticker, false));
        try {
            quotesBinder.setSavedTickers(savedCommodities.load());
        } catch (IOException | SecurityException exception) {
            showWatchlistError("Could not load your saved commodities.");
        }

        CommodityMapViewModel commodityMapViewModel = new CommodityMapViewModel();
        CommodityInfoDataAccessObject commodityInfoDataAccessObject = new CommodityInfoDataAccessObject();
        CommodityMapPresenter commodityMapPresenter = new CommodityMapPresenter(commodityMapViewModel);
        CommodityMapInteractor commodityMapInteractor = new CommodityMapInteractor(commodityInfoDataAccessObject, commodityMapPresenter);
        CommodityMapController commodityMapController = new CommodityMapController(commodityMapInteractor);
        CommodityMapView commodityMapView = new CommodityMapView(commodityMapViewModel, commodityMapController);
        WeatherView weatherView = new WeatherView();

        SearchWeatherLocationsViewModel searchViewModel =
                new SearchWeatherLocationsViewModel();

        SearchWeatherLocationsPresenter searchPresenter =
                new SearchWeatherLocationsPresenter(
                        searchViewModel
                );

        SearchWeatherLocationsInteractor searchInteractor =
                new SearchWeatherLocationsInteractor(
                        new OpenMeteoGeocodingDataAccessObject(
                                new JavaHttpTextClient(),
                                new OpenMeteoGeocodingParser()
                        ),
                        searchPresenter
                );

        SearchWeatherLocationsController searchController =
                new SearchWeatherLocationsController(
                        searchInteractor
                );

        SearchWeatherLocationsRequestHandler searchHandler =
                new SearchWeatherLocationsRequestHandler(
                        searchController,
                        searchViewModel,
                        weatherView::setSearchResults,
                        error -> {
                            weatherView.setSearchResults(List.of());
                            System.err.println(error);
                        }
                );

        weatherView.setOnSearch(searchHandler::search);

        ViewWeatherHistoryInteractor weatherHistoryInteractor =
                new ViewWeatherHistoryInteractor(
                        new OpenMeteoWeatherHistoryDataAccessObject(
                                new JavaHttpTextClient(),
                                new OpenMeteoWeatherHistoryParser()
                        ),
                        Clock.systemUTC()
                );

        ViewWeatherHistoryController weatherHistoryController =
                new ViewWeatherHistoryController(
                        weatherHistoryInteractor
                );

                ViewWeatherHistoryViewModel weatherHistoryViewModel =
                new ViewWeatherHistoryViewModel();

        ViewWeatherHistoryPresenter weatherHistoryPresenter =
                new ViewWeatherHistoryPresenter(
                        weatherHistoryViewModel
                );

        WeatherViewBinder weatherBinder =
                new WeatherViewBinder(weatherView);

        weatherBinder.bindHistoryViewModel(
                weatherHistoryViewModel
        );

        ViewWeatherHistoryRequestHandler weatherHistoryHandler =
                new ViewWeatherHistoryRequestHandler(
                        weatherHistoryController,
                        weatherBinder::showLoading,
                        weatherHistoryPresenter::present,
                        weatherBinder::showError
                );

        weatherBinder.setOnHistoryRequested(
                weatherHistoryHandler::loadHistory
        );

        ViewManager manager = new ViewManager();
        manager.addView("Prices", prices);
        manager.addView("Watchlist", watchlist);
        manager.addView("Graph", new GraphView());
        manager.addView("Map", commodityMapView);
        loadAvailability(commodityInfoDataAccessObject, commodityMapView);
        manager.addView("Backtest", new BacktestView());
        manager.showView("Prices");
        manager.addView("Weather", weatherView);

        prices.setListPlaceholder("Loading commodity prices...");

        List<String> commodityIds = CommodityCatalog.getAll()
                .stream()
                .map(CommodityDefinition::getId)
                .collect(Collectors.toList());

        quotesHandler.load(commodityIds);

        return new MainLayoutView(manager);
    }

    // Loads which commodities (and years) have data in the background; the map view shows a loading message meanwhile.
    private static void loadAvailability(CommodityInfoDataAccessObject dao, CommodityMapView mapView) {
        mapView.showCommoditiesLoading();

        Thread loader = new Thread(() -> {
            try {
                Map<String, List<String>> availability = dao.loadAvailability();
                Platform.runLater(() -> mapView.setAvailability(availability));
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            } catch (Exception exception) {
                String message = exception.getMessage() == null ? "" : exception.getMessage();
                Platform.runLater(() -> mapView.showCommoditiesError(message));
            }
        }, "load-commodities");
        loader.setDaemon(true);
        loader.start();
    }

    private void setSaved(CommodityQuotesViewBinder binder, String ticker, boolean saved) {
        try {
            binder.setSavedTickers(savedCommodities.setSaved(ticker, saved));
        } catch (IOException | SecurityException exception) {
            showWatchlistError("Could not save your watchlist. Please try again.");
        }
    }

    private static void showWatchlistError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Watchlist");
        alert.setHeaderText(null);
        alert.show();
    }
}