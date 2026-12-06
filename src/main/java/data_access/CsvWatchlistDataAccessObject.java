package data_access;

import entity.WatchlistEntry;
import entity.WeatherLocation;
import use_case.watchlist.WatchlistRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DateTimeException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Persists commodity tickers and the locations used to request city weather. */
public final class CsvWatchlistDataAccessObject implements WatchlistRepository {
    private static final String TICKER_COLUMN = "ticker";
    private static final List<String> HEADER =
            List.of("type", TICKER_COLUMN, "name", "country", "latitude", "longitude", "timezone");
    // Different windows can open separate repository instances for the same local file.
    private static final Object FILE_LOCK = new Object();
    private final Path file;
    private final Preferences legacyPreferences;

    public CsvWatchlistDataAccessObject(Path file) {
        this(file, null);
    }

    public CsvWatchlistDataAccessObject(Path file, Preferences legacyPreferences) {
        this.file = file.toAbsolutePath();
        this.legacyPreferences = legacyPreferences;
    }

    @Override
    public Set<WatchlistEntry> loadEntries() throws IOException {
        if (Files.notExists(file)) {
            return updateFile(entries -> { });
        }
        return Set.copyOf(readCsv());
    }

    private Set<WatchlistEntry> initialEntries() throws IOException {
        Set<WatchlistEntry> entries = new LinkedHashSet<>();
        if (legacyPreferences != null) {
            try {
                for (String ticker : new WatchlistPreferences(legacyPreferences).load()) {
                    entries.add(WatchlistEntry.commodity(ticker));
                }
            } catch (BackingStoreException exception) {
                throw new IOException("Could not migrate the existing watchlist.", exception);
            }
        }
        return entries;
    }

    private Set<WatchlistEntry> readCsv() throws IOException {
        Set<WatchlistEntry> entries = new LinkedHashSet<>();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader()
                     .setSkipHeaderRecord(true).get().parse(reader)) {
            boolean legacy = parser.getHeaderNames().equals(List.of(TICKER_COLUMN));
            if (!legacy && !parser.getHeaderNames().equals(HEADER)) {
                throw new IOException("Unexpected watchlist CSV header.");
            }
            for (CSVRecord row : parser) {
                if (!row.isConsistent()) {
                    throw new IOException("Invalid watchlist row " + row.getRecordNumber());
                }
                entries.add(legacy ? WatchlistEntry.commodity(row.get(0)) : parseEntry(row));
            }
            return entries;
        } catch (UncheckedIOException exception) {
            throw exception.getCause();
        } catch (IllegalArgumentException | DateTimeException exception) {
            throw new IOException("Invalid watchlist CSV.", exception);
        }
    }

    private static WatchlistEntry parseEntry(CSVRecord row) throws IOException {
        switch (row.get("type")) {
            case "COMMODITY":
                for (String column : HEADER.subList(2, HEADER.size())) {
                    if (!row.get(column).isEmpty()) {
                        throw new IOException("Unexpected city data in commodity row " + row.getRecordNumber());
                    }
                }
                return WatchlistEntry.commodity(row.get(TICKER_COLUMN));
            case "CITY":
                if (!row.get(TICKER_COLUMN).isEmpty()) {
                    throw new IOException("Unexpected ticker in city row " + row.getRecordNumber());
                }
                return WatchlistEntry.city(new WeatherLocation(row.get("name"), row.get("country"),
                        Double.parseDouble(row.get("latitude")), Double.parseDouble(row.get("longitude")),
                        row.get("timezone")));
            default:
                throw new IOException("Unknown watchlist entry type at row " + row.getRecordNumber());
        }
    }

    @Override
    public Set<WatchlistEntry> setEntrySaved(WatchlistEntry entry, boolean saved) throws IOException {
        Objects.requireNonNull(entry);
        return updateFile(entries -> {
            if (saved) {
                entries.add(entry);
            } else {
                entries.remove(entry);
            }
        });
    }

    private Set<WatchlistEntry> updateFile(Consumer<Set<WatchlistEntry>> edit) throws IOException {
        synchronized (FILE_LOCK) {
            Files.createDirectories(file.getParent());
            // Lock a stable sibling because each save replaces the CSV itself.
            Path lockFile = file.resolveSibling(file.getFileName() + ".lock");
            try (FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 FileLock lock = channel.lock()) {
                Set<WatchlistEntry> entries = Files.notExists(file) ? initialEntries() : readCsv();
                edit.accept(entries);
                write(entries);
                return Set.copyOf(entries);
            }
        }
    }

    /** Commodity-only access for existing callers. */
    public Set<String> load() throws IOException {
        return tickers(loadEntries());
    }

    public Set<String> setSaved(String ticker, boolean saved) throws IOException {
        return tickers(setEntrySaved(WatchlistEntry.commodity(ticker), saved));
    }

    private static Set<String> tickers(Set<WatchlistEntry> entries) {
        return entries.stream().filter(entry -> !entry.isCity()).map(WatchlistEntry::getTicker)
                .collect(Collectors.toUnmodifiableSet());
    }

    private void write(Set<WatchlistEntry> entries) throws IOException {
        Path temporary = Files.createTempFile(file.getParent(), "watchlist-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8);
                 CSVPrinter printer = new CSVPrinter(writer,
                         CSVFormat.DEFAULT.builder().setHeader(HEADER.toArray(new String[0])).get())) {
                List<String[]> records = entries.stream()
                        .map(CsvWatchlistDataAccessObject::toRecord)
                        .sorted(Arrays::compare)
                        .collect(Collectors.toUnmodifiableList());
                for (String[] row : records) {
                    printer.printRecord((Object[]) row);
                }
            }
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static String[] toRecord(WatchlistEntry entry) {
        if (!entry.isCity()) {
            return new String[]{"COMMODITY", entry.getTicker(), "", "", "", "", ""};
        }
        WeatherLocation city = entry.getLocation();
        return new String[]{"CITY", "", city.getName(), city.getCountry(),
                Double.toString(city.getLatitude()), Double.toString(city.getLongitude()), city.getTimeZone().getId()};
    }
}
