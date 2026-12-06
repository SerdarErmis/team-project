package app;

import entity.WeatherLocation;
import entity.WeatherTimeRange;

import interface_adapter.view_weather_history.ViewWeatherHistoryController;

import javafx.application.Platform;

import use_case.view_weather_history.ViewWeatherHistoryOutputData;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class ViewWeatherHistoryRequestHandler {

    private final ViewWeatherHistoryController controller;

    private final Runnable onLoading;
    private final Consumer<ViewWeatherHistoryOutputData> onResults;
    private final Consumer<String> onError;
    private final Consumer<Runnable> uiDispatcher;

    private final AtomicLong latestRequest = new AtomicLong();

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(task -> {
                Thread thread = new Thread(
                        task, "weather-history-loader");
                thread.setDaemon(true);
                return thread;
            });

    public ViewWeatherHistoryRequestHandler(
            ViewWeatherHistoryController controller,
            Runnable onLoading,
            Consumer<ViewWeatherHistoryOutputData> onResults,
            Consumer<String> onError) {

        this(
                controller,
                onLoading,
                onResults,
                onError,
                Platform::runLater
        );
    }

    ViewWeatherHistoryRequestHandler(
            ViewWeatherHistoryController controller,
            Runnable onLoading,
            Consumer<ViewWeatherHistoryOutputData> onResults,
            Consumer<String> onError,
            Consumer<Runnable> uiDispatcher) {

        this.controller = Objects.requireNonNull(controller);
        this.onLoading = Objects.requireNonNull(onLoading);
        this.onResults = Objects.requireNonNull(onResults);
        this.onError = Objects.requireNonNull(onError);
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher);
    }

    public void loadHistory(
            WeatherLocation location,
            WeatherTimeRange range) {

        Objects.requireNonNull(location);
        Objects.requireNonNull(range);

        long requestId = latestRequest.incrementAndGet();

        uiDispatcher.accept(() -> {
            if (requestId == latestRequest.get()) {
                onLoading.run();
            }
        });

        executor.execute(() -> {
            try {
                controller.loadHistory(
                        location,
                        range,
                        results -> uiDispatcher.accept(() -> {
                            if (requestId == latestRequest.get()) {
                                onResults.accept(results);
                            }
                        })
                );

            } catch (RuntimeException exception) {
                uiDispatcher.accept(() -> {
                    if (requestId == latestRequest.get()) {
                        onError.accept(
                                "Unable to load weather history. "
                                        + "Try again."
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
