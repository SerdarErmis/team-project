package app;

import entity.WeatherLocation;
import interface_adapter.search_weather_locations.SearchWeatherLocationsController;
import interface_adapter.search_weather_locations.SearchWeatherLocationsViewModel;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class SearchWeatherLocationsRequestHandlerTest {

    private static WeatherLocation wichita() {
        return new WeatherLocation(
                "Wichita",
                "United States",
                37.69,
                -97.34,
                "America/Chicago"
        );
    }

    @Test
    public void testSuccessfulSearch() throws InterruptedException {
        SearchWeatherLocationsViewModel viewModel =
                new SearchWeatherLocationsViewModel();

        SearchWeatherLocationsController controller =
                new SearchWeatherLocationsController(
                        input -> viewModel.setResults(
                                input.getQuery(),
                                List.of(wichita())
                        )
                );

        AtomicReference<List<WeatherLocation>> received =
                new AtomicReference<>();

        AtomicReference<String> error = new AtomicReference<>();

        CountDownLatch completed = new CountDownLatch(1);

        SearchWeatherLocationsRequestHandler handler =
                new SearchWeatherLocationsRequestHandler(
                        controller,
                        viewModel,
                        results -> {
                            received.set(results);
                            completed.countDown();
                        },
                        message -> {
                            error.set(message);
                            completed.countDown();
                        },
                        Runnable::run
                );

        try {
            handler.search("Wichita");

            assertTrue(completed.await(5, TimeUnit.SECONDS));

            assertNull(error.get());
            assertNotNull(received.get());
            assertEquals(1, received.get().size());
            assertEquals(
                    "Wichita",
                    received.get().get(0).getName()
            );

        } finally {
            handler.shutdown();
        }
    }

    @Test
    public void testSearchError() throws InterruptedException {
        SearchWeatherLocationsViewModel viewModel =
                new SearchWeatherLocationsViewModel();

        SearchWeatherLocationsController controller =
                new SearchWeatherLocationsController(input -> {
                    throw new IllegalStateException(
                            "Simulated network failure"
                    );
                });

        AtomicReference<String> receivedError =
                new AtomicReference<>();

        CountDownLatch completed = new CountDownLatch(1);

        SearchWeatherLocationsRequestHandler handler =
                new SearchWeatherLocationsRequestHandler(
                        controller,
                        viewModel,
                        results -> {
                            fail("Results should not be delivered");
                        },
                        message -> {
                            receivedError.set(message);
                            completed.countDown();
                        },
                        Runnable::run
                );

        try {
            handler.search("Wichita");

            assertTrue(completed.await(5, TimeUnit.SECONDS));

            assertEquals(
                    "Unable to search cities. Try again.",
                    receivedError.get()
            );

        } finally {
            handler.shutdown();
        }
    }

    @Test
    public void testOutdatedResultsAreIgnored()
            throws InterruptedException {

        SearchWeatherLocationsViewModel viewModel =
                new SearchWeatherLocationsViewModel();

        SearchWeatherLocationsController controller =
                new SearchWeatherLocationsController(input -> {
                    WeatherLocation location = new WeatherLocation(
                            input.getQuery(),
                            "Test Country",
                            0.0,
                            0.0,
                            "UTC"
                    );

                    viewModel.setResults(
                            input.getQuery(),
                            List.of(location)
                    );
                });

        BlockingQueue<Runnable> pendingUiUpdates =
                new LinkedBlockingQueue<>();

        List<String> displayedCities = new ArrayList<>();

        SearchWeatherLocationsRequestHandler handler =
                new SearchWeatherLocationsRequestHandler(
                        controller,
                        viewModel,
                        results -> displayedCities.add(
                                results.get(0).getName()
                        ),
                        Assert::fail,
                        pendingUiUpdates::add
                );

        try {
            handler.search("London");

            Runnable firstUpdate =
                    pendingUiUpdates.poll(
                            5, TimeUnit.SECONDS);

            assertNotNull(firstUpdate);

            handler.search("Istanbul");

            Runnable secondUpdate =
                    pendingUiUpdates.poll(
                            5, TimeUnit.SECONDS);

            assertNotNull(secondUpdate);

            // The first result is now outdated.
            firstUpdate.run();

            assertTrue(displayedCities.isEmpty());

            // Only the most recent result is displayed.
            secondUpdate.run();

            assertEquals(
                    List.of("Istanbul"),
                    displayedCities
            );

        } finally {
            handler.shutdown();
        }
    }
}
