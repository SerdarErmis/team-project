
package entity;

import org.junit.Test;
import java.time.Instant;

import static org.junit.Assert.*;

public class PriceBarTest {

    @Test
    public void testValidPriceBar() {
        Instant time = Instant.parse("2026-11-20T00:00:00Z");

        PriceBar bar = new PriceBar(
                time, 500, 520, 490, 510, 1000
        );

        assertEquals(500, bar.getOpen(), 0.001);
        assertEquals(520, bar.getHigh(), 0.001);
        assertEquals(490, bar.getLow(), 0.001);
        assertEquals(510, bar.getClose(), 0.001);
        assertEquals(1000, bar.getVolume());
        assertEquals(time, bar.getTimestamp());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidHigh() {
        new PriceBar(
                Instant.now(), 500, 480, 490, 510, 1000
        );
    }

    @Test(expected = IllegalArgumentException.class)
    public void testNegativeVolume() {
        new PriceBar(
                Instant.now(), 500, 520, 490, 510, -1
        );
    }
}
