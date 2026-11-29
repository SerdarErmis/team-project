package data_access;

import entity.PriceBar;
import use_case.market_data.CommodityMarketDataAccessInterface;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class DatabentoCommodityMarketDataAccessObject
        implements CommodityMarketDataAccessInterface {

    private static final Map<String, String> SYMBOLS = Map.of(
            "ZW", "ZW.v.0",
            "ZC", "ZC.v.0",
            "ZS", "ZS.v.0"
    );

    private final DatabentoHttpClient httpClient;
    private final DatabentoPriceParser parser;

    public DatabentoCommodityMarketDataAccessObject(
            DatabentoHttpClient httpClient,
            DatabentoPriceParser parser) {

        this.httpClient = Objects.requireNonNull(httpClient);
        this.parser = Objects.requireNonNull(parser);
    }

    @Override
    public List<PriceBar> getPriceHistory(
            String commodityId,
            Instant startInclusive,
            Instant endExclusive) {

        Objects.requireNonNull(commodityId);
        Objects.requireNonNull(startInclusive);
        Objects.requireNonNull(endExclusive);

        if (!startInclusive.isBefore(endExclusive)) {
            throw new IllegalArgumentException("Invalid date range");
        }

        String symbol = SYMBOLS.get(commodityId);

        if (symbol == null) {
            throw new IllegalArgumentException(
                    "Unsupported commodity: " + commodityId);
        }

        Map<String, String> parameters = Map.of(
                "dataset", "GLBX.MDP3",
                "symbols", symbol,
                "stype_in", "continuous",
                "schema", "ohlcv-1d",
                "start", startInclusive.toString(),
                "end", endExclusive.toString(),
                "encoding", "csv",
                "compression", "none",
                "pretty_px", "true",
                "pretty_ts", "true"
        );

        String response = httpClient.post(
                "timeseries.get_range", parameters);

        try {
            return parser.parse(response);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to parse Databento price data", e);
        }
    }
}
