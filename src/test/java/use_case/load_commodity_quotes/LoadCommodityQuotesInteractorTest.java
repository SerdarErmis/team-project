package use_case.load_commodity_quotes;

import data_access.InMemoryCommodityMarketDataAccessObject;
import entity.PriceBar;
import org.junit.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.Assert.*;

public class LoadCommodityQuotesInteractorTest {

    private static class TestPresenter
            implements LoadCommodityQuotesOutputBoundary {

        LoadCommodityQuotesOutputData result;
        String error;

        @Override
        public void prepareSuccessView(
                LoadCommodityQuotesOutputData outputData) {
            result = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            error = errorMessage;
        }
    }

    @Test
    public void testSuccessfulQuotes() {
        InMemoryCommodityMarketDataAccessObject dao =
                new InMemoryCommodityMarketDataAccessObject();

        dao.addPriceBar("ZW", new PriceBar(
                Instant.parse("2026-11-20T00:00:00Z"),
                500, 510, 490, 500, 1000));

        dao.addPriceBar("ZW", new PriceBar(
                Instant.parse("2026-11-21T00:00:00Z"),
                505, 520, 500, 510, 1200));

        TestPresenter presenter = new TestPresenter();

        LoadCommodityQuotesInteractor interactor =
                new LoadCommodityQuotesInteractor(dao, presenter);

        interactor.execute(new LoadCommodityQuotesInputData(
                List.of("ZW"),
                Instant.parse("2026-11-23T00:00:00Z")
        ));

        assertNull(presenter.error);
        assertNotNull(presenter.result);
        assertEquals(1, presenter.result.getSnapshots().size());
        assertEquals(2.0,
                presenter.result.getSnapshots()
                        .get(0).getChangePercent(), 0.001);
    }

    @Test
    public void testPartialAvailability() {
        InMemoryCommodityMarketDataAccessObject dao =
                new InMemoryCommodityMarketDataAccessObject();

        dao.addPriceBar("ZC", new PriceBar(
                Instant.parse("2026-11-20T00:00:00Z"),
                450, 455, 445, 450, 1000));

        dao.addPriceBar("ZC", new PriceBar(
                Instant.parse("2026-11-21T00:00:00Z"),
                440, 450, 430, 440, 1100));

        TestPresenter presenter = new TestPresenter();

        LoadCommodityQuotesInteractor interactor =
                new LoadCommodityQuotesInteractor(dao, presenter);

        interactor.execute(new LoadCommodityQuotesInputData(
                List.of("ZW", "ZC"),
                Instant.parse("2026-11-23T00:00:00Z")
        ));

        assertNull(presenter.error);
        assertEquals(1, presenter.result.getSnapshots().size());
        assertEquals(
                List.of("ZW"), presenter.result.getUnavailableIds());
        assertTrue(presenter.result.getSnapshots()
                .get(0).getChangePercent() < 0);
    }

    @Test
    public void testInvalidRequest() {
        TestPresenter presenter = new TestPresenter();

        LoadCommodityQuotesInteractor interactor =
                new LoadCommodityQuotesInteractor(
                        new InMemoryCommodityMarketDataAccessObject(),
                        presenter);

        interactor.execute(null);

        assertEquals("Invalid commodity request.", presenter.error);
        assertNull(presenter.result);
    }
}
