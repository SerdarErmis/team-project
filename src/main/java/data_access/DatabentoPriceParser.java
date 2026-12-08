package data_access;

import entity.PriceBar;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class DatabentoPriceParser {

    public List<PriceBar> parse(String csv) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        List<PriceBar> bars = new ArrayList<>();

        try (CSVParser parser = CSVParser.parse(csv, format)) {
            for (CSVRecord csvRow : parser) {
                Instant timestamp =
                        Instant.parse(csvRow.get("ts_event"));

                double open =
                        Double.parseDouble(csvRow.get("open"));
                double high =
                        Double.parseDouble(csvRow.get("high"));
                double low =
                        Double.parseDouble(csvRow.get("low"));
                double close =
                        Double.parseDouble(csvRow.get("close"));
                long volume =
                        Long.parseLong(csvRow.get("volume"));

                PriceBar bar = new PriceBar(
                        timestamp, open, high,
                        low, close, volume
                );

                bars.add(bar);
            }
        }

        bars.sort(
                Comparator.comparing(PriceBar::getTimestamp)
        );

        return bars;
    }
}
