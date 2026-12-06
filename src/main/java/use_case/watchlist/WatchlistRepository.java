package use_case.watchlist;

import entity.WatchlistEntry;
import java.io.IOException;
import java.util.Set;

public interface WatchlistRepository {
    Set<WatchlistEntry> loadEntries() throws IOException;
    Set<WatchlistEntry> setEntrySaved(WatchlistEntry entry, boolean saved) throws IOException;
}
