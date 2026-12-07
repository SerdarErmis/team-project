package app;

import backtest_engine.Ta4jBacktestEngine;
import data_access.*;
import entity.CommodityCatalog;
import entity.CommodityDefinition;
import interface_adapter.backtest.BacktestController;
import interface_adapter.backtest.BacktestPresenter;
import interface_adapter.backtest.BacktestViewModel;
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
import entity.WatchlistEntry;
import use_case.watchlist.ManageWatchlist;
import use_case.watchlist.WatchlistRepository;
import use_case.backtest.BacktestInteractor;
import use_case.commodity_map.CommodityMapInteractor;
import use_case.market_data.CommodityMarketDataAccessInterface;
import use_case.search_weather_locations.SearchWeatherLocationsInteractor;
import use_case.view_weather_history.ViewWeatherHistoryInteractor;
import view.*;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

import interface_adapter.view_weather_history.ViewWeatherHistoryPresenter;
import interface_adapter.view_weather_history.ViewWeatherHistoryViewModel;

public class AppBuilder implements AutoCloseable {
    private static final Logger LOGGER = Logger.getLogger(AppBuilder.class.getName());
    private final List<Runnable> shutdownActions = new ArrayList<>();
    private String ticker = "ZW=F";
    private String period = "1m";

    private final WatchlistRepository watchlistRepository;
    private final HttpTextClient weatherClient;

    public AppBuilder() {
        this(new CsvWatchlistDataAccessObject(
            Path.of("data", "watchlist.csv"),
            Preferences.userRoot().node("/agriberg/watchlist")), new JavaHttpTextClient());
    }

    public AppBuilder(Path watchlistFile) {
        this(new CsvWatchlistDataAccessObject(watchlistFile), new JavaHttpTextClient());
    }

    public AppBuilder(WatchlistRepository watchlistRepository, HttpTextClient weatherClient) {
        this.watchlistRepository = watchlistRepository;
        this.weatherClient = weatherClient;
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

        PriceHistoryRequestHandler historyHandler = manage(
            new PriceHistoryRequestHandler(marketData, priceHistoryViewModel, clock),
            PriceHistoryRequestHandler::close);

        LoadCommodityQuotesViewModel quotesViewModel =
            new LoadCommodityQuotesViewModel();

        CommodityQuotesViewBinder quotesBinder =
            new CommodityQuotesViewBinder(
                quotesViewModel,
                prices,
                watchlist
            );

        CommodityQuotesRequestHandler quotesHandler = manage(
            new CommodityQuotesRequestHandler(marketData, quotesViewModel, clock),
            CommodityQuotesRequestHandler::close);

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
                    weatherClient,
                    new OpenMeteoGeocodingParser()
                ),
                searchPresenter
            );

        SearchWeatherLocationsController searchController =
            new SearchWeatherLocationsController(
                searchInteractor
            );

        SearchWeatherLocationsRequestHandler searchHandler = manage(
            new SearchWeatherLocationsRequestHandler(
                searchController,
                searchViewModel,
                weatherView::setSearchResults,
                error -> {
                    weatherView.setSearchResults(List.of());
                    LOGGER.warning(error);
                }
            ), SearchWeatherLocationsRequestHandler::shutdown);

        weatherView.setOnSearch(searchHandler::search);

        ViewWeatherHistoryInteractor weatherHistoryInteractor =
            new ViewWeatherHistoryInteractor(
                new OpenMeteoWeatherHistoryDataAccessObject(
                    weatherClient,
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

        ViewWeatherHistoryRequestHandler weatherHistoryHandler = manage(
            new ViewWeatherHistoryRequestHandler(
                weatherHistoryController,
                weatherBinder::showLoading,
                weatherHistoryPresenter::present,
                weatherBinder::showError
            ), ViewWeatherHistoryRequestHandler::shutdown);

        weatherBinder.setOnHistoryRequested(
            weatherHistoryHandler::loadHistory
        );

        // Backtest: the AI reads the strategy (GEMINI_API_KEY, optional GEMINI_MODEL),
        // prices come from the same market data as the charts, ta4j runs the test.
        BacktestViewModel backtestViewModel = new BacktestViewModel();
        BacktestController backtestController = new BacktestController(
            new BacktestInteractor(
                new GeminiStrategyTranslator(
                    System.getenv("GEMINI_API_KEY"),
                    System.getenv("GEMINI_MODEL")),
                new MarketDataPriceHistoryAdapter(marketData, clock),
                new Ta4jBacktestEngine(),
                new BacktestPresenter(backtestViewModel)));
        BacktestView backtestView = manage(
            new BacktestView(backtestViewModel, backtestController),
            BacktestView::shutdown);

        ViewManager manager = new ViewManager();
        manager.addView("Prices", prices);
        manager.addView("Watchlist", watchlist);
        manager.addView("Graph", new GraphView());
        manager.addView("Map", commodityMapView);
        loadAvailability(commodityInfoDataAccessObject, commodityMapView);
        manager.addView("Backtest", backtestView);
        manager.showView("Prices");
        manager.addView("Weather", weatherView);

        prices.setListPlaceholder("Loading commodity prices...");

        List<String> commodityIds = CommodityCatalog.getAll()
            .stream()
            .map(CommodityDefinition::getId)
            .collect(Collectors.toList());

        quotesHandler.load(commodityIds);

        MainLayoutView layout = new MainLayoutView(manager);
        ManageWatchlist membership = new ManageWatchlist(watchlistRepository,
            new WatchlistMembershipBinder(quotesBinder, weatherBinder, watchlist));
        prices.setOnAddToWatchlist(id -> membership.setSaved(WatchlistEntry.commodity(id), true));
        watchlist.setOnRemoveFromWatchlist(id -> membership.setSaved(WatchlistEntry.commodity(id), false));
        weatherBinder.setOnSaveCity(city -> membership.setSaved(WatchlistEntry.city(city), true));
        watchlist.setOnRemoveCity(city -> membership.setSaved(WatchlistEntry.city(city), false));
        watchlist.setOnViewWeather(city -> {
            layout.showPage("Weather");
            weatherView.selectCity(city);
        });
        membership.load();
        return layout;
    }

    private <T> T manage(T handler, Consumer<T> shutdown) {
        shutdownActions.add(() -> shutdown.accept(handler));
        return handler;
    }

    @Override
    public void close() {
        shutdownActions.forEach(Runnable::run);
        shutdownActions.clear();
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
}