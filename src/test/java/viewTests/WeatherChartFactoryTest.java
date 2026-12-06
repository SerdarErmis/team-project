package viewTests;

import entity.DailyWeather;
import entity.HourlyWeather;
import entity.WeatherLocation;
import entity.WeatherTimeRange;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.control.Label;

import org.junit.BeforeClass;
import org.junit.Test;

import use_case.view_weather_history.ViewWeatherHistoryOutputData;
import view.WeatherChartFactory;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class WeatherChartFactoryTest {

    private static final WeatherLocation LONDON =
            new WeatherLocation(
                    "London",
                    "United Kingdom",
                    51.51,
                    -0.13,
                    "Europe/London"
            );

    @BeforeClass
    public static void startToolkit() {
        try {
            Platform.startup(
                    () -> Platform.setImplicitExit(false)
            );
        } catch (IllegalStateException alreadyStarted) {
            // JavaFX was initialized by another test.
        }
    }

    private static void onFx(Runnable action) throws Exception {
        FutureTask<Void> task = new FutureTask<>(action, null);
        Platform.runLater(task);
        task.get(10, TimeUnit.SECONDS);
    }

    private static List<DailyWeather> dailyData() {
        return List.of(
                new DailyWeather(
                        LocalDate.of(2026, 1, 31),
                        12, 3, 2, 18, 70
                ),
                new DailyWeather(
                        LocalDate.of(2026, 2, 1),
                        15, 6, 1, 12, 65
                ),
                new DailyWeather(
                        LocalDate.of(2026, 2, 2),
                        14, 5, 5, 20, 80
                )
        );
    }

    private static ViewWeatherHistoryOutputData dailyOutput(
            WeatherTimeRange range) {

        return new ViewWeatherHistoryOutputData(
                LONDON,
                range,
                dailyData(),
                List.of()
        );
    }

    @Test
    public void testTemperatureHasTwoDailySeries()
            throws Exception {

        onFx(() -> {
            Node node = WeatherChartFactory.createChart(
                    dailyOutput(WeatherTimeRange.ONE_WEEK),
                    "Temperature"
            );

            assertTrue(node instanceof LineChart);

            LineChart<?, ?> chart = (LineChart<?, ?>) node;

            assertEquals(2, chart.getData().size());
            assertEquals("High",
                    chart.getData().get(0).getName());
            assertEquals("Low",
                    chart.getData().get(1).getName());

            assertEquals(3,
                    chart.getData().get(0).getData().size());
        });
    }

    @Test
    public void testHourlyTemperatureHasOneSeries()
            throws Exception {

        onFx(() -> {
            List<HourlyWeather> hourly = List.of(
                    new HourlyWeather(
                            Instant.parse("2026-02-01T10:00:00Z"),
                            8, 0, 10, 70
                    ),
                    new HourlyWeather(
                            Instant.parse("2026-02-01T11:00:00Z"),
                            10, 0, 12, 65
                    )
            );

            ViewWeatherHistoryOutputData data =
                    new ViewWeatherHistoryOutputData(
                            LONDON,
                            WeatherTimeRange.ONE_DAY,
                            List.of(),
                            hourly
                    );

            Node node = WeatherChartFactory.createChart(
                    data, "Temperature");

            assertTrue(node instanceof LineChart);

            LineChart<?, ?> chart = (LineChart<?, ?>) node;

            assertEquals(1, chart.getData().size());
            assertEquals(2,
                    chart.getData().get(0).getData().size());
        });
    }

    @Test
    public void testYearlyRainfallAggregatesMonths()
            throws Exception {

        onFx(() -> {
            Node node = WeatherChartFactory.createChart(
                    dailyOutput(WeatherTimeRange.ONE_YEAR),
                    "Rainfall"
            );

            assertTrue(node instanceof BarChart);

            BarChart<?, ?> chart = (BarChart<?, ?>) node;

            assertEquals(1, chart.getData().size());

            // January and February produce two bars.
            assertEquals(2,
                    chart.getData().get(0).getData().size());

            Number january = (Number) chart.getData()
                    .get(0).getData().get(0).getYValue();

            Number february = (Number) chart.getData()
                    .get(0).getData().get(1).getYValue();

            assertEquals(2.0, january.doubleValue(), 0.001);
            assertEquals(6.0, february.doubleValue(), 0.001);
        });
    }

    @Test
    public void testWindAndHumidityAreLineCharts()
            throws Exception {

        onFx(() -> {
            ViewWeatherHistoryOutputData data =
                    dailyOutput(WeatherTimeRange.ONE_MONTH);

            assertTrue(
                    WeatherChartFactory.createChart(
                            data, "Wind Speed") instanceof LineChart
            );

            assertTrue(
                    WeatherChartFactory.createChart(
                            data, "Humidity") instanceof LineChart
            );
        });
    }

    @Test
    public void testMissingObservationsShowPlaceholder()
            throws Exception {

        onFx(() -> {
            ViewWeatherHistoryOutputData empty =
                    new ViewWeatherHistoryOutputData(
                            LONDON,
                            WeatherTimeRange.ONE_MONTH,
                            List.of(),
                            List.of()
                    );

            Node node = WeatherChartFactory.createChart(
                    empty, "Temperature");

            assertTrue(node instanceof Label);
        });
    }

    @Test
    public void testMonthlyRainfallPreservesDailyValues()
            throws Exception {

        onFx(() -> {
            BarChart<?, ?> chart = (BarChart<?, ?>)
                    WeatherChartFactory.createChart(
                            dailyOutput(WeatherTimeRange.ONE_MONTH),
                            "Rainfall"
                    );

            // Three observations should produce three bars.
            assertEquals(1, chart.getData().size());
            assertEquals(3,
                    chart.getData().get(0).getData().size());

            Number first = (Number) chart.getData()
                    .get(0).getData().get(0).getYValue();

            Number second = (Number) chart.getData()
                    .get(0).getData().get(1).getYValue();

            Number third = (Number) chart.getData()
                    .get(0).getData().get(2).getYValue();

            assertEquals(2.0, first.doubleValue(), 0.001);
            assertEquals(1.0, second.doubleValue(), 0.001);
            assertEquals(5.0, third.doubleValue(), 0.001);
        });
    }

    @Test
    public void testHourlyWeatherIndicators()
            throws Exception {

        onFx(() -> {
            HourlyWeather observation = new HourlyWeather(
                    Instant.parse("2026-02-01T10:00:00Z"),
                    8.0,
                    1.5,
                    18.0,
                    75.0
            );

            ViewWeatherHistoryOutputData output =
                    new ViewWeatherHistoryOutputData(
                            LONDON,
                            WeatherTimeRange.ONE_DAY,
                            List.of(),
                            List.of(observation)
                    );

            LineChart<?, ?> wind = (LineChart<?, ?>)
                    WeatherChartFactory.createChart(
                            output, "Wind Speed");

            LineChart<?, ?> humidity = (LineChart<?, ?>)
                    WeatherChartFactory.createChart(
                            output, "Humidity");

            BarChart<?, ?> rainfall = (BarChart<?, ?>)
                    WeatherChartFactory.createChart(
                            output, "Rainfall");

            Number windValue = (Number) wind.getData()
                    .get(0).getData().get(0).getYValue();

            Number humidityValue = (Number) humidity.getData()
                    .get(0).getData().get(0).getYValue();

            Number rainfallValue = (Number) rainfall.getData()
                    .get(0).getData().get(0).getYValue();

            assertEquals(18.0, windValue.doubleValue(), 0.001);
            assertEquals(75.0, humidityValue.doubleValue(), 0.001);
            assertEquals(1.5, rainfallValue.doubleValue(), 0.001);
        });
    }

    @Test
    public void testAllIndicatorsHandleEmptyData()
            throws Exception {

        onFx(() -> {
            ViewWeatherHistoryOutputData empty =
                    new ViewWeatherHistoryOutputData(
                            LONDON,
                            WeatherTimeRange.ONE_MONTH,
                            List.of(),
                            List.of()
                    );

            for (String indicator : List.of(
                    "Temperature",
                    "Rainfall",
                    "Wind Speed",
                    "Humidity")) {

                Node chart = WeatherChartFactory.createChart(
                        empty,
                        indicator
                );

                assertTrue(
                        indicator + " should show a placeholder",
                        chart instanceof Label
                );
            }
        });
    }
}
