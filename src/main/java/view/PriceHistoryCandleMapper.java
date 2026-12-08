package view;

import entity.PriceBar;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Objects;

public final class PriceHistoryCandleMapper {

    private PriceHistoryCandleMapper() {
    }

    public static List<PricesView.Candle> toCandles(
            List<PriceBar> priceBars) {

        Objects.requireNonNull(priceBars);

        return priceBars.stream()
                .map(bar -> new PricesView.Candle(
                        bar.getOpen(), bar.getHigh(), bar.getLow(), bar.getClose()))
                .collect(Collectors.toUnmodifiableList());
    }
}
