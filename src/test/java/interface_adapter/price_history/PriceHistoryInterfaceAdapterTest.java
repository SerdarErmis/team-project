package interface_adapter.price_history;

import entity.PriceBar;
import org.junit.Test;
import use_case.price_history.PriceHistoryInputData;
import use_case.price_history.PriceHistoryOutputData;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class PriceHistoryInterfaceAdapterTest {

    @Test
    public void testControllerForwardsInput() {
        AtomicReference<PriceHistoryInputData> received =
                new AtomicReference<>();

        PriceHistoryController controller =
                new PriceHistoryController(received::set);

        Instant start = Instant.parse("2026-11-01T00:00:00Z");
        Instant end = Instant.parse("2026-11-08T00:00:00Z");

        controller.execute("ZW", start, end);

        assertNotNull(received.get());
        assertEquals("ZW", received.get().getCommodityId());
        assertEquals(start, received.get().getStartInclusive());
        assertEquals(end, received.get().getEndExclusive());
    }

    @Test
    public void testPresenterSuccessAndFailure() {
        PriceHistoryViewModel viewModel =
                new PriceHistoryViewModel();

        PriceHistoryPresenter presenter =
                new PriceHistoryPresenter(viewModel);

        PriceBar bar = new PriceBar(
                Instant.parse("2026-11-02T00:00:00Z"),
                500, 520, 490, 510, 1000
        );

        presenter.prepareSuccessView(
                new PriceHistoryOutputData("ZW", List.of(bar))
        );

        assertEquals("ZW", viewModel.getCommodityId());
        assertEquals(1, viewModel.getPriceBars().size());
        assertEquals(510.0,
                viewModel.getPriceBars().get(0).getClose(), 0.001);
        assertEquals("", viewModel.getErrorMessage());

        presenter.prepareFailView("Unable to load prices.");

        assertEquals("Unable to load prices.",
                viewModel.getErrorMessage());
        assertTrue(viewModel.getPriceBars().isEmpty());
        assertEquals("", viewModel.getCommodityId());
    }

    @Test
    public void testViewModelNotifiesListeners() {
        PriceHistoryViewModel viewModel =
                new PriceHistoryViewModel();

        AtomicInteger notifications = new AtomicInteger();

        viewModel.addPropertyChangeListener(event -> {
            if ("state".equals(event.getPropertyName())) {
                notifications.incrementAndGet();
            }
        });

        viewModel.setHistory("ZW", List.of());
        viewModel.setError("Test error");

        assertEquals(2, notifications.get());
    }
}
