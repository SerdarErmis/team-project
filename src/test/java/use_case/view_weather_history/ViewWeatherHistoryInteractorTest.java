package use_case.view_weather_history;

import entity.DailyWeather;
import entity.HourlyWeather;
import entity.WeatherLocation;
import entity.WeatherTimeRange;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class ViewWeatherHistoryInteractorTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-05T18:00:00Z"),
            ZoneOffset.UTC
    );

    private static WeatherLocation wichita() {
        return new WeatherLocation(
                "Wichita",
                "United States",
                37.69,
                -97.34,
                "America/Chicago"
        );
    }

    private static final class FakeWeatherGateway
            implements ViewWeatherHistoryDataAccessInterface {

        private LocalDate dailyStart;
        private LocalDate dailyEnd;
        private Instant hourlyStart;
        private Instant hourlyEnd;

        private int dailyCalls;
        private int hourlyCalls;

        private List<DailyWeather> dailyResults = List.of();
        private List<HourlyWeather> hourlyResults = List.of();

        @Override
        public List<DailyWeather> getDailyWeather(
                WeatherLocation location,
                LocalDate startInclusive,
                LocalDate endInclusive) {

            dailyCalls++;
            dailyStart = startInclusive;
            dailyEnd = endInclusive;
            return dailyResults;
        }

        @Override
        public List<HourlyWeather> getHourlyWeather(
                WeatherLocation location,
                Instant startInclusive,
                Instant endExclusive) {

            hourlyCalls++;
            hourlyStart = startInclusive;
            hourlyEnd = endExclusive;
            return hourlyResults;
        }
    }

    private static ViewWeatherHistoryOutputData execute(
            FakeWeatherGateway gateway,
            WeatherLocation location,
            WeatherTimeRange range,
            Clock clock) {

        AtomicReference<ViewWeatherHistoryOutputData> result =
                new AtomicReference<>();

        ViewWeatherHistoryInteractor interactor =
                new ViewWeatherHistoryInteractor(
                        gateway,
                        result::set,
                        clock
                );

        interactor.execute(
                new ViewWeatherHistoryInputData(location, range)
        );

        assertNotNull(result.get());
        return result.get();
    }

    @Test
    public void testOneDayRequestsHourlyData() {
        FakeWeatherGateway gateway = new FakeWeatherGateway();

        HourlyWeather observation = new HourlyWeather(
                Instant.parse("2026-12-04T12:00:00Z"),
                20.0, 0.0, 12.0, 60.0
        );

        gateway.hourlyResults = List.of(observation);

        ViewWeatherHistoryOutputData output = execute(
                gateway,
                wichita(),
                WeatherTimeRange.ONE_DAY,
                FIXED_CLOCK
        );

        assertEquals(1, gateway.hourlyCalls);
        assertEquals(0, gateway.dailyCalls);

        assertEquals(
                Instant.parse("2026-12-04T06:00:00Z"),
                gateway.hourlyStart
        );
        assertEquals(
                Instant.parse("2026-12-05T06:00:00Z"),
                gateway.hourlyEnd
        );

        assertEquals(
                WeatherTimeRange.ONE_DAY,
                output.getRange()
        );
        assertTrue(output.getDailyWeather().isEmpty());
        assertEquals(1, output.getHourlyWeather().size());
        assertSame(observation, output.getHourlyWeather().get(0));
    }

    @Test
    public void testOneWeekRequestsSevenCompleteDays() {
        FakeWeatherGateway gateway = new FakeWeatherGateway();

        ViewWeatherHistoryOutputData output = execute(
                gateway,
                wichita(),
                WeatherTimeRange.ONE_WEEK,
                FIXED_CLOCK
        );

        assertEquals(1, gateway.dailyCalls);
        assertEquals(0, gateway.hourlyCalls);

        assertEquals(
                LocalDate.of(2026, 11, 28),
                gateway.dailyStart
        );
        assertEquals(
                LocalDate.of(2026, 12, 4),
                gateway.dailyEnd
        );

        assertTrue(output.getHourlyWeather().isEmpty());
    }

    @Test
    public void testOneMonthRequestsThirtyCompleteDays() {
        FakeWeatherGateway gateway = new FakeWeatherGateway();

        execute(
                gateway,
                wichita(),
                WeatherTimeRange.ONE_MONTH,
                FIXED_CLOCK
        );

        assertEquals(1, gateway.dailyCalls);
        assertEquals(
                LocalDate.of(2026, 11, 5),
                gateway.dailyStart
        );
        assertEquals(
                LocalDate.of(2026, 12, 4),
                gateway.dailyEnd
        );
    }

    @Test
    public void testOneYearRequests365CompleteDays() {
        FakeWeatherGateway gateway = new FakeWeatherGateway();

        DailyWeather observation = new DailyWeather(
                LocalDate.of(2026, 12, 4),
                15.0, 3.0, 2.0, 20.0, 65.0
        );

        gateway.dailyResults = List.of(observation);

        ViewWeatherHistoryOutputData output = execute(
                gateway,
                wichita(),
                WeatherTimeRange.ONE_YEAR,
                FIXED_CLOCK
        );

        assertEquals(1, gateway.dailyCalls);
        assertEquals(0, gateway.hourlyCalls);

        assertEquals(
                LocalDate.of(2025, 12, 5),
                gateway.dailyStart
        );
        assertEquals(
                LocalDate.of(2026, 12, 4),
                gateway.dailyEnd
        );

        assertEquals(1, output.getDailyWeather().size());
        assertSame(observation, output.getDailyWeather().get(0));
        assertTrue(output.getHourlyWeather().isEmpty());
    }

    @Test
    public void testUsesSelectedCityTimeZone() {
        FakeWeatherGateway gateway = new FakeWeatherGateway();

        Clock clock = Clock.fixed(
                Instant.parse("2026-12-05T02:00:00Z"),
                ZoneOffset.UTC
        );

        execute(
                gateway,
                wichita(),
                WeatherTimeRange.ONE_WEEK,
                clock
        );

        // At 02:00 UTC, the date in Wichita is Dec 4.
        // Its last complete local day is therefore Dec 3.
        assertEquals(
                LocalDate.of(2026, 11, 27),
                gateway.dailyStart
        );
        assertEquals(
                LocalDate.of(2026, 12, 3),
                gateway.dailyEnd
        );
    }
}
