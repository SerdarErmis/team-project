package entity;

import java.util.Locale;
import java.util.Objects;

/**
 * One rule of a trading strategy, e.g "SMA(20) crosses above SMA(50)" or "RSI(14) below 30".
 * It compares a left side (always an indicator) with a right side (an indicator or a number).
 */
public class Condition {
    /** The trading indicators a strategy can use. Here, PRICE refers to the closing price. */
    public enum Indicator { PRICE, SMA, EMA, RSI }

    /** How the two sides are compared. */
    public enum Comparison {
        /** Left goes from below the right side to above it on this day. */
        CROSSES_ABOVE,
        /** Left goes from above the right side to below it on this day. */
        CROSSES_BELOW,
        /** Left is above the right side on this day. */
        ABOVE,
        /** Left is below the right side on this day. */
        BELOW
    }

    /** One side of a condition: an indicator like SMA(20), or a plain number like 30. */
    public static class Operand {
        private final Indicator indicator; // null when this side is a number
        private final int period;
        private final double value;

        private Operand(Indicator indicator, int period, double value) {
            this.indicator = indicator;
            this.period = period;
            this.value = value;
        }

        /** The closing price. */
        public static Operand price() {
            return new Operand(Indicator.PRICE, 0, 0);
        }

        /** An indicator over a number of days, e.g. indicator(Indicator.SMA, 20). */
        public static Operand indicator(Indicator indicator, int period) {
            Objects.requireNonNull(indicator, "indicator");
            if (indicator == Indicator.PRICE) {
                return price();
            }
            if (period < 1) {
                throw new IllegalArgumentException(indicator + " needs a period of at least 1 day, got " + period);
            }
            return new Operand(indicator, period, 0);
        }

        /** A fixed number, e.g. the 30 in "RSI below 30". */
        public static Operand number(double value) {
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                throw new IllegalArgumentException("Not a valid number: " + value);
            }
            return new Operand(null, 0, value);
        }

        public boolean isNumber() { return indicator == null; }

        public Indicator getIndicator() { return indicator; }

        /** Number of days for SMA, EMA and RSI; 0 for PRICE and numbers. */
        public int getPeriod() { return period; }

        public double getValue() { return value; }

        @Override
        public String toString() {
            if (isNumber()) {
                return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
            }
            return indicator == Indicator.PRICE ? "price" : indicator + "(" + period + ")";
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Operand)) return false;
            Operand other = (Operand) o;
            return indicator == other.indicator && period == other.period
                    && Double.compare(value, other.value) == 0;
        }

        @Override
        public int hashCode() { return Objects.hash(indicator, period, value); }
    }

    private final Operand left;
    private final Comparison comparison;
    private final Operand right;

    public Condition(Operand left, Comparison comparison, Operand right) {
        this.left = Objects.requireNonNull(left, "left");
        this.comparison = Objects.requireNonNull(comparison, "comparison");
        this.right = Objects.requireNonNull(right, "right");
        if (left.isNumber()) {
            // "30 above RSI(14)" should be written as "RSI(14) below 30".
            throw new IllegalArgumentException("The left side of a condition must be an indicator, not a number");
        }
    }

    public Operand getLeft() { return left; }
    public Comparison getComparison() { return comparison; }
    public Operand getRight() { return right; }

    /** Readable form, e.g. "SMA(20) crosses above SMA(50)". */
    @Override
    public String toString() {
        return left + " " + comparison.name().toLowerCase(Locale.ROOT).replace('_', ' ') + " " + right;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Condition)) return false;
        Condition other = (Condition) o;
        return left.equals(other.left) && comparison == other.comparison && right.equals(other.right);
    }

    @Override
    public int hashCode() { return Objects.hash(left, comparison, right); }

}
