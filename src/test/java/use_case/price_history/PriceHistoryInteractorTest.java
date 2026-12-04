package use_case.price_history;

import data_access.InMemoryCommodityMarketDataAccessObject;
import entity.PriceBar;
import org.junit.Test;

import java.time.Instant;

import static org.junit.Assert.*;

public class PriceHistoryInteractorTest {

    private static class TestPresenter
            implements PriceHistoryOutputBoundary {

        PriceHistoryOutputData successData;
        String errorMessage;

        @Override
        public void prepareSuccessView(
                PriceHistoryOutputData outputData) {
            successData = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.errorMessage = errorMessage;
        }
    }

    @Test
    public void testSuccessfulPriceHistory() {
        InMemoryCommodityMarketDataAccessObject dao =
                new InMemoryCommodityMarketDataAccessObject();

        Instant date =
                Instant.parse("2026-11-20T00:00:00Z");

        dao.addPriceBar("ZW",
                new PriceBar(date, 500, 520, 490, 510, 1000));

        TestPresenter presenter = new TestPresenter();

        PriceHistoryInteractor interactor =
                new PriceHistoryInteractor(dao, presenter);

        interactor.execute(new PriceHistoryInputData(
                "ZW",
                Instant.parse("2026-11-19T00:00:00Z"),
                Instant.parse("2026-11-22T00:00:00Z")
        ));

        assertNull(presenter.errorMessage);
        assertNotNull(presenter.successData);
        assertEquals("ZW",
                presenter.successData.getCommodityId());
        assertEquals(1,
                presenter.successData.getPriceBars().size());
        assertEquals(510.0,
                presenter.successData.getPriceBars()
                        .get(0).getClose(), 0.001);
    }

    @Test
    public void testInvalidDateRange() {
        TestPresenter presenter = new TestPresenter();

        PriceHistoryInteractor interactor =
                new PriceHistoryInteractor(
                        new InMemoryCommodityMarketDataAccessObject(),
                        presenter);

        Instant date =
                Instant.parse("2026-11-20T00:00:00Z");

        interactor.execute(
                new PriceHistoryInputData("ZW", date, date));

        assertNull(presenter.successData);
        assertEquals("Invalid date range.",
                presenter.errorMessage);
    }

    @Test
    public void testNoAvailableData() {
        TestPresenter presenter = new TestPresenter();

        PriceHistoryInteractor interactor =
                new PriceHistoryInteractor(
                        new InMemoryCommodityMarketDataAccessObject(),
                        presenter);

        interactor.execute(new PriceHistoryInputData(
                "ZW",
                Instant.parse("2026-11-01T00:00:00Z"),
                Instant.parse("2026-11-08T00:00:00Z")
        ));

        assertNull(presenter.successData);
        assertEquals(
                "No price data available for this period.",
                presenter.errorMessage);
    }
}
