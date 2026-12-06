package interface_adapter.search_weather_locations;

import entity.WeatherLocation;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Objects;

public final class SearchWeatherLocationsViewModel {

    private final PropertyChangeSupport support =
            new PropertyChangeSupport(this);

    private String query = "";
    private List<WeatherLocation> locations = List.of();

    public String getQuery() {
        return query;
    }

    public List<WeatherLocation> getLocations() {
        return locations;
    }

    public void setResults(
            String query,
            List<WeatherLocation> locations) {

        this.query = Objects.requireNonNull(query);
        this.locations = List.copyOf(locations);

        support.firePropertyChange(
                "locations",
                null,
                this.locations
        );
    }

    public void addPropertyChangeListener(
            PropertyChangeListener listener) {

        support.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(
            PropertyChangeListener listener) {

        support.removePropertyChangeListener(listener);
    }
}
