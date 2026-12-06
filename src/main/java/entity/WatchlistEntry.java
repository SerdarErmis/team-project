package entity;

import java.util.Objects;

/** A saved commodity is identified by ticker and a city by its coordinates. */
public final class WatchlistEntry {
    private final String ticker;
    private final WeatherLocation location;

    private WatchlistEntry(String ticker, WeatherLocation location) {
        this.ticker = ticker;
        this.location = location;
    }

    public static WatchlistEntry commodity(String ticker) {
        if (ticker == null || ticker.isBlank()) {
            throw new IllegalArgumentException("A ticker is required.");
        }
        return new WatchlistEntry(ticker.strip(), null);
    }

    public static WatchlistEntry city(WeatherLocation location) {
        return new WatchlistEntry(null, Objects.requireNonNull(location));
    }

    public boolean isCity() {
        return location != null;
    }

    public String getTicker() {
        return ticker;
    }

    public WeatherLocation getLocation() {
        return location;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof WatchlistEntry)) {
            return false;
        }
        WatchlistEntry entry = (WatchlistEntry) other;
        if (isCity() && entry.isCity()) {
            return Double.compare(location.getLatitude(), entry.location.getLatitude()) == 0
                    && Double.compare(location.getLongitude(), entry.location.getLongitude()) == 0;
        }
        return Objects.equals(ticker, entry.ticker);
    }

    @Override
    public int hashCode() {
        return isCity() ? Objects.hash(location.getLatitude(), location.getLongitude()) : ticker.hashCode();
    }
}
