package data_access;

import entity.DailyWeather;
import entity.HourlyWeather;
import entity.WeatherLocation;
import use_case.view_weather_history.ViewWeatherHistoryDataAccessInterface;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class OpenMeteoWeatherHistoryDataAccessObject
        implements ViewWeatherHistoryDataAccessInterface {

    private static final String BASE_URL =
            "https://archive-api.open-meteo.com/v1/archive";

    private final HttpTextClient httpClient;
    private final OpenMeteoWeatherHistoryParser parser;

    public OpenMeteoWeatherHistoryDataAccessObject(
            HttpTextClient httpClient,
            OpenMeteoWeatherHistoryParser parser) {

        this.httpClient = Objects.requireNonNull(httpClient);
        this.parser = Objects.requireNonNull(parser);
    }

    @Override
    public List<DailyWeather> getDailyWeather(
            WeatherLocation location,
            LocalDate startInclusive,
            LocalDate endInclusive) {

        validateDates(startInclusive, endInclusive);

        String variables =
                "&daily=temperature_2m_max,"
                        + "temperature_2m_min,"
                        + "precipitation_sum,"
                        + "wind_speed_10m_max,"
                        + "relative_humidity_2m_mean"
                        + "&timeformat=iso8601";

        URI uri = buildUri(
                location,
                startInclusive,
                endInclusive,
                variables
        );

        return parser.parseDaily(fetch(uri));
    }

    @Override
    public List<HourlyWeather> getHourlyWeather(
            WeatherLocation location,
            Instant startInclusive,
            Instant endExclusive) {

        Objects.requireNonNull(location);
        Objects.requireNonNull(startInclusive);
        Objects.requireNonNull(endExclusive);

        if (!startInclusive.isBefore(endExclusive)) {
            throw new IllegalArgumentException(
                    "Hourly start must precede end.");
        }

        LocalDate startDate = startInclusive
                .atZone(location.getTimeZone())
                .toLocalDate();

        LocalDate endDate = endExclusive
                .minusNanos(1)
                .atZone(location.getTimeZone())
                .toLocalDate();

        String variables =
                "&hourly=temperature_2m,"
                        + "precipitation,"
                        + "wind_speed_10m,"
                        + "relative_humidity_2m"
                        + "&timeformat=unixtime";

        URI uri = buildUri(
                location,
                startDate,
                endDate,
                variables
        );

        List<HourlyWeather> observations =
                parser.parseHourly(fetch(uri));

        List<HourlyWeather> selected = new ArrayList<>();

        for (HourlyWeather observation : observations) {
            Instant timestamp = observation.getTimestamp();

            if (!timestamp.isBefore(startInclusive)
                    && timestamp.isBefore(endExclusive)) {
                selected.add(observation);
            }
        }

        return List.copyOf(selected);
    }

    private static void validateDates(
            LocalDate startInclusive,
            LocalDate endInclusive) {

        Objects.requireNonNull(startInclusive);
        Objects.requireNonNull(endInclusive);

        if (startInclusive.isAfter(endInclusive)) {
            throw new IllegalArgumentException(
                    "Start date cannot be after end date.");
        }
    }

    private static URI buildUri(
            WeatherLocation location,
            LocalDate startDate,
            LocalDate endDate,
            String variables) {

        Objects.requireNonNull(location);

        String timezone = URLEncoder.encode(
                location.getTimeZone().getId(),
                StandardCharsets.UTF_8
        );

        return URI.create(
                BASE_URL
                        + "?latitude=" + location.getLatitude()
                        + "&longitude=" + location.getLongitude()
                        + "&start_date=" + startDate
                        + "&end_date=" + endDate
                        + "&timezone=" + timezone
                        + "&temperature_unit=celsius"
                        + "&wind_speed_unit=kmh"
                        + "&precipitation_unit=mm"
                        + variables
        );
    }

    private String fetch(URI uri) {
        try {
            return httpClient.get(uri);

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Weather history request interrupted.",
                    exception
            );

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to retrieve weather history.",
                    exception
            );
        }
    }
}
