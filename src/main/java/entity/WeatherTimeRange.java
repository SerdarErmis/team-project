package entity;

public enum WeatherTimeRange {

    ONE_DAY("1d", 1, true),
    ONE_WEEK("1w", 7, false),
    ONE_MONTH("1m", 30, false),
    ONE_YEAR("1y", 365, false);

    private final String label;
    private final int days;
    private final boolean hourly;

    WeatherTimeRange(String label, int days, boolean hourly) {
        this.label = label;
        this.days = days;
        this.hourly = hourly;
    }

    public String getLabel() {
        return label;
    }

    public int getDays() {
        return days;
    }

    public boolean usesHourlyData() {
        return hourly;
    }

    public static WeatherTimeRange fromLabel(String label) {
        for (WeatherTimeRange range : values()) {
            if (range.label.equals(label)) {
                return range;
            }
        }

        throw new IllegalArgumentException(
                "Unknown weather time range: " + label);
    }
}
