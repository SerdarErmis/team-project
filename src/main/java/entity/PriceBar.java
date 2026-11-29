
package entity;

import java.time.Instant;
import java.util.Objects;

public class PriceBar {
    private final Instant timestamp;
    private final double open;
    private final double high;
    private final double low;
    private final double close;
    private final long volume;

    public PriceBar(Instant timestamp, double open, double high,
                    double low, double close, long volume) {
        this.timestamp = Objects.requireNonNull(timestamp);

        if (!Double.isFinite(open) || !Double.isFinite(high)
                || !Double.isFinite(low) || !Double.isFinite(close)) {
            throw new IllegalArgumentException("Prices must be finite.");
        }

        if (low > Math.min(open, close)
                || high < Math.max(open, close)
                || low > high) {
            throw new IllegalArgumentException("Invalid OHLC values.");
        }

        if (volume < 0) {
            throw new IllegalArgumentException("Volume cannot be negative.");
        }

        this.open = open;
        this.high = high;
        this.low = low;
        this.close = close;
        this.volume = volume;
    }

    public Instant getTimestamp() { return timestamp; }
    public double getOpen() { return open; }
    public double getHigh() { return high; }
    public double getLow() { return low; }
    public double getClose() { return close; }
    public long getVolume() { return volume; }
}
