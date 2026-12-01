package data_access;

import entity.PriceBar;
import org.junit.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.Assert.*;

import java.time.Instant;

public class DatabentoPriceParserTest {

    private final DatabentoPriceParser parser =
            new DatabentoPriceParser();

    @Test
    public void testParsePriceBars() throws IOException {
        String csv =
                "ts_event,open,high,low,close,volume\n"
                        + "2026-11-03T00:00:00Z,510,530,500,525,1500\n"
                        + "2026-11-02T00:00:00Z,500,520,490,510,1000\n";

        List<PriceBar> bars = parser.parse(csv);

        assertEquals(2, bars.size());

        // Verify chronological ordering
        assertEquals(500.0, bars.get(0).getOpen(), 0.001);
        assertEquals(510.0, bars.get(0).getClose(), 0.001);

        assertEquals(525.0, bars.get(1).getClose(), 0.001);
        assertEquals(1500L, bars.get(1).getVolume());
    }

    @Test
    public void testEmptyHistory() throws IOException {
        String csv = "ts_event,open,high,low,close,volume\n";

        List<PriceBar> bars = parser.parse(csv);

        assertTrue(bars.isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testInvalidPriceBar() throws IOException {
        String csv =
                "ts_event,open,high,low,close,volume\n"
                        + "2026-11-02T00:00:00Z,500,480,490,510,1000\n";

        parser.parse(csv);
    }

    @Test
    public void testRealDatabentoCsvFormat() throws IOException {
        String csv =
                "ts_event,rtype,publisher_id,instrument_id,"
                        + "open,high,low,close,volume\n"
                        + "2026-11-02T00:00:00.000000000Z,"
                        + "35,1,415887,"
                        + "447.500000000,452.000000000,"
                        + "446.500000000,447.750000000,128345\n";

        List<PriceBar> bars = parser.parse(csv);

        assertEquals(1, bars.size());

        PriceBar bar = bars.get(0);

        assertEquals(447.50, bar.getOpen(), 0.001);
        assertEquals(452.00, bar.getHigh(), 0.001);
        assertEquals(446.50, bar.getLow(), 0.001);
        assertEquals(447.75, bar.getClose(), 0.001);
        assertEquals(128345L, bar.getVolume());

        assertEquals(
                Instant.parse("2026-11-02T00:00:00Z"),
                bar.getTimestamp()
        );
    }

}
