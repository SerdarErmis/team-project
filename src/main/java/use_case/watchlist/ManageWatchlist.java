package use_case.watchlist;

import entity.WatchlistEntry;
import java.io.IOException;
import java.util.Set;

public final class ManageWatchlist {
    public interface Output {
        void showEntries(Set<WatchlistEntry> entries);
        void showError(String message);
    }

    private final WatchlistRepository repository;
    private final Output output;

    public ManageWatchlist(WatchlistRepository repository, Output output) {
        this.repository = repository;
        this.output = output;
    }

    public void load() {
        try {
            output.showEntries(repository.loadEntries());
        } catch (IOException | SecurityException exception) {
            output.showError("Could not load your watchlist.");
        }
    }

    public void setSaved(WatchlistEntry entry, boolean saved) {
        try {
            output.showEntries(repository.setEntrySaved(entry, saved));
        } catch (IOException | SecurityException exception) {
            output.showError("Could not save your watchlist. Please try again.");
        }
    }
}
