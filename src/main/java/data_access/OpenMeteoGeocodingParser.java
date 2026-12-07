package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import entity.WeatherLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class OpenMeteoGeocodingParser {

    public List<WeatherLocation> parse(String json) {
        Objects.requireNonNull(json);

        JsonObject response =
                JsonParser.parseString(json).getAsJsonObject();

        if (response.has("error")
                && response.get("error").getAsBoolean()) {
            String reason = response.has("reason")
                    ? response.get("reason").getAsString()
                    : "Open-Meteo geocoding error";

            throw new JsonParseException(reason);
        }

        JsonArray results = response.getAsJsonArray("results");

        if (results == null) {
            return List.of();
        }

        List<WeatherLocation> locations = new ArrayList<>();

        for (JsonElement element : results) {
            JsonObject item = element.getAsJsonObject();

            WeatherLocation location = new WeatherLocation(
                    item.get("name").getAsString(),
                    item.get("country").getAsString(),
                    item.get("latitude").getAsDouble(),
                    item.get("longitude").getAsDouble(),
                    item.get("timezone").getAsString()
            );

            locations.add(location);
        }

        return List.copyOf(locations);
    }
}
