package app;

import entity.WeatherLocation;
import interface_adapter.search_weather_locations.SearchWeatherLocationsController;
import interface_adapter.search_weather_locations.SearchWeatherLocationsViewModel;

import javafx.application.Platform;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class SearchWeatherLocationsRequestHandler {

    private final SearchWeatherLocationsController controller;
    private final SearchWeatherLocationsViewModel viewModel;

    private final Consumer<List<WeatherLocation>> onResults;
    private final Consumer<String> onError;
    private final Consumer<Runnable> uiDispatcher;

    private final AtomicLong latestRequest = new AtomicLong();

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(task -> {
                Thread thread = new Thread(
                        task, "weather-location-search");
                thread.setDaemon(true);
                return thread;
            });

    public SearchWeatherLocationsRequestHandler(
            SearchWeatherLocationsController controller,
            SearchWeatherLocationsViewModel viewModel,
            Consumer<List<WeatherLocation>> onResults,
            Consumer<String> onError) {

        this(
                controller,
                viewModel,
                onResults,
                onError,
                Platform::runLater
        );
    }

    SearchWeatherLocationsRequestHandler(
            SearchWeatherLocationsController controller,
            SearchWeatherLocationsViewModel viewModel,
            Consumer<List<WeatherLocation>> onResults,
            Consumer<String> onError,
            Consumer<Runnable> uiDispatcher) {

        this.controller = Objects.requireNonNull(controller);
        this.viewModel = Objects.requireNonNull(viewModel);
        this.onResults = Objects.requireNonNull(onResults);
        this.onError = Objects.requireNonNull(onError);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    public void search(String query) {
        Objects.requireNonNull(query);

        long requestId = latestRequest.incrementAndGet();

        executor.execute(() -> {
            try {
                controller.search(query);

                List<WeatherLocation> results =
                        List.copyOf(viewModel.getLocations());

                uiDispatcher.accept(() -> {
                    if (requestId == latestRequest.get()) {
                        onResults.accept(results);
                    }
                });

            } catch (RuntimeException exception) {
                uiDispatcher.accept(() -> {
                    if (requestId == latestRequest.get()) {
                        onError.accept(
                                "Unable to search cities. Try again."
                        );
                    }
                });
            }
        });
    }

    public void shutdown() {
        latestRequest.incrementAndGet();
        executor.shutdownNow();
    }
}
