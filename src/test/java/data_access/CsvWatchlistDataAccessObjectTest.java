package data_access;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import java.util.prefs.Preferences;
import static org.junit.Assert.*;

public class CsvWatchlistDataAccessObjectTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private Path file() {
        return folder.getRoot().toPath().resolve("data/watchlist.csv");
    }

    @Test public void savesUniqueTickersAndReloadsRemovals() throws Exception {
        Path file = file();
        CsvWatchlistDataAccessObject store = new CsvWatchlistDataAccessObject(file);
        assertTrue(store.load().isEmpty());
        assertEquals("ticker", Files.readAllLines(file).get(0));
        store.setSaved("ZW=F", true);
        store.setSaved("ZC=F", true);
        store.setSaved("ZC=F", true);
        CsvWatchlistDataAccessObject reopened = new CsvWatchlistDataAccessObject(file);
        assertEquals(Set.of("ZW=F", "ZC=F"), reopened.load());
        assertEquals(3, Files.readAllLines(file).size());
        reopened.setSaved("ZW=F", false);
        reopened.setSaved("ZC=F", false);
        assertTrue(new CsvWatchlistDataAccessObject(file).load().isEmpty());
    }

    @Test public void rejectsInvalidCsvWithoutOverwritingIt() throws Exception {
        Path file = file();
        Files.createDirectories(file.getParent());
        for (String content : new String[]{"price\n500\n", "ticker\nZW=F,extra\n",
                "ticker\n\"unfinished", ""}) {
            Files.writeString(file, content);
            CsvWatchlistDataAccessObject store = new CsvWatchlistDataAccessObject(file);
            assertThrows(IOException.class, () -> store.setSaved("ZC=F", true));
            assertEquals(content, Files.readString(file));
        }
    }

    @Test public void importsPreferencesOnlyWhenCsvIsMissing() throws Exception {
        Preferences legacy = Preferences.userRoot().node("csv-migration-test-" + UUID.randomUUID());
        try {
            legacy.putBoolean("ZW=F", true);
            Path file = file();
            CsvWatchlistDataAccessObject store = new CsvWatchlistDataAccessObject(file, legacy);
            assertEquals(Set.of("ZW=F"), store.load());
            store.setSaved("ZW=F", false);
            assertTrue(new CsvWatchlistDataAccessObject(file, legacy).load().isEmpty());
            assertTrue(legacy.getBoolean("ZW=F", false));
        } finally {
            legacy.removeNode();
        }
    }
}
