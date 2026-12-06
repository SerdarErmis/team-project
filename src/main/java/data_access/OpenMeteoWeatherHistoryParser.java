package data_access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import entity.DailyWeather;
import entity.HourlyWeather;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class OpenMeteoWeatherHistoryParser {

    public List<DailyWeather> parseDaily(String json) {
        JsonObject daily = readSection(json, "daily");

        JsonArray times = requiredArray(daily, "time", -1);
        int count = times.size();

        JsonArray max = requiredArray(
                daily, "temperature_2m_max", count);
        JsonArray min = requiredArray(
                daily, "temperature_2m_min", count);
        JsonArray rain = requiredArray(
                daily, "precipitation_sum", count);
        JsonArray wind = requiredArray(
                daily, "wind_speed_10m_max", count);
        JsonArray humidity = requiredArray(
                daily, "relative_humidity_2m_mean", count);

        List<DailyWeather> observations = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            if (hasMissingValue(
                    i, times, max, min, rain, wind, humidity)) {
                continue;
            }

            observations.add(new DailyWeather(
                    LocalDate.parse(times.get(i).getAsString()),
                    max.get(i).getAsDouble(),
                    min.get(i).getAsDouble(),
                    rain.get(i).getAsDouble(),
                    wind.get(i).getAsDouble(),
                    humidity.get(i).getAsDouble()
            ));
        }

        return List.copyOf(observations);
    }

    public List<HourlyWeather> parseHourly(String json) {
        JsonObject hourly = readSection(json, "hourly");

        JsonArray times = requiredArray(hourly, "time", -1);
        int count = times.size();

        JsonArray temperature = requiredArray(
                hourly, "temperature_2m", count);
        JsonArray rain = requiredArray(
                hourly, "precipitation", count);
        JsonArray wind = requiredArray(
                hourly, "wind_speed_10m", count);
        JsonArray humidity = requiredArray(
                hourly, "relative_humidity_2m", count);

        List<HourlyWeather> observations = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            if (hasMissingValue(
                    i, times, temperature, rain, wind, humidity)) {
                continue;
            }

            observations.add(new HourlyWeather(
                    Instant.ofEpochSecond(
                            times.get(i).getAsLong()),
                    temperature.get(i).getAsDouble(),
                    rain.get(i).getAsDouble(),
                    wind.get(i).getAsDouble(),
                    humidity.get(i).getAsDouble()
            ));
        }

        return List.copyOf(observations);
    }

    private JsonObject readSection(String json, String section) {
        JsonElement element =
                JsonParser.parseString(Objects.requireNonNull(json));

        if (!element.isJsonObject()) {
            throw new JsonParseException(
                    "Expected a JSON object.");
        }

        JsonObject root = element.getAsJsonObject();

        if (root.has("error")
                && root.get("error").getAsBoolean()) {
            String reason = root.has("reason")
                    ? root.get("reason").getAsString()
                    : "Open-Meteo API error";

            throw new JsonParseException(reason);
        }

        JsonElement data = root.get(section);

        if (data == null || !data.isJsonObject()) {
            throw new JsonParseException(
                    "Missing weather section: " + section);
        }

        return data.getAsJsonObject();
    }

    private static JsonArray requiredArray(
            JsonObject data,
            String name,
            int expectedSize) {

        JsonElement element = data.get(name);

        if (element == null || !element.isJsonArray()) {
            throw new JsonParseException(
                    "Missing weather array: " + name);
        }

        JsonArray array = element.getAsJsonArray();

        if (expectedSize >= 0
                && array.size() != expectedSize) {
            throw new JsonParseException(
                    "Unexpected array length: " + name);
        }

        return array;
    }

    private static boolean hasMissingValue(
            int index,
            JsonArray... arrays) {

        for (JsonArray array : arrays) {
            if (array.get(index).isJsonNull()) {
                return true;
            }
        }

        return false;
    }
}
