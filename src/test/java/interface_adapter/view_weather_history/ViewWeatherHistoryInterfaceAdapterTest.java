package interface_adapter.view_weather_history;

import entity.DailyWeather;
import entity.HourlyWeather;
import entity.WeatherLocation;
import entity.WeatherTimeRange;
import org.junit.Test;
import use_case.view_weather_history.ViewWeatherHistoryInputData;
import use_case.view_weather_history.ViewWeatherHistoryOutputData;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

import use_case.view_weather_history.ViewWeatherHistoryOutputBoundary;

public class ViewWeatherHistoryInterfaceAdapterTest {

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
    public void testControllerForwardsRequest() {

        AtomicReference<ViewWeatherHistoryInputData> received =
                new AtomicReference<>();

        AtomicReference<ViewWeatherHistoryOutputBoundary>
                receivedBoundary = new AtomicReference<>();

        ViewWeatherHistoryController controller =
                new ViewWeatherHistoryController(
                        (input, outputBoundary) -> {
                            received.set(input);
                            receivedBoundary.set(outputBoundary);
                        }
                );


        WeatherLocation location = wichita();

        ViewWeatherHistoryOutputBoundary callback =
                output -> {};

        controller.loadHistory(
                location,
                WeatherTimeRange.ONE_YEAR,
                callback
        );

        assertNotNull(received.get());
        assertSame(location, received.get().getLocation());

        assertEquals(
                WeatherTimeRange.ONE_YEAR,
                received.get().getRange()
        );

        assertSame(callback, receivedBoundary.get());
    }

    @Test
    public void testPresenterUpdatesDailyWeather() {
        ViewWeatherHistoryViewModel viewModel =
                new ViewWeatherHistoryViewModel();

        ViewWeatherHistoryPresenter presenter =
                new ViewWeatherHistoryPresenter(viewModel);

        WeatherLocation location = wichita();

        DailyWeather observation = new DailyWeather(
                LocalDate.of(2026, 10, 1),
                23.3, 16.5, 54.4, 28.3, 93.0
        );

        presenter.present(new ViewWeatherHistoryOutputData(
                location,
                WeatherTimeRange.ONE_YEAR,
                List.of(observation),
                List.of()
        ));

        assertSame(location, viewModel.getLocation());
        assertEquals(
                WeatherTimeRange.ONE_YEAR,
                viewModel.getRange()
        );
        assertEquals(1, viewModel.getDailyWeather().size());
        assertSame(
                observation,
                viewModel.getDailyWeather().get(0)
        );
        assertTrue(viewModel.getHourlyWeather().isEmpty());
    }

    @Test
    public void testPresenterUpdatesHourlyWeather() {
        ViewWeatherHistoryViewModel viewModel =
                new ViewWeatherHistoryViewModel();

        ViewWeatherHistoryPresenter presenter =
                new ViewWeatherHistoryPresenter(viewModel);

        HourlyWeather observation = new HourlyWeather(
                Instant.parse("2026-10-01T12:00:00Z"),
                23.1, 0.0, 15.0, 65.0
        );

        presenter.present(new ViewWeatherHistoryOutputData(
                wichita(),
                WeatherTimeRange.ONE_DAY,
                List.of(),
                List.of(observation)
        ));

        assertEquals(
                WeatherTimeRange.ONE_DAY,
                viewModel.getRange()
        );
        assertTrue(viewModel.getDailyWeather().isEmpty());
        assertEquals(1, viewModel.getHourlyWeather().size());
        assertSame(
                observation,
                viewModel.getHourlyWeather().get(0)
        );
    }

    @Test
    public void testViewModelNotifiesListeners() {
        ViewWeatherHistoryViewModel viewModel =
                new ViewWeatherHistoryViewModel();

        AtomicReference<PropertyChangeEvent> received =
                new AtomicReference<>();

        viewModel.addPropertyChangeListener(received::set);

        viewModel.setResults(
                wichita(),
                WeatherTimeRange.ONE_WEEK,
                List.of(),
                List.of()
        );

        assertNotNull(received.get());
        assertEquals(
                "weatherHistory",
                received.get().getPropertyName()
        );
        assertEquals(
                WeatherTimeRange.ONE_WEEK,
                received.get().getNewValue()
        );
    }

    @Test
    public void testViewModelCopiesResults() {
        ViewWeatherHistoryViewModel viewModel =
                new ViewWeatherHistoryViewModel();

        DailyWeather observation = new DailyWeather(
                LocalDate.of(2026, 10, 1),
                23.3, 16.5, 54.4, 28.3, 93.0
        );

        List<DailyWeather> original = new ArrayList<>();
        original.add(observation);

        viewModel.setResults(
                wichita(),
                WeatherTimeRange.ONE_WEEK,
                original,
                List.of()
        );

        original.clear();

        assertEquals(1, viewModel.getDailyWeather().size());
        assertSame(
                observation,
                viewModel.getDailyWeather().get(0)
        );
    }

    @Test
    public void testRemovingListenerStopsNotifications() {
        ViewWeatherHistoryViewModel viewModel =
                new ViewWeatherHistoryViewModel();

        AtomicInteger notifications = new AtomicInteger();

        PropertyChangeListener listener =
                event -> notifications.incrementAndGet();

        viewModel.addPropertyChangeListener(listener);

        viewModel.setResults(
                wichita(),
                WeatherTimeRange.ONE_MONTH,
                List.of(),
                List.of()
        );

        assertEquals(1, notifications.get());

        viewModel.removePropertyChangeListener(listener);

        viewModel.setResults(
                wichita(),
                WeatherTimeRange.ONE_YEAR,
                List.of(),
                List.of()
        );

        assertEquals(1, notifications.get());
    }
}
