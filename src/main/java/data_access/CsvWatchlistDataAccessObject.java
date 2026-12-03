package data_access;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.TreeSet;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Stores membership only; prices are still retrieved from the market-data source. */
public final class CsvWatchlistDataAccessObject {
    private final Path file;
    private final Preferences legacyPreferences;

    public CsvWatchlistDataAccessObject(Path file) {
        this(file, null);
    }

    public CsvWatchlistDataAccessObject(Path file, Preferences legacyPreferences) {
        this.file = file.toAbsolutePath();
        this.legacyPreferences = legacyPreferences;
    }

    public synchronized Set<String> load() throws IOException {
        if (Files.notExists(file)) {
            Set<String> initial = Set.of();
            if (legacyPreferences != null) {
                try {
                    initial = new WatchlistPreferences(legacyPreferences).load();
                } catch (BackingStoreException exception) {
                    throw new IOException("Could not migrate the existing watchlist.", exception);
                }
            }
            write(initial);
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader()
                     .setSkipHeaderRecord(true).get().parse(reader)) {
            if (!parser.getHeaderNames().equals(java.util.List.of("ticker"))) {
                throw new IOException("Watchlist CSV must have a single ticker column.");
            }
            Set<String> tickers = new TreeSet<>();
            for (CSVRecord row : parser) {
                if (row.size() != 1 || row.get(0).isBlank()) {
                    throw new IOException("Invalid watchlist row: " + row.getRecordNumber());
                }
                tickers.add(row.get(0).trim());
            }
            return Set.copyOf(tickers);
        } catch (UncheckedIOException exception) {
            throw exception.getCause();
        } catch (IllegalArgumentException exception) {
            throw new IOException("Invalid watchlist CSV.", exception);
        }
    }

    public synchronized Set<String> setSaved(String ticker, boolean saved) throws IOException {
        if (ticker == null || ticker.isBlank()) {
            throw new IllegalArgumentException("A ticker is required.");
        }
        Set<String> tickers = new TreeSet<>(load());
        if (saved) {
            tickers.add(ticker.trim());
        } else {
            tickers.remove(ticker.trim());
        }
        write(tickers);
        return Set.copyOf(tickers);
    }

    private void write(Set<String> tickers) throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "watchlist-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8);
                 CSVPrinter printer = new CSVPrinter(writer,
                         CSVFormat.DEFAULT.builder().setHeader("ticker").get())) {
                for (String ticker : new TreeSet<>(tickers)) {
                    printer.printRecord(ticker);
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
}
