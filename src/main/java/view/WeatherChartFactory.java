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

import entity.WeatherTimeRange;

import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;

import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

public final class WeatherChartFactory {

    private WeatherChartFactory() {
    }

    public static Node createChart(
            ViewWeatherHistoryOutputData data,
            String indicator) {

        Objects.requireNonNull(data);
        Objects.requireNonNull(indicator);

        switch (indicator) {
            case "Temperature":
                return createTemperatureChart(data);

            case "Rainfall":
                return createRainfallChart(data);

            case "Wind Speed":
                return createWindSpeedChart(data);

            case "Humidity":
                return createHumidityChart(data);

            default:
                Label placeholder = new Label(
                        indicator + " chart is not implemented yet."
                );

                placeholder.getStyleClass().add(
                        "weather-placeholder"
                );

                return placeholder;
        }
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

    public static Node createRainfallChart(
            ViewWeatherHistoryOutputData data) {

        Objects.requireNonNull(data);

        boolean hourly = data.getRange().usesHourlyData();

        if (hourly && data.getHourlyWeather().isEmpty()) {
            return emptyRainfallChart();
        }

        if (!hourly && data.getDailyWeather().isEmpty()) {
            return emptyRainfallChart();
        }

        CategoryAxis xAxis = new CategoryAxis();

        xAxis.setTickLabelRotation(
                data.getRange() == WeatherTimeRange.ONE_MONTH
                        ? -90
                        : -45
        );

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Precipitation (mm)");
        yAxis.setForceZeroInRange(true);
        yAxis.setMinorTickVisible(false);

        BarChart<String, Number> chart =
                new BarChart<>(xAxis, yAxis);

        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setCategoryGap(2);
        chart.setBarGap(0);
        chart.setHorizontalGridLinesVisible(true);
        chart.setVerticalGridLinesVisible(false);

        chart.getStyleClass().addAll(
                "weather-data-chart",
                "weather-rainfall-chart"
        );

        XYChart.Series<String, Number> rainfall =
                new XYChart.Series<>();

        rainfall.setName("Precipitation");

        if (hourly) {
            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern("HH:mm")
                            .withZone(data.getLocation().getTimeZone());

            for (HourlyWeather observation :
                    data.getHourlyWeather()) {

                String time = formatter.format(
                        observation.getTimestamp());

                rainfall.getData().add(
                        new XYChart.Data<>(
                                time,
                                observation.getPrecipitationMm()
                        )
                );
            }

        } else if (data.getRange() == WeatherTimeRange.ONE_YEAR) {

            Map<YearMonth, Double> monthlyTotals =
                    new LinkedHashMap<>();

            for (DailyWeather observation :
                    data.getDailyWeather()) {

                YearMonth month =
                        YearMonth.from(observation.getDate());

                monthlyTotals.merge(
                        month,
                        observation.getPrecipitationMm(),
                        Double::sum
                );
            }

            for (Map.Entry<YearMonth, Double> entry :
                    monthlyTotals.entrySet()) {

                rainfall.getData().add(
                        new XYChart.Data<>(
                                entry.getKey().toString(),
                                entry.getValue()
                        )
                );
            }

        } else {

            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern("M/d");

            for (DailyWeather observation :
                    data.getDailyWeather()) {

                rainfall.getData().add(
                        new XYChart.Data<>(
                                observation.getDate().format(formatter),
                                observation.getPrecipitationMm()
                        )
                );
            }
        }

        chart.getData().add(rainfall);

        return chart;
    }

    private static Label emptyRainfallChart() {
        Label label = new Label(
                "No precipitation observations available."
        );

        label.getStyleClass().add("weather-placeholder");

        return label;
    }

    public static Node createWindSpeedChart(
            ViewWeatherHistoryOutputData data) {

        Objects.requireNonNull(data);

        boolean hourly = data.getRange().usesHourlyData();

        if (hourly && data.getHourlyWeather().isEmpty()) {
            return emptyWindChart();
        }

        if (!hourly && data.getDailyWeather().isEmpty()) {
            return emptyWindChart();
        }

        NumberAxis xAxis = hourly
                ? createHourlyAxis(
                data.getHourlyWeather(),
                data.getLocation())
                : createDailyAxis(data.getDailyWeather());

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(hourly
                ? "Wind speed (km/h)"
                : "Maximum wind speed (km/h)");
        yAxis.setForceZeroInRange(true);
        yAxis.setMinorTickVisible(false);

        LineChart<Number, Number> chart =
                new LineChart<>(xAxis, yAxis);

        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);
        chart.setHorizontalGridLinesVisible(true);
        chart.setVerticalGridLinesVisible(false);

        chart.getStyleClass().addAll(
                "weather-data-chart",
                "weather-wind-chart"
        );

        XYChart.Series<Number, Number> wind =
                new XYChart.Series<>();

        wind.setName("Wind Speed");

        if (hourly) {
            Instant firstTime =
                    data.getHourlyWeather().get(0).getTimestamp();

            for (HourlyWeather observation :
                    data.getHourlyWeather()) {

                double elapsedHours = Duration.between(
                        firstTime,
                        observation.getTimestamp()
                ).toMinutes() / 60.0;

                wind.getData().add(
                        new XYChart.Data<>(
                                elapsedHours,
                                observation.getWindSpeedKmh()
                        )
                );
            }

        } else {
            LocalDate firstDate =
                    data.getDailyWeather().get(0).getDate();

            for (DailyWeather observation :
                    data.getDailyWeather()) {

                long day = ChronoUnit.DAYS.between(
                        firstDate,
                        observation.getDate()
                );

                wind.getData().add(
                        new XYChart.Data<>(
                                day,
                                observation.getMaxWindSpeedKmh()
                        )
                );
            }
        }

        chart.getData().add(wind);

        return chart;
    }

