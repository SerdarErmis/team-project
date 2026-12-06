package use_case.search_weather_locations;

import entity.WeatherLocation;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class SearchWeatherLocationsInteractorTest {

    @Test
    public void testSuccessfulSearch() {
        WeatherLocation wichita = new WeatherLocation(
                "Wichita",
                "United States",
                37.69,
                -97.34,
                "America/Chicago"
        );

        AtomicReference<String> receivedQuery =
                new AtomicReference<>();

        SearchWeatherLocationsDataAccessInterface gateway =
                query -> {
                    receivedQuery.set(query);
                    return List.of(wichita);
                };

        AtomicReference<SearchWeatherLocationsOutputData> result =
                new AtomicReference<>();

        SearchWeatherLocationsInteractor interactor =
                new SearchWeatherLocationsInteractor(
                        gateway,
                        result::set
                );

        interactor.execute(
                new SearchWeatherLocationsInputData("  Wichita  ")
        );

        assertEquals("Wichita", receivedQuery.get());
        assertEquals("Wichita", result.get().getQuery());
        assertEquals(1, result.get().getLocations().size());
        assertSame(wichita, result.get().getLocations().get(0));
    }

    @Test
    public void testBlankQuerySkipsDataAccess() {
        SearchWeatherLocationsDataAccessInterface gateway =
                query -> {
                    fail("Gateway should not be called");
                    return List.of();
                };

        AtomicReference<SearchWeatherLocationsOutputData> result =
                new AtomicReference<>();

        SearchWeatherLocationsInteractor interactor =
                new SearchWeatherLocationsInteractor(
                        gateway,
                        result::set
                );

        interactor.execute(
                new SearchWeatherLocationsInputData("   ")
        );

        assertEquals("", result.get().getQuery());
        assertTrue(result.get().getLocations().isEmpty());
    }

    @Test
    public void testOutputCopiesLocationList() {
        WeatherLocation london = new WeatherLocation(
                "London",
                "United Kingdom",
                51.51,
                -0.13,
                "Europe/London"
        );

        WeatherLocation londonOntario = new WeatherLocation(
                "London",
                "Canada",
                42.98,
                -81.25,
                "America/Toronto"
        );

        List<WeatherLocation> locations = new ArrayList<>();
        locations.add(london);
        locations.add(londonOntario);

        SearchWeatherLocationsDataAccessInterface gateway =
                query -> locations;

        AtomicReference<SearchWeatherLocationsOutputData> result =
                new AtomicReference<>();

        SearchWeatherLocationsInteractor interactor =
                new SearchWeatherLocationsInteractor(
                        gateway,
                        result::set
                );

        interactor.execute(
                new SearchWeatherLocationsInputData("London")
        );

        locations.clear();

        assertEquals(2, result.get().getLocations().size());
        assertEquals(
                "United Kingdom",
                result.get().getLocations().get(0).getCountry()
        );
        assertEquals(
                "Canada",
                result.get().getLocations().get(1).getCountry()
        );
    }
}
