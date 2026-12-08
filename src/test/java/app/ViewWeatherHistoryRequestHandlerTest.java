package app;

import entity.DailyWeather;
import entity.WeatherLocation;
import entity.WeatherTimeRange;

import interface_adapter.view_weather_history.ViewWeatherHistoryController;

import org.junit.Assert;
import org.junit.Test;

import use_case.view_weather_history.ViewWeatherHistoryOutputData;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

import use_case.view_weather_history.ViewWeatherHistoryRequestInputBoundary;

public class ViewWeatherHistoryRequestHandlerTest {

    private static ViewWeatherHistoryController createController(
            ViewWeatherHistoryRequestInputBoundary requestInteractor) {

        return new ViewWeatherHistoryController(requestInteractor);
    }

    private static WeatherLocation location(String city) {
        return new WeatherLocation(
                city,
                "Test Country",
                0.0,
                0.0,
                "UTC"
        );
    }

    @Test
    public void testSuccessfulWeatherLoad()
            throws InterruptedException {

        DailyWeather observation = new DailyWeather(
                LocalDate.of(2026, 10, 1),
                23.3, 16.5, 2.5, 28.3, 65.0
        );

        ViewWeatherHistoryController controller =
                createController((input, outputBoundary) ->
                        outputBoundary.present(
                                new ViewWeatherHistoryOutputData(
                                        input.getLocation(),
                                        input.getRange(),
                                        List.of(observation),
                                        List.of()
                                )
                        )
                );

        AtomicInteger loadingCount = new AtomicInteger();

        AtomicReference<ViewWeatherHistoryOutputData> received =
                new AtomicReference<>();

        AtomicReference<String> error =
                new AtomicReference<>();

        CountDownLatch completed = new CountDownLatch(1);

        ViewWeatherHistoryRequestHandler handler =
                new ViewWeatherHistoryRequestHandler(
                        controller,
                        loadingCount::incrementAndGet,
                        result -> {
                            received.set(result);
                            completed.countDown();
                        },
                        message -> {
                            error.set(message);
                            completed.countDown();
                        },
                        Runnable::run
                );

        try {
            handler.loadHistory(
                    location("Wichita"),
                    WeatherTimeRange.ONE_YEAR
            );

            assertTrue(completed.await(5, TimeUnit.SECONDS));

            assertEquals(1, loadingCount.get());
            assertNull(error.get());
            assertNotNull(received.get());

            assertEquals(
                    "Wichita",
                    received.get().getLocation().getName()
            );

            assertEquals(
                    WeatherTimeRange.ONE_YEAR,
                    received.get().getRange()
            );

            assertEquals(
                    1,
                    received.get().getDailyWeather().size()
            );

            assertSame(
                    observation,
                    received.get().getDailyWeather().get(0)
            );

            assertTrue(
                    received.get().getHourlyWeather().isEmpty()
            );

        } finally {
            handler.shutdown();
        }
    }

    @Test
    public void testWeatherLoadError()
            throws InterruptedException {

        ViewWeatherHistoryController controller =
                createController((input, outputBoundary) -> {
                    throw new IllegalStateException(
                            "Simulated API failure"
                    );
                });

        AtomicReference<String> receivedError =
                new AtomicReference<>();

        CountDownLatch completed = new CountDownLatch(1);

        ViewWeatherHistoryRequestHandler handler =
                new ViewWeatherHistoryRequestHandler(
                        controller,
                        () -> {},
                        result -> fail(
                                "Results should not be delivered"
                        ),
                        message -> {
                            receivedError.set(message);
                            completed.countDown();
                        },
                        Runnable::run
                );

        try {
            handler.loadHistory(
                    location("Wichita"),
                    WeatherTimeRange.ONE_MONTH
            );

            assertTrue(completed.await(5, TimeUnit.SECONDS));

            assertEquals(
                    "Unable to load weather history. Try again.",
                    receivedError.get()
            );

        } finally {
            handler.shutdown();
        }
    }

    @Test
    public void testOutdatedWeatherResultsAreIgnored()
            throws InterruptedException {

        ViewWeatherHistoryController controller =
                createController((input, outputBoundary) ->
                        outputBoundary.present(
                                new ViewWeatherHistoryOutputData(
                                        input.getLocation(),
                                        input.getRange(),
                                        List.of(),
                                        List.of()
                                )
                        )
                );

        BlockingQueue<Runnable> pendingUiUpdates =
                new LinkedBlockingQueue<>();

        List<String> displayedCities = new ArrayList<>();
        AtomicInteger loadingCount = new AtomicInteger();

        ViewWeatherHistoryRequestHandler handler =
                new ViewWeatherHistoryRequestHandler(
                        controller,
                        loadingCount::incrementAndGet,
                        result -> displayedCities.add(
                                result.getLocation().getName()
                        ),
                        Assert::fail,
                        pendingUiUpdates::add
                );

        try {
            handler.loadHistory(
                    location("London"),
                    WeatherTimeRange.ONE_WEEK
            );

            Runnable firstLoading =
                    pendingUiUpdates.poll(5, TimeUnit.SECONDS);

            Runnable firstResult =
                    pendingUiUpdates.poll(5, TimeUnit.SECONDS);

            assertNotNull(firstLoading);
            assertNotNull(firstResult);

            handler.loadHistory(
                    location("Istanbul"),
                    WeatherTimeRange.ONE_MONTH
            );

            Runnable secondLoading =
                    pendingUiUpdates.poll(5, TimeUnit.SECONDS);

            Runnable secondResult =
                    pendingUiUpdates.poll(5, TimeUnit.SECONDS);

            assertNotNull(secondLoading);
            assertNotNull(secondResult);

            // The London request is now outdated.
            firstLoading.run();
            firstResult.run();

            assertEquals(0, loadingCount.get());
            assertTrue(displayedCities.isEmpty());

            // Only the latest request should update the UI.
            secondLoading.run();
            secondResult.run();

            assertEquals(1, loadingCount.get());

            assertEquals(
                    List.of("Istanbul"),
                    displayedCities
            );

        } finally {
            handler.shutdown();
        }
    }
}
