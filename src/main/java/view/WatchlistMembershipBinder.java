package view;

import entity.WatchlistEntry;
import entity.WeatherLocation;
import javafx.scene.control.Alert;
import use_case.watchlist.ManageWatchlist;

import java.util.Comparator;
import java.util.Set;
import java.util.stream.Collectors;

/** Presents each confirmed membership change to all three tabs. */
public final class WatchlistMembershipBinder implements ManageWatchlist.Output {
    private final CommodityQuotesViewBinder quotes;
    private final WeatherViewBinder weather;
    private final WatchlistView watchlist;

    public WatchlistMembershipBinder(CommodityQuotesViewBinder quotes, WeatherViewBinder weather,
                                    WatchlistView watchlist) {
        this.quotes = quotes;
        this.weather = weather;
        this.watchlist = watchlist;
    }

    @Override
    public void showEntries(Set<WatchlistEntry> entries) {
        quotes.setSavedTickers(entries.stream().filter(entry -> !entry.isCity())
                .map(WatchlistEntry::getTicker).collect(Collectors.toSet()));
        watchlist.setCities(entries.stream().filter(WatchlistEntry::isCity)
                .map(WatchlistEntry::getLocation)
                .sorted(Comparator.comparing(WeatherLocation::getName).thenComparing(WeatherLocation::getCountry)
                        .thenComparingDouble(WeatherLocation::getLatitude)
                        .thenComparingDouble(WeatherLocation::getLongitude))
                .collect(Collectors.toList()));
        weather.setSavedEntries(entries);
    }

    @Override
    public void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Watchlist");
        alert.setHeaderText(null);
        alert.show();
    }
}
