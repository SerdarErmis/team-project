package data_access;

import entity.PriceBar;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class MarketDataPriceHistoryAdapterTest {

  /** "Today" is 2026-12-04, so the data ends before 2026-12-03 (start of yesterday). */
  private static final Clock TODAY = Clock.fixed(Instant.parse("2026-12-04T15:00:00Z"), ZoneOffset.UTC);
  private static final Instant FIRST_DAY = Instant.parse("2023-01-01T00:00:00Z");
  private static final Instant LAST_DAY = Instant.parse("2026-12-04T00:00:00Z");

  private InMemoryCommodityMarketDataAccessObject marketData;
  private MarketDataPriceHistoryAdapter adapter;

  @Before
  public void setUp() {
    // Wheat prices for every day from 2023-01-01 to 2026-12-04 (including "today").
    marketData = new InMemoryCommodityMarketDataAccessObject();
    for (Instant day = FIRST_DAY; !day.isAfter(LAST_DAY); day = day.plus(1, ChronoUnit.DAYS)) {
      marketData.addPriceBar("ZW", new PriceBar(day, 100, 101, 99, 100, 10));
    }
    adapter = new MarketDataPriceHistoryAdapter(marketData, TODAY);
  }

  @Test
  public void returnsTheLastNYearsUpToTheDayBeforeYesterday() throws IOException {
    List<PriceBar> prices = adapter.getDailyPrices("ZW", 2);

    // Ends before 2026-12-03 (start of yesterday) and starts exactly 2 years earlier.
    assertEquals(Instant.parse("2024-12-03T00:00:00Z"), prices.get(0).getTimestamp());
    assertEquals(Instant.parse("2026-12-02T00:00:00Z"), prices.get(prices.size() - 1).getTimestamp());
    assertEquals(730, prices.size()); // 2024-12-03 .. 2026-12-02, no leap day in between
  }

  @Test
  public void acceptsYahooStyleAndLowerCaseTickers() throws IOException {
    int expected = adapter.getDailyPrices("ZW", 1).size();
    assertEquals(expected, adapter.getDailyPrices("zw=f", 1).size());
    assertEquals(expected, adapter.getDailyPrices(" ZW ", 1).size());
  }

  @Test
  public void unknownCommodityGivesAnEmptyList() throws IOException {
    assertTrue(adapter.getDailyPrices("GOLD", 5).isEmpty());
    assertTrue(adapter.getDailyPrices(null, 5).isEmpty());
  }

  @Test
  public void knownCommodityWithNoDataGivesAnEmptyList() throws IOException {
    assertTrue(adapter.getDailyPrices("ZC", 5).isEmpty()); // corn is in the catalog, but has no prices here
  }

  @Test
  public void dataSourceFailureBecomesIOException() {
    MarketDataPriceHistoryAdapter failing = new MarketDataPriceHistoryAdapter(
        (id, start, end) -> {
          throw new IllegalStateException("Databento connection failed");
        }, TODAY);

    IOException e = assertThrows(IOException.class, () -> failing.getDailyPrices("ZW", 1));
    assertTrue(e.getMessage().contains("Databento connection failed"));
  }

  @Test
  public void zeroYearsIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> adapter.getDailyPrices("ZW", 0));
  }
}