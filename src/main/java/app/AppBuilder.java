package app;

import data_access.CachedCommodityMarketDataAccessObject;
import data_access.DatabentoCommodityMarketDataAccessObject;
import data_access.DatabentoHttpClient;
import data_access.DatabentoPriceParser;
import data_access.DemoCommodityMarketData;
import data_access.CsvWatchlistDataAccessObject;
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
import java.io.IOException;
import java.nio.file.Path;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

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

        ViewManager manager = new ViewManager();
        manager.addView("Prices", prices);
        manager.addView("Watchlist", watchlist);
        manager.addView("Graph", new GraphView());
        manager.addView("Map", new MapView());
        manager.addView("Backtest", new BacktestView());
        manager.showView("Prices");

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
