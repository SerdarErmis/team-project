package viewTests;

import interface_adapter.load_commodity_quotes.CommodityQuoteRowState;
import org.junit.Test;
import view.CommodityQuoteRowMapper;
import view.WatchlistView;

import java.time.Instant;
import java.util.List;

import static org.junit.Assert.*;

import entity.CommodityCatalog;
import entity.CommodityDefinition;
import java.util.ArrayList;

public class CommodityQuoteRowMapperTest {
    @Test
    public void testAllEightCommodities() {
        List<CommodityQuoteRowState> states =
                new ArrayList<>();

        for (CommodityDefinition definition :
                CommodityCatalog.getAll()) {

            states.add(new CommodityQuoteRowState(
                    definition.getId(),
                    "500.00",
                    1.5,
                    Instant.parse("2026-11-27T00:00:00Z"),
                    List.of(490.0, 495.0, 500.0)
            ));
        }

        List<WatchlistView.CommodityRow> rows =
                CommodityQuoteRowMapper.toRows(states);

        assertEquals(8, rows.size());

        for (int i = 0; i < rows.size(); i++) {
            CommodityDefinition definition =
                    CommodityCatalog.getAll().get(i);

            WatchlistView.CommodityRow row = rows.get(i);

            assertEquals(definition.getName(), row.name);
            assertEquals(definition.getId() + "=F", row.ticker);
            assertEquals("500.00", row.price);
            assertEquals(1.5, row.changePercent, 0.001);

            assertArrayEquals(
                    new double[]{490.0, 495.0, 500.0},
                    row.trend,
                    0.001
            );
        }
    }

    @Test
    public void testWheatConversion() {
        CommodityQuoteRowState state =
                new CommodityQuoteRowState(
                        "ZW",
                        "590.50",
                        2.5,
                        Instant.parse("2026-11-27T00:00:00Z"),
                        List.of(580.0, 585.0, 590.5)
                );

        List<WatchlistView.CommodityRow> rows =
                CommodityQuoteRowMapper.toRows(List.of(state));

        assertEquals(1, rows.size());

        WatchlistView.CommodityRow row = rows.get(0);

        assertEquals("Chicago Wheat", row.name);
        assertEquals("ZW=F", row.ticker);
        assertEquals("590.50", row.price);
        assertEquals(2.5, row.changePercent, 0.001);

        assertArrayEquals(
                new double[]{580.0, 585.0, 590.5},
                row.trend,
                0.001
        );
    }

    @Test
    public void testMultipleCommodities() {
        CommodityQuoteRowState corn =
                new CommodityQuoteRowState(
                        "ZC",
                        "450.00",
                        -1.5,
                        Instant.parse("2026-11-27T00:00:00Z"),
                        List.of(460.0, 455.0, 450.0)
                );

        CommodityQuoteRowState soybeans =
                new CommodityQuoteRowState(
                        "ZS",
                        "1100.00",
                        1.0,
                        Instant.parse("2026-11-27T00:00:00Z"),
                        List.of(1080.0, 1090.0, 1100.0)
                );

        List<WatchlistView.CommodityRow> rows =
                CommodityQuoteRowMapper.toRows(
                        List.of(corn, soybeans)
                );

        assertEquals(2, rows.size());
        assertEquals("Corn", rows.get(0).name);
        assertEquals("ZC=F", rows.get(0).ticker);
        assertEquals("Soybeans", rows.get(1).name);
        assertEquals("ZS=F", rows.get(1).ticker);
    }

    @Test
    public void testUnsupportedCommodity() {
        CommodityQuoteRowState unknown =
                new CommodityQuoteRowState(
                        "UNKNOWN",
                        "100.00",
                        0.0,
                        Instant.parse("2026-11-27T00:00:00Z"),
                        List.of(100.0)
                );

        assertTrue(
                CommodityQuoteRowMapper.toRows(
                        List.of(unknown)
                ).isEmpty()
        );
    }
}
