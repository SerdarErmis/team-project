package entity;

import java.time.LocalDate;
import java.util.Objects;

/**
 * One day of trading prices for a commodity: the open, high, close and low
 */

public class PriceBar {
    private final LocalDate date;
    private final double open;
    private final double high;
    private final double low;
    private final double close;

    public PriceBar(LocalDate date, double open, double high, double low, double close){
        this.date = Objects.requireNonNull(date, "date");
        this.open = open;
        this.high = high;
        this.low = low;
        this.close = close;
    }
    public LocalDate getDate() { return date; }
    public double getOpen() { return open; }
    public double getHigh() { return high; }
    public double getLow() { return low; }
    public double getClose() { return close; }
}
