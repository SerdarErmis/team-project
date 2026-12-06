
package use_case.view_weather_history;

import entity.DailyWeather;
import entity.HourlyWeather;
import entity.WeatherLocation;
import entity.WeatherTimeRange;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

public final class ViewWeatherHistoryInteractor
        implements ViewWeatherHistoryRequestInputBoundary {

    private final ViewWeatherHistoryDataAccessInterface dataAccess;
    private final Clock clock;

    public ViewWeatherHistoryInteractor(
            ViewWeatherHistoryDataAccessInterface dataAccess,
            Clock clock) {

        this.dataAccess = Objects.requireNonNull(dataAccess);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(
            ViewWeatherHistoryInputData inputData,
            ViewWeatherHistoryOutputBoundary outputBoundary) {

        Objects.requireNonNull(inputData);
        Objects.requireNonNull(outputBoundary);

        WeatherLocation location = inputData.getLocation();
        WeatherTimeRange range = inputData.getRange();

        LocalDate today = LocalDate.ofInstant(
                clock.instant(),
                location.getTimeZone()
        );

        if (range.usesHourlyData()) {
            Instant endExclusive = today
                    .atStartOfDay(location.getTimeZone())
                    .toInstant();

            Instant startInclusive =
                    endExclusive.minus(24, ChronoUnit.HOURS);

            List<HourlyWeather> observations =
                    dataAccess.getHourlyWeather(
                            location,
                            startInclusive,
                            endExclusive
                    );

            outputBoundary.present(
                    new ViewWeatherHistoryOutputData(
                            location,
                            range,
                            List.of(),
                            observations
                    )
            );
            return;
        }

        LocalDate endInclusive = today.minusDays(1);

        LocalDate startInclusive =
                endInclusive.minusDays(range.getDays() - 1L);

        List<DailyWeather> observations =
                dataAccess.getDailyWeather(
                        location,
                        startInclusive,
                        endInclusive
                );

        outputBoundary.present(
                new ViewWeatherHistoryOutputData(
                        location,
                        range,
                        observations,
                        List.of()
                )
        );
    }
}
