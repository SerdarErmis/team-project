package interface_adapter.search_weather_locations;

import entity.WeatherLocation;
import org.junit.Test;
import use_case.search_weather_locations.SearchWeatherLocationsInputData;
import use_case.search_weather_locations.SearchWeatherLocationsOutputData;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class SearchWeatherLocationsInterfaceAdapterTest {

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
    public void testControllerForwardsSearchQuery() {
        AtomicReference<SearchWeatherLocationsInputData> received =
                new AtomicReference<>();

        SearchWeatherLocationsController controller =
                new SearchWeatherLocationsController(
                        received::set
                );

        controller.search("Wichita");

        assertNotNull(received.get());
        assertEquals(
                "Wichita",
                received.get().getQuery()
        );
    }

    @Test
    public void testPresenterUpdatesViewModel() {
        SearchWeatherLocationsViewModel viewModel =
                new SearchWeatherLocationsViewModel();

        SearchWeatherLocationsPresenter presenter =
                new SearchWeatherLocationsPresenter(viewModel);

        WeatherLocation location = wichita();

        presenter.present(
                new SearchWeatherLocationsOutputData(
                        "Wichita",
                        List.of(location)
                )
        );

        assertEquals("Wichita", viewModel.getQuery());
        assertEquals(1, viewModel.getLocations().size());
        assertSame(location, viewModel.getLocations().get(0));
    }

    @Test
    public void testViewModelNotifiesListeners() {
        SearchWeatherLocationsViewModel viewModel =
                new SearchWeatherLocationsViewModel();

        AtomicReference<PropertyChangeEvent> receivedEvent =
                new AtomicReference<>();

        viewModel.addPropertyChangeListener(
                receivedEvent::set
        );

        viewModel.setResults(
                "Wichita",
                List.of(wichita())
        );

        assertNotNull(receivedEvent.get());
        assertEquals(
                "locations",
                receivedEvent.get().getPropertyName()
        );

        assertEquals(
                viewModel.getLocations(),
                receivedEvent.get().getNewValue()
        );
    }

    @Test
    public void testViewModelCopiesResults() {
        SearchWeatherLocationsViewModel viewModel =
                new SearchWeatherLocationsViewModel();

        List<WeatherLocation> locations = new ArrayList<>();
        locations.add(wichita());

        viewModel.setResults("Wichita", locations);

        locations.clear();

        assertEquals(1, viewModel.getLocations().size());
        assertEquals(
                "Wichita",
                viewModel.getLocations().get(0).getName()
        );
    }

    @Test
    public void testRemovingListenerStopsNotifications() {
        SearchWeatherLocationsViewModel viewModel =
                new SearchWeatherLocationsViewModel();

        AtomicInteger notifications = new AtomicInteger();

        PropertyChangeListener listener =
                event -> notifications.incrementAndGet();

        viewModel.addPropertyChangeListener(listener);

        viewModel.setResults("Wichita", List.of(wichita()));

        assertEquals(1, notifications.get());

        viewModel.removePropertyChangeListener(listener);

        viewModel.setResults("Unknown", List.of());

        assertEquals(1, notifications.get());
    }
}
