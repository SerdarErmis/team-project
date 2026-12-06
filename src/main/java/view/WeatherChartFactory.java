package view;

import entity.DailyWeather;
import entity.HourlyWeather;
import entity.WeatherLocation;

import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.util.StringConverter;

import use_case.view_weather_history.ViewWeatherHistoryOutputData;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

public final class WeatherChartFactory {

    private WeatherChartFactory() {
    }

    public static Node createTemperatureChart(
            ViewWeatherHistoryOutputData data) {

        Objects.requireNonNull(data);

        boolean hourly = data.getRange().usesHourlyData();

        if (hourly && data.getHourlyWeather().isEmpty()) {
            return emptyChart();
        }

        if (!hourly && data.getDailyWeather().isEmpty()) {
            return emptyChart();
        }

        NumberAxis xAxis = hourly
                ? createHourlyAxis(
                data.getHourlyWeather(),
                data.getLocation())
                : createDailyAxis(data.getDailyWeather());

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Temperature (°C)");
        yAxis.setMinorTickVisible(false);

        LineChart<Number, Number> chart =
                new LineChart<>(xAxis, yAxis);

        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(true);
        chart.setHorizontalGridLinesVisible(true);
        chart.setVerticalGridLinesVisible(false);

        chart.getStyleClass().addAll(
                "weather-data-chart",
                "weather-temperature-chart"
        );

        if (hourly) {
            addHourlyTemperature(chart, data.getHourlyWeather());
        } else {
            addDailyTemperatures(chart, data.getDailyWeather());
        }

        return chart;
    }

    private static void addDailyTemperatures(
            LineChart<Number, Number> chart,
            List<DailyWeather> observations) {

        XYChart.Series<Number, Number> highs =
                new XYChart.Series<>();
        highs.setName("High");

        XYChart.Series<Number, Number> lows =
                new XYChart.Series<>();
        lows.setName("Low");

        LocalDate firstDate = observations.get(0).getDate();

        for (DailyWeather observation : observations) {
            long day = ChronoUnit.DAYS.between(
                    firstDate,
                    observation.getDate()
            );

            highs.getData().add(
                    new XYChart.Data<>(
                            day,
                            observation.getMaxTemperatureC()
                    )
            );

            lows.getData().add(
                    new XYChart.Data<>(
                            day,
                            observation.getMinTemperatureC()
                    )
            );
        }

        chart.getData().addAll(highs, lows);
    }

    private static void addHourlyTemperature(
            LineChart<Number, Number> chart,
            List<HourlyWeather> observations) {

        XYChart.Series<Number, Number> temperatures =
                new XYChart.Series<>();

        temperatures.setName("Temperature");

        Instant firstTime =
                observations.get(0).getTimestamp();

        for (HourlyWeather observation : observations) {
            double elapsedHours = Duration.between(
                    firstTime,
                    observation.getTimestamp()
            ).toMinutes() / 60.0;

            temperatures.getData().add(
                    new XYChart.Data<>(
                            elapsedHours,
                            observation.getTemperatureC()
                    )
            );
        }

        chart.getData().add(temperatures);
    }

    private static NumberAxis createDailyAxis(
            List<DailyWeather> observations) {

        LocalDate firstDate = observations.get(0).getDate();
        LocalDate lastDate = observations.get(
                observations.size() - 1).getDate();

        long days = ChronoUnit.DAYS.between(
                firstDate, lastDate);

        double upperBound = Math.max(1, days);

        double tickUnit;

        if (days >= 60) {
            tickUnit = 30;
        } else if (days >= 20) {
            tickUnit = 5;
        } else {
            tickUnit = 1;
        }

        NumberAxis axis =
                new NumberAxis(0, upperBound, tickUnit);

        axis.setMinorTickVisible(false);

        DateTimeFormatter formatter = days >= 60
                ? DateTimeFormatter.ofPattern("MMM yy")
                : DateTimeFormatter.ofPattern("MMM d");

        axis.setTickLabelFormatter(
                new StringConverter<Number>() {

                    @Override
                    public String toString(Number value) {
                        LocalDate date = firstDate.plusDays(
                                Math.round(value.doubleValue()));

                        return formatter.format(date);
                    }

                    @Override
                    public Number fromString(String value) {
                        return 0;
                    }
                }
        );

        return axis;
    }

    private static NumberAxis createHourlyAxis(
            List<HourlyWeather> observations,
            WeatherLocation location) {

        Instant first = observations.get(0).getTimestamp();
        Instant last = observations.get(
                observations.size() - 1).getTimestamp();

        double hours = Duration.between(
                first, last).toMinutes() / 60.0;

        double upperBound = Math.max(1, hours);
        double tickUnit = hours >= 18 ? 4 : 1;

        NumberAxis axis =
                new NumberAxis(0, upperBound, tickUnit);

        axis.setMinorTickVisible(false);

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("HH:mm")
                        .withZone(location.getTimeZone());

        axis.setTickLabelFormatter(
                new StringConverter<Number>() {

                    @Override
                    public String toString(Number value) {
                        Instant timestamp = first.plusSeconds(
                                Math.round(
                                        value.doubleValue() * 3600)
                        );

                        return formatter.format(timestamp);
                    }

                    @Override
                    public Number fromString(String value) {
                        return 0;
                    }
                }
        );

        return axis;
    }

    private static Label emptyChart() {
        Label label = new Label(
                "No temperature observations available."
        );

        label.getStyleClass().add("weather-placeholder");

        return label;
    }
}
