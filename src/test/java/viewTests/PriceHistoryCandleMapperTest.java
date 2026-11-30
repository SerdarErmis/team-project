package viewTests;

import entity.PriceBar;
import org.junit.Test;
import view.PriceHistoryCandleMapper;
import view.WatchlistView;

import java.time.Instant;
import java.util.List;

import static org.junit.Assert.*;

public class PriceHistoryCandleMapperTest {

    @Test
    public void testConversion() {
        PriceBar bar = new PriceBar(
                Instant.parse("2026-11-02T00:00:00Z"),
                500, 520, 490, 510, 1000
        );

        List<WatchlistView.Candle> candles =
                PriceHistoryCandleMapper.toCandles(
                        List.of(bar)
                );

        assertEquals(1, candles.size());

        WatchlistView.Candle candle = candles.get(0);

        assertEquals(500, candle.open, 0.001);
        assertEquals(520, candle.high, 0.001);
        assertEquals(490, candle.low, 0.001);
        assertEquals(510, candle.close, 0.001);
    }

    @Test
    public void testEmptyHistory() {
        assertTrue(
                PriceHistoryCandleMapper
                        .toCandles(List.of())
                        .isEmpty()
        );
    }
}
