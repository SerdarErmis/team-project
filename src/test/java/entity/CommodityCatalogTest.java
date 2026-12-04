package entity;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

public class CommodityCatalogTest {

    @Test
    public void testEightCommoditiesAvailable() {
        assertEquals(8, CommodityCatalog.getAll().size());
    }

    @Test
    public void testLookupById() {
        CommodityDefinition oats =
                CommodityCatalog.findById("zo").orElseThrow();

        assertEquals("Oats", oats.getName());
        assertEquals("Grains", oats.getCategory());
        assertEquals("US cents/bushel", oats.getPriceUnit());
    }

    @Test
    public void testUnknownCommodity() {
        assertTrue(
                CommodityCatalog.findById("UNKNOWN").isEmpty()
        );
    }

    @Test
    public void testUniqueIds() {
        Set<String> ids = CommodityCatalog.getAll()
                .stream()
                .map(CommodityDefinition::getId)
                .collect(Collectors.toCollection(HashSet::new));

        assertEquals(8, ids.size());
    }
}
