package data_access;

import entity.CommodityCatalog;
import entity.CommodityDefinition;
import entity.PriceBar;
import use_case.backtest.PriceHistoryDataAccessInterface;
import use_case.market_data.CommodityMarketDataAccessInterface;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Gives the backtest daily prices by reusing the app's shared market data
 * (Databento, demo data, or the cache in front of them).
 *
 * It turns "the last N years" into the date range the market data expects, and
 * turns its errors into what the backtest use case expects: an empty list for a
 * commodity we don't have, an IOException when the data can't be loaded.
 */
public class MarketDataPriceHistoryAdapter implements PriceHistoryDataAccessInterface {

  private final CommodityMarketDataAccessInterface marketData;
  private final Clock clock;

  public MarketDataPriceHistoryAdapter(CommodityMarketDataAccessInterface marketData) {
    this(marketData, Clock.systemUTC());
  }

  /** Lets tests fix "today". */
  public MarketDataPriceHistoryAdapter(CommodityMarketDataAccessInterface marketData, Clock clock) {
    this.marketData = Objects.requireNonNull(marketData, "marketData");
    this.clock = Objects.requireNonNull(clock, "clock");
  }

  @Override
  public List<PriceBar> getDailyPrices(String ticker, int years) throws IOException {
    if (years < 1) {
      throw new IllegalArgumentException("Years must be at least 1, got " + years);
    }
    Optional<CommodityDefinition> commodity = CommodityCatalog.findById(toCommodityId(ticker));
    if (commodity.isEmpty()) {
      return List.of();
    }

    // Same end date as the price charts: up to the start of yesterday (UTC),
    // so we never ask for a day the data provider doesn't have yet.
    LocalDate endDay = LocalDate.now(clock.withZone(ZoneOffset.UTC)).minusDays(1);
    Instant endExclusive = endDay.atStartOfDay(ZoneOffset.UTC).toInstant();
    Instant startInclusive = endDay.minusYears(years).atStartOfDay(ZoneOffset.UTC).toInstant();

    try {
      return marketData.getPriceHistory(commodity.get().getId(), startInclusive, endExclusive);
    } catch (IllegalStateException | IllegalArgumentException e) {
      // The market data throws these for network, HTTP and parsing problems.
      throw new IOException("Could not load prices for " + commodity.get().getId()
          + ": " + e.getMessage(), e);
    }
  }

  /** "zw", " ZW ", "ZW=F" -> "ZW" (the IDs used by CommodityCatalog). */
  static String toCommodityId(String ticker) {
    if (ticker == null) {
      return null;
    }
    String id = ticker.strip().toUpperCase(Locale.ROOT);
    return id.endsWith("=F") ? id.substring(0, id.length() - 2) : id;
  }
}