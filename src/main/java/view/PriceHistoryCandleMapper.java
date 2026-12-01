package view;

import entity.PriceBar;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class PriceHistoryCandleMapper {

    private PriceHistoryCandleMapper() {
    }

    public static List<PricesView.Candle> toCandles(
            List<PriceBar> priceBars) {

        Objects.requireNonNull(priceBars);

        List<PricesView.Candle> candles = new ArrayList<>();

        for (PriceBar bar : priceBars) {
            candles.add(new PricesView.Candle(
                    bar.getOpen(),
                    bar.getHigh(),
                    bar.getLow(),
                    bar.getClose()
            ));
        }

        return List.copyOf(candles);
    }
}