    private static Label emptyWindChart() {
        Label label = new Label(
                "No wind speed observations available."
        );

        label.getStyleClass().add("weather-placeholder");

        return label;
    }

    public static Node createHumidityChart(
            ViewWeatherHistoryOutputData data) {

        Objects.requireNonNull(data);

        boolean hourly = data.getRange().usesHourlyData();

        if (hourly && data.getHourlyWeather().isEmpty()) {
            return emptyHumidityChart();
        }

        if (!hourly && data.getDailyWeather().isEmpty()) {
            return emptyHumidityChart();
        }

        NumberAxis xAxis = hourly
                ? createHourlyAxis(
                data.getHourlyWeather(),
                data.getLocation())
                : createDailyAxis(data.getDailyWeather());

        NumberAxis yAxis = new NumberAxis(0, 100, 20);
        yAxis.setLabel("Relative humidity (%)");
        yAxis.setMinorTickVisible(false);

        LineChart<Number, Number> chart =
                new LineChart<>(xAxis, yAxis);

        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);
        chart.setHorizontalGridLinesVisible(true);
        chart.setVerticalGridLinesVisible(false);

        chart.getStyleClass().addAll(
                "weather-data-chart",
                "weather-humidity-chart"
        );

        XYChart.Series<Number, Number> humidity =
                new XYChart.Series<>();

        humidity.setName("Relative Humidity");

        if (hourly) {
            Instant firstTime =
                    data.getHourlyWeather().get(0).getTimestamp();

            for (HourlyWeather observation :
                    data.getHourlyWeather()) {

                double elapsedHours = Duration.between(
                        firstTime,
                        observation.getTimestamp()
                ).toMinutes() / 60.0;

                humidity.getData().add(
                        new XYChart.Data<>(
                                elapsedHours,
                                observation.getRelativeHumidityPercent()
                        )
                );
            }

        } else {
            LocalDate firstDate =
                    data.getDailyWeather().get(0).getDate();

            for (DailyWeather observation :
                    data.getDailyWeather()) {

                long day = ChronoUnit.DAYS.between(
                        firstDate,
                        observation.getDate()
                );

                humidity.getData().add(
                        new XYChart.Data<>(
                                day,
                                observation.getMeanRelativeHumidityPercent()
                        )
                );
            }
        }

        chart.getData().add(humidity);

        return chart;
    }

    private static Label emptyHumidityChart() {
        Label label = new Label(
                "No humidity observations available."
        );

        label.getStyleClass().add("weather-placeholder");

        return label;
    }

    private static Label emptyChart() {
        Label label = new Label(
                "No temperature observations available."
        );

        label.getStyleClass().add("weather-placeholder");

        return label;
    }
}
