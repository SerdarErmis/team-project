package data_access;

import entity.WeatherLocation;
import entity.WatchlistEntry;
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
        assertEquals("type,ticker,name,country,latitude,longitude,timezone", Files.readAllLines(file).get(0));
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

    @Test public void citiesAndLegacyCommoditiesSurviveIndependentRestarts() throws Exception {
        Path file = file();
        Files.createDirectories(file.getParent());
        Files.writeString(file, "ticker\nZC=F\n");
        WatchlistEntry corn = WatchlistEntry.commodity("ZC=F");
        WatchlistEntry first = WatchlistEntry.city(new WeatherLocation("Springfield, West", "US",
                39.8, -89.6, "America/Chicago"));
        WatchlistEntry second = WatchlistEntry.city(new WeatherLocation("Springfield, West", "US",
                44.0, -123.0, "America/Los_Angeles"));
        CsvWatchlistDataAccessObject store = new CsvWatchlistDataAccessObject(file);
        store.setEntrySaved(first, true);
        store.setEntrySaved(second, true);
        store.setEntrySaved(first, true);
        CsvWatchlistDataAccessObject reopened = new CsvWatchlistDataAccessObject(file);
        Set<WatchlistEntry> saved = reopened.loadEntries();
        assertEquals(Set.of(corn, first, second), saved);
        WeatherLocation restored = saved.stream().filter(first::equals).findFirst().get().getLocation();
        assertEquals("Springfield, West", restored.getName());
        assertEquals("US", restored.getCountry());
        assertEquals("America/Chicago", restored.getTimeZone().getId());
        reopened.setEntrySaved(first, false);
        assertEquals(Set.of(corn, second), new CsvWatchlistDataAccessObject(file).loadEntries());
        store.setSaved("ZC=F", false);
        assertEquals(Set.of(second), reopened.loadEntries());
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

    @Test public void invalidCityCannotBeOverwrittenByACommoditySave() throws Exception {
        Path file = file();
        Files.createDirectories(file.getParent());
        String header = "type,ticker,name,country,latitude,longitude,timezone\n";
        for (String row : new String[]{"CITY,,Toronto,Canada,243,-79,America/Toronto",
                "CITY,,Toronto,Canada,43,-79,Unknown/Zone", "OTHER,,Toronto,Canada,43,-79,UTC"}) {
            String original = header + row;
            Files.writeString(file, original);
            CsvWatchlistDataAccessObject store = new CsvWatchlistDataAccessObject(file);
            assertThrows(IOException.class, () -> store.setSaved("ZC=F", true));
            assertEquals(original, Files.readString(file));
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
