package app;

import data_access.JavaHttpTextClient;
import data_access.OpenMeteoGeocodingDataAccessObject;
import data_access.OpenMeteoGeocodingParser;

import interface_adapter.search_weather_locations.SearchWeatherLocationsController;
import interface_adapter.search_weather_locations.SearchWeatherLocationsPresenter;
import interface_adapter.search_weather_locations.SearchWeatherLocationsViewModel;

import use_case.search_weather_locations.SearchWeatherLocationsInteractor;

import data_access.CachedCommodityMarketDataAccessObject;
import data_access.DatabentoCommodityMarketDataAccessObject;
import data_access.DatabentoHttpClient;
import data_access.DatabentoPriceParser;
import data_access.DemoCommodityMarketData;
import data_access.WatchlistPreferences;
import entity.CommodityCatalog;
import entity.CommodityDefinition;
import interface_adapter.load_commodity_quotes.LoadCommodityQuotesViewModel;
import interface_adapter.price_history.PriceHistoryViewModel;
import javafx.scene.control.Alert;
import use_case.market_data.CommodityMarketDataAccessInterface;
import view.BacktestView;
import view.CommodityQuotesViewBinder;
import view.GraphView;
import view.MainLayoutView;
import view.MapView;
import view.PriceHistoryViewBinder;
import view.PricesView;
import view.ViewManager;
import view.WatchlistView;

import java.time.Clock;
import java.util.List;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

import view.WeatherView;

import entity.WeatherLocation;
import entity.WeatherTimeRange;

import data_access.OpenMeteoWeatherHistoryDataAccessObject;
import data_access.OpenMeteoWeatherHistoryParser;

import interface_adapter.view_weather_history.ViewWeatherHistoryController;
import interface_adapter.view_weather_history.ViewWeatherHistoryPresenter;
import interface_adapter.view_weather_history.ViewWeatherHistoryViewModel;

import use_case.view_weather_history.ViewWeatherHistoryInteractor;

import javafx.scene.control.Label;

import java.time.Clock;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import view.WeatherChartFactory;

import use_case.view_weather_history.ViewWeatherHistoryOutputData;

public class AppBuilder {
    private String ticker = "ZW=F";
    private String period = "1m";

    private final WatchlistPreferences savedCommodities;

    public AppBuilder() {
        this(Preferences.userRoot().node("/agriberg/watchlist"));
    }

    public AppBuilder(Preferences preferences) {
        savedCommodities = new WatchlistPreferences(preferences);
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
        } catch (BackingStoreException | SecurityException exception) {
            showWatchlistError("Could not load your saved commodities.");
        }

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

        ViewWeatherHistoryViewModel weatherHistoryViewModel =
                new ViewWeatherHistoryViewModel();

        ViewWeatherHistoryPresenter weatherHistoryPresenter =
                new ViewWeatherHistoryPresenter(
                        weatherHistoryViewModel
                );

        ViewWeatherHistoryInteractor weatherHistoryInteractor =
                new ViewWeatherHistoryInteractor(
                        new OpenMeteoWeatherHistoryDataAccessObject(
                                new JavaHttpTextClient(),
                                new OpenMeteoWeatherHistoryParser()
                        ),
                        weatherHistoryPresenter,
                        Clock.systemUTC()
                );

        ViewWeatherHistoryController weatherHistoryController =
                new ViewWeatherHistoryController(
                        weatherHistoryInteractor
                );

// Temporary display while chart rendering is not implemented.
        Consumer<String> showWeatherMessage = message -> {
            Label label = new Label(message);
            label.getStyleClass().add("weather-placeholder");
            weatherView.setChart(label);
        };

        AtomicReference<ViewWeatherHistoryOutputData> latestWeatherHistory =
                new AtomicReference<>();

        AtomicReference<String> selectedWeatherIndicator =
                new AtomicReference<>("Temperature");

        Consumer<ViewWeatherHistoryOutputData> showWeatherChart =
                result -> weatherView.setChart(
                        WeatherChartFactory.createChart(
                                result,
                                selectedWeatherIndicator.get()
                        )
                );

        ViewWeatherHistoryRequestHandler weatherHistoryHandler =
                new ViewWeatherHistoryRequestHandler(
                        weatherHistoryController,
                        weatherHistoryViewModel,
                        () -> {
                            latestWeatherHistory.set(null);

                            showWeatherMessage.accept(
                                    "Loading historical weather..."
                            );
                        },
                        result -> {
                            latestWeatherHistory.set(result);

                            int count = result.getRange().usesHourlyData()
                                    ? result.getHourlyWeather().size()
                                    : result.getDailyWeather().size();

                            if (count == 0) {
                                showWeatherMessage.accept(
                                        "No observations available "
                                                + "for this period."
                                );
                            } else {
                                showWeatherChart.accept(result);
                            }
                        },
                        error -> {
                            latestWeatherHistory.set(null);
                            showWeatherMessage.accept(error);
                        }
                );

        AtomicReference<WeatherLocation> selectedWeatherCity =
                new AtomicReference<>();

        AtomicReference<WeatherTimeRange> selectedWeatherRange =
                new AtomicReference<>(WeatherTimeRange.ONE_MONTH);

        weatherView.setOnCitySelected(city -> {
            latestWeatherHistory.set(null);
            selectedWeatherCity.set(city);

            weatherHistoryHandler.loadHistory(
                    city,
                    selectedWeatherRange.get()
            );
        });

        weatherView.setOnRangeSelected(range -> {
            selectedWeatherRange.set(range);

            WeatherLocation city = selectedWeatherCity.get();

            if (city != null) {
                latestWeatherHistory.set(null);
                weatherHistoryHandler.loadHistory(city, range);
            }
        });

        weatherView.setOnIndicatorSelected(indicator -> {
            selectedWeatherIndicator.set(indicator);

            ViewWeatherHistoryOutputData results =
                    latestWeatherHistory.get();

            if (results != null) {
                showWeatherChart.accept(results);
            }
        });

        ViewManager manager = new ViewManager();
        manager.addView("Prices", prices);
        manager.addView("Watchlist", watchlist);
        manager.addView("Graph", new GraphView());
        manager.addView("Map", new MapView());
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

    private void setSaved(CommodityQuotesViewBinder binder, String ticker, boolean saved) {
        try {
            binder.setSavedTickers(savedCommodities.setSaved(ticker, saved));
        } catch (BackingStoreException | SecurityException exception) {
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
