package use_case.search_weather_locations;

import entity.WeatherLocation;
import java.util.List;

public interface SearchWeatherLocationsDataAccessInterface {

    List<WeatherLocation> searchLocations(String query);
}
