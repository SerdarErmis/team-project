package app;

import interface_adapter.load_commodity_quotes.LoadCommodityQuotesViewModel;
import view.CommodityQuotesViewBinder;
import entity.Commodity;
import interface_adapter.watchlist.WatchlistController;
import interface_adapter.watchlist.WatchlistPresenter;
import interface_adapter.watchlist.WatchlistViewModel;
import use_case.watchlist.WatchlistInteractor;
import view.BacktestView;
import view.GraphView;
import view.MainLayoutView;
import view.MapView;
import view.ViewManager;
import view.WatchlistView;
import view.WatchlistView.CommodityRow;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import use_case.watchlist.WatchlistCommodityDataAccessInterface;
import java.util.Optional;

import interface_adapter.price_history.PriceHistoryViewModel;
import view.PriceHistoryViewBinder;

import data_access.DemoCommodityMarketData;
import use_case.market_data.CommodityMarketDataAccessInterface;
import java.time.Clock;

import data_access.CachedCommodityMarketDataAccessObject;
import data_access.DatabentoCommodityMarketDataAccessObject;
import data_access.DatabentoHttpClient;
import data_access.DatabentoPriceParser;

import entity.CommodityCatalog;
import entity.CommodityDefinition;
import java.util.stream.Collectors;

public class AppBuilder {
    private String ticker = "ZW=F";
    private String period = "1m";

    public MainLayoutView build() {
        WatchlistView watchlist = new WatchlistView();

        PriceHistoryViewModel priceHistoryViewModel =
                new PriceHistoryViewModel();

        new PriceHistoryViewBinder(
                priceHistoryViewModel,
                watchlist
        );

        Clock clock = Clock.systemUTC();

        CommodityMarketDataAccessInterface marketData;

        String dataSource = System.getenv("AGRIBERG_DATA_SOURCE");

        if ("databento".equalsIgnoreCase(dataSource)) {
            String apiKey = System.getenv("DATABENTO_API_KEY");

            if (apiKey == null || apiKey.isBlank()) {
                throw new IllegalStateException(
                        "DATABENTO_API_KEY is not configured."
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

        } else {
            marketData = DemoCommodityMarketData.create(clock);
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
                        watchlist
                );

        CommodityQuotesRequestHandler quotesHandler =
                new CommodityQuotesRequestHandler(
                        marketData,
                        quotesViewModel,
                        clock
                );

        watchlist.setOnCommoditySelected(selected -> {
            ticker = selected;
            watchlist.setChartVisible(true);
            historyHandler.request(ticker, period);
        });

        watchlist.setOnTimeRangeSelected(selected -> {
            period = selected;
            historyHandler.request(ticker, period);
        });

        watchlist.setOnSearch(quotesBinder::setSearchQuery);

        ViewManager manager = new ViewManager();
        manager.addView("Watchlist", watchlist);
        manager.addView("Graph", new GraphView());
        manager.addView("Map", new MapView());
        manager.addView("Backtest", new BacktestView());
        manager.showView("Watchlist");

        watchlist.setListPlaceholder("Loading commodity prices...");

        List<String> commodityIds = CommodityCatalog.getAll()
                .stream()
                .map(CommodityDefinition::getId)
                .collect(Collectors.toList());

        quotesHandler.load(commodityIds);

        return new MainLayoutView(manager);
    }
}
