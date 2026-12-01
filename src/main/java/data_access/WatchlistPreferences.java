package data_access;

import java.util.Arrays;
import java.util.Set;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Each saved ticker has its own key in the local user's watchlist. */
public final class WatchlistPreferences {
    private final Preferences entries;

    public WatchlistPreferences(Preferences entries) {
        this.entries = entries;
    }

    public Set<String> load() throws BackingStoreException {
        return Set.copyOf(Arrays.asList(entries.keys()));
    }

    public Set<String> setSaved(String ticker, boolean saved) throws BackingStoreException {
        if (saved) {
            entries.putBoolean(ticker, true);
        } else {
            entries.remove(ticker);
        }
        entries.flush();
        return load();
    }
}
