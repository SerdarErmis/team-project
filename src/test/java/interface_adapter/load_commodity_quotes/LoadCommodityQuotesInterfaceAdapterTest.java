package interface_adapter.load_commodity_quotes;

import entity.CommodityPriceSnapshot;
import org.junit.Test;
import use_case.load_commodity_quotes.LoadCommodityQuotesInputData;
import use_case.load_commodity_quotes.LoadCommodityQuotesOutputData;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class LoadCommodityQuotesInterfaceAdapterTest {

    @Test
    public void testControllerForwardsInput() {
        AtomicReference<LoadCommodityQuotesInputData> received =
                new AtomicReference<>();

        LoadCommodityQuotesController controller =
                new LoadCommodityQuotesController(received::set);

        Instant end = Instant.parse("2026-11-29T00:00:00Z");

        controller.execute(List.of("ZW", "ZC"), end);

        assertEquals(
                List.of("ZW", "ZC"),
                received.get().getCommodityIds()
        );
        assertEquals(end, received.get().getEndExclusive());
    }

    @Test
    public void testPresenterFormatsQuotes() {
        LoadCommodityQuotesViewModel model =
                new LoadCommodityQuotesViewModel();

        LoadCommodityQuotesPresenter presenter =
                new LoadCommodityQuotesPresenter(model);

        CommodityPriceSnapshot snapshot =
                new CommodityPriceSnapshot(
                        "ZW",
                        510.0,
                        500.0,
                        Instant.parse("2026-11-27T00:00:00Z"),
                        List.of(490.0, 500.0, 510.0)
                );

        presenter.prepareSuccessView(
                new LoadCommodityQuotesOutputData(
                        List.of(snapshot),
                        List.of("ZC")
                )
        );

        assertEquals(1, model.getRows().size());

        CommodityQuoteRowState row = model.getRows().get(0);

        assertEquals("ZW", row.getCommodityId());
        assertEquals("510.00", row.getFormattedPrice());
        assertEquals(2.0, row.getChangePercent(), 0.001);
        assertEquals(
                List.of(490.0, 500.0, 510.0),
                row.getTrend()
        );
        assertEquals(List.of("ZC"), model.getUnavailableIds());
    }

    @Test
    public void testViewModelNotifiesListeners() {
        LoadCommodityQuotesViewModel model =
                new LoadCommodityQuotesViewModel();

        AtomicInteger notifications = new AtomicInteger();

        model.addPropertyChangeListener(event -> {
            if ("state".equals(event.getPropertyName())) {
                notifications.incrementAndGet();
            }
        });

        model.setRows(List.of(), List.of("ZW"));
        model.setError("Unable to load prices");

        assertEquals(2, notifications.get());
        assertEquals(
                "Unable to load prices",
                model.getErrorMessage()
        );
        assertTrue(model.getRows().isEmpty());
    }
}
