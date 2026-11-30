package entity;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class CommodityPriceSnapshot {

    private final String commodityId;
    private final double latestClose;
    private final double previousClose;
    private final Instant updatedAt;
    private final List<Double> recentCloses;

    public CommodityPriceSnapshot(
            String commodityId,
            double latestClose,
            double previousClose,
            Instant updatedAt,
            List<Double> recentCloses) {

        if (commodityId == null || commodityId.isBlank()) {
            throw new IllegalArgumentException("Missing commodity ID");
        }

        if (!Double.isFinite(latestClose) || latestClose <= 0
                || !Double.isFinite(previousClose) || previousClose <= 0) {
            throw new IllegalArgumentException("Invalid closing prices");
        }

        Objects.requireNonNull(updatedAt);
        Objects.requireNonNull(recentCloses);

        if (recentCloses.isEmpty() || recentCloses.stream()
                .anyMatch(price -> price == null
                        || !Double.isFinite(price) || price <= 0)) {
            throw new IllegalArgumentException("Invalid price history");
        }

        this.commodityId = commodityId;
        this.latestClose = latestClose;
        this.previousClose = previousClose;
        this.updatedAt = updatedAt;
        this.recentCloses = List.copyOf(recentCloses);
    }

    public String getCommodityId() {
        return commodityId;
    }

    public double getLatestClose() {
        return latestClose;
    }

    public double getPreviousClose() {
        return previousClose;
    }

    public double getChangePercent() {
        return (latestClose - previousClose) / previousClose * 100;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<Double> getRecentCloses() {
        return recentCloses;
    }
}
