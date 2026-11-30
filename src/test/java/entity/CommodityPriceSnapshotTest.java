package entity;

import org.junit.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.Assert.*;

public class CommodityPriceSnapshotTest {

    @Test
    public void testPriceChange() {
        CommodityPriceSnapshot snapshot =
                new CommodityPriceSnapshot(
                        "ZW",
                        510.0,
                        500.0,
                        Instant.parse("2026-11-27T00:00:00Z"),
                        List.of(490.0, 500.0, 510.0)
                );

        assertEquals(510.0, snapshot.getLatestClose(), 0.001);
        assertEquals(2.0, snapshot.getChangePercent(), 0.001);
        assertEquals(3, snapshot.getRecentCloses().size());
    }

    @Test
    public void testNegativePriceChange() {
        CommodityPriceSnapshot snapshot =
                new CommodityPriceSnapshot(
                        "ZC",
                        450.0,
                        500.0,
                        Instant.parse("2026-11-27T00:00:00Z"),
                        List.of(500.0, 475.0, 450.0)
                );

        assertEquals(-10.0, snapshot.getChangePercent(), 0.001);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidPreviousClose() {
        new CommodityPriceSnapshot(
                "ZW",
                510.0,
                0.0,
                Instant.now(),
                List.of(510.0)
        );
    }
}
