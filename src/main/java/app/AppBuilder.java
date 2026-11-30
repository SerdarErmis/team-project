package app;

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

public class AppBuilder {
    private String ticker = "ZW=F";
    private String period = "1m";

    public MainLayoutView build() {
        List<CommodityRow> rows = List.of(
                row("Wheat", "ZW=F", "544.50", 1.2),
                row("Corn", "ZC=F", "428.25", 0.6),
                row("Soybeans", "ZS=F", "1090.75", -0.8),
                row("Oats", "ZO=F", "342.00", 0.4),
                row("Coffee", "KC=F", "315.60", 1.3),
                row("Sugar", "SB=F", "15.80", -1.1),
                row("Cotton", "CT=F", "65.40", 0.7)
        );

        Map<String, Commodity> samples = rows.stream().collect(Collectors.toMap(
                row -> row.ticker, row -> new Commodity(row.ticker, Double.parseDouble(row.price), "")));
        WatchlistViewModel model = new WatchlistViewModel();
        WatchlistPresenter presenter = new WatchlistPresenter(model);

        WatchlistCommodityDataAccessInterface commodityDAO =
                ticker -> Optional.ofNullable(samples.get(ticker));

        WatchlistInteractor selection =
                new WatchlistInteractor(commodityDAO, presenter);

        WatchlistView watchlist = new WatchlistView(model, new WatchlistController(selection));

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

        watchlist.setOnCommoditySelected(selected -> {
            ticker = selected;
            watchlist.setChartVisible(true);
            historyHandler.request(ticker, period);
        });

        watchlist.setOnTimeRangeSelected(selected -> {
            period = selected;
            historyHandler.request(ticker, period);
        });

        watchlist.setOnSearch(query -> {
            String text = query.trim().toLowerCase(Locale.ROOT);
            watchlist.setCommodities(rows.stream().filter(r -> r.name.toLowerCase(Locale.ROOT).contains(text)
                    || r.ticker.toLowerCase(Locale.ROOT).contains(text)).collect(Collectors.toList()));
            watchlist.setChartVisible(text.isEmpty());
            if (text.isEmpty()) {
                watchlist.selectCommodity(ticker);
            }
        });

        ViewManager manager = new ViewManager();
        manager.addView("Watchlist", watchlist);
        manager.addView("Graph", new GraphView());
        manager.addView("Map", new MapView());
        manager.addView("Backtest", new BacktestView());
        manager.showView("Watchlist");
        watchlist.setCommodities(rows);
        watchlist.selectCommodity(ticker);
        return new MainLayoutView(manager);
    }

    private static CommodityRow row(
            String name, String ticker,
            String price, double change) {

        double[] trend = {
                8, 11, 13, 10, 7, 9, 15, 18, 14, 10
        };

        return new CommodityRow(
                name, ticker, price, change, trend);
    }
}
