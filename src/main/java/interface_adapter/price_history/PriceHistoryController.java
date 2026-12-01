package interface_adapter.price_history;

import use_case.price_history.PriceHistoryInputBoundary;
import use_case.price_history.PriceHistoryInputData;

import java.time.Instant;
import java.util.Objects;

public class PriceHistoryController {

    private final PriceHistoryInputBoundary interactor;

    public PriceHistoryController(
            PriceHistoryInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    public void execute(
            String commodityId,
            Instant startInclusive,
            Instant endExclusive) {

        PriceHistoryInputData inputData =
                new PriceHistoryInputData(
                        commodityId,
                        startInclusive,
                        endExclusive
                );

        interactor.execute(inputData);
    }
}
