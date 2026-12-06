package data_access;

import entity.CommodityInfo;
import use_case.commodity_map.CommodityMapDataAccessInterface;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CommodityInfoDataAccessObject implements CommodityMapDataAccessInterface {

    private static final String API = "https://faostatservices.fao.org/api/v1";
    private static final String PRODUCTION_ELEMENT = "2510";
    private static final String WORLD_AREA = "5000";

    // FAOSTAT area labels for country names don't match -> ISO3
    private static final Map<String, String> FAO_LABEL_TO_ISO3 = Map.ofEntries(
            Map.entry("united states of america", "USA"),
            Map.entry("russian federation", "RUS"),
            Map.entry("republic of korea", "KOR"),
            Map.entry("democratic people's republic of korea", "PRK"),
            Map.entry("viet nam", "VNM"),
            Map.entry("iran (islamic republic of)", "IRN"),
            Map.entry("united republic of tanzania", "TZA"),
            Map.entry("turkiye", "TUR"),
            Map.entry("venezuela (bolivarian republic of)", "VEN"),
            Map.entry("bolivia (plurinational state of)", "BOL"),
            Map.entry("democratic republic of the congo", "COD"),
            Map.entry("congo", "COG"),
            Map.entry("syrian arab republic", "SYR"),
            Map.entry("lao people's democratic republic", "LAO"),
            Map.entry("republic of moldova", "MDA"),
            Map.entry("brunei darussalam", "BRN"),
            Map.entry("myanmar", "MMR"),
            Map.entry("united kingdom of great britain and northern ireland", "GBR"),
            Map.entry("netherlands (kingdom of the)", "NLD"),
            Map.entry("cabo verde", "CPV"),
            Map.entry("micronesia (federated states of)", "FSM"),
            Map.entry("cote d'ivoire", "CIV"),
            Map.entry("state of palestine", "PSE"),
            Map.entry("china", "CHN"),
            Map.entry("china, taiwan province of", "TWN"),
            Map.entry("china, hong kong sar", "HKG"),
            Map.entry("china, macao sar", "MAC")
    );

    private static final Pattern TOKEN = Pattern.compile("\"AccessToken\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern JSON_OBJECT = Pattern.compile("\\{[^{}]*}");
    private static final Pattern CODE = Pattern.compile("\"code\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern LABEL = Pattern.compile("\"label\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();
    private final String username;
    private final String password;
    private final Map<String, String> iso3ByName = buildIso3ByName();
    private final Map<String, CommodityInfo> cache = new ConcurrentHashMap<>();

    private volatile Map<String, String> itemCodes = Map.of(); // name -> FAO item code, filled by loadAvailability()
    private String token;

    public CommodityInfoDataAccessObject() {
        this(System.getenv("FAOSTAT_USERNAME"), System.getenv("FAOSTAT_PASSWORD"));
    }

    public CommodityInfoDataAccessObject(String username, String password) {
        this.username = username;
        this.password = password;
    }

    // ---------- Which commodities have data, and for which years ----------
    public Map<String, List<String>> loadAvailability() throws IOException, InterruptedException {
        Map<String, String> codes = fetchItemCodes();
        Map<String, List<String>> yearsByItem = fetchWorldYearsByItem();

        Map<String, String> available = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, List<String>> result = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (Map.Entry<String, List<String>> entry : yearsByItem.entrySet()) {
            String code = codes.get(entry.getKey());
            if (code != null && !entry.getValue().isEmpty()) {
                available.put(entry.getKey(), code);
                result.put(entry.getKey(), entry.getValue());
            }
        }

        if (result.isEmpty()) {
            throw new IOException("FAOSTAT returned no commodities with production data.");
        }

        itemCodes = available;
        cache.clear();
        return result;
    }

    // Item code list: label -> FAO item code
    private Map<String, String> fetchItemCodes() throws IOException, InterruptedException {
        IOException last = null;

        for (String dimension : List.of("item", "items")) {
            HttpResponse<String> response =
                    get(API + "/en/codes/" + dimension + "/QCL?show_lists=false");

            if (response.statusCode() != 200) {
                last = new IOException("FAOSTAT item list failed (HTTP " + response.statusCode()
                        + "): " + snippet(response.body()));
                continue;
            }

            Map<String, String> parsed = parseCodeList(response.body());
            if (!parsed.isEmpty()) {
                return parsed;
            }
        }
        throw last != null ? last : new IOException("FAOSTAT returned an empty item list.");
    }

    // World production for every item and every year in one request: item label -> years (newest first)
    private Map<String, List<String>> fetchWorldYearsByItem() throws IOException, InterruptedException {
        HttpResponse<String> response = get(API + "/en/data/QCL?output_type=csv"
                + "&area=" + WORLD_AREA
                + "&element=" + PRODUCTION_ELEMENT);

        if (response.statusCode() != 200) {
            throw new IOException("FAOSTAT availability request failed (HTTP " + response.statusCode()
                    + "): " + snippet(response.body()));
        }

        String[] lines = response.body().split("\\R");
        if (lines.length < 2) {
            throw new IOException("FAOSTAT availability response was empty.");
        }

        List<String> headers = parseCsvLine(lines[0]);
        int itemIndex = indexOf(headers, "Item");
        int yearIndex = indexOf(headers, "Year");
        int valueIndex = indexOf(headers, "Value");
        if (itemIndex == -1 || yearIndex == -1 || valueIndex == -1) {
            throw new IOException("Unexpected FAOSTAT CSV columns: " + snippet(lines[0]));
        }

        Map<String, TreeSet<String>> years = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        int needed = Math.max(itemIndex, Math.max(yearIndex, valueIndex));

        for (int i = 1; i < lines.length; i++) {
            List<String> fields = parseCsvLine(lines[i]);
            if (fields.size() <= needed || fields.get(valueIndex).isEmpty()) {
                continue; // blank value = no data
            }
            years.computeIfAbsent(fields.get(itemIndex), key -> new TreeSet<>(Collections.reverseOrder()))
                    .add(fields.get(yearIndex));
        }

        Map<String, List<String>> result = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        years.forEach((item, set) -> result.put(item, new ArrayList<>(set)));
        return result;
    }

    private static Map<String, String> parseCodeList(String json) {
        Map<String, String> result = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Matcher objects = JSON_OBJECT.matcher(json);

        while (objects.find()) {
            Matcher code = CODE.matcher(objects.group());
            Matcher label = LABEL.matcher(objects.group());
            if (code.find() && label.find()) {
                result.putIfAbsent(label.group(1).replace("\\\"", "\"").trim(), code.group(1));
            }
        }
        return result;
    }

    // ---------- Production by country ----------

    @Override
    public Optional<CommodityInfo> getCommodityInfo(String commodity, String year)
            throws IOException, InterruptedException {

        String itemCode = itemCodes.get(commodity);
        if (itemCode == null) {
            return Optional.empty();
        }

        String cacheKey = commodity + "|" + year;
        CommodityInfo cached = cache.get(cacheKey);
        if (cached != null) {
            return Optional.of(cached);
        }

        // No "area" parameter: ask for every area at once.
        String url = API + "/en/data/QCL?output_type=csv"
                + "&element=" + PRODUCTION_ELEMENT
                + "&item=" + itemCode
                + "&year=" + URLEncoder.encode(year, StandardCharsets.UTF_8);

        HttpResponse<String> response = get(url);

        if (response.statusCode() == 404 || response.statusCode() == 204) {
            return Optional.empty();
        }
        if (response.statusCode() != 200) {
            throw new IOException("FAOSTAT data request failed (HTTP " + response.statusCode() + "): "
                    + snippet(response.body()));
        }

        Map<String, Double> production = parseProduction(response.body());
        if (production.isEmpty()) {
            return Optional.empty();
        }

        CommodityInfo info = new CommodityInfo(commodity, year, production);
        cache.put(cacheKey, info);
        return Optional.of(info);
    }

    private Map<String, Double> parseProduction(String csv) {
        Map<String, Double> result = new HashMap<>();
        String[] lines = csv.split("\\R");
        if (lines.length < 2) {
            return result;
        }

        List<String> headers = parseCsvLine(lines[0]);
        int areaIndex = indexOf(headers, "Area");
        int valueIndex = indexOf(headers, "Value");
        if (areaIndex == -1 || valueIndex == -1) {
            return result;
        }

        for (int i = 1; i < lines.length; i++) {
            List<String> fields = parseCsvLine(lines[i]);
            if (areaIndex >= fields.size() || valueIndex >= fields.size()) {
                continue;
            }

            String iso3 = toIso3(fields.get(areaIndex));
            if (iso3 == null) {
                continue; // regions like "World" or "Africa", or unmatched names
            }

            try {
                double value = Double.parseDouble(fields.get(valueIndex));
                result.merge(iso3, value, Math::max);
            } catch (NumberFormatException ignored) {
                // blank or non-numeric value
            }
        }
        return result;
    }

    private String toIso3(String faoAreaLabel) {
        String key = normalize(faoAreaLabel);
        String override = FAO_LABEL_TO_ISO3.get(key);
        return override != null ? override : iso3ByName.get(key);
    }

    private static Map<String, String> buildIso3ByName() {
        Map<String, String> map = new HashMap<>();
        for (String iso2 : Locale.getISOCountries()) {
            Locale locale = new Locale("", iso2);
            try {
                map.putIfAbsent(normalize(locale.getDisplayCountry(Locale.ENGLISH)), locale.getISO3Country());
            } catch (MissingResourceException ignored) {
                // skip codes with no ISO3 mapping
            }
        }
        return map;
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('\u2019', '\'')
                .replace('\u2018', '\'')
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    private static int indexOf(List<String> headers, String name) {
        for (int i = 0; i < headers.size(); i++) {
            if (headers.get(i).equalsIgnoreCase(name)) {
                return i;
            }
        }
        return -1;
    }

    private static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString().trim());
        return fields;
    }

    // ---------- HTTP + auth ----------

    private HttpResponse<String> get(String url) throws IOException, InterruptedException {
        HttpResponse<String> response = send(url);
        if (response.statusCode() == 401 || response.statusCode() == 403) {
            synchronized (this) {
                token = null; // expired: log in again and retry once
            }
            response = send(url);
        }
        return response;
    }

    private HttpResponse<String> send(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(120))
                .header("Authorization", "Bearer " + token())
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private synchronized String token() throws IOException, InterruptedException {
        if (token != null) {
            return token;
        }
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Set FAOSTAT_USERNAME and FAOSTAT_PASSWORD in your run configuration.");
        }

        String form = "username=" + URLEncoder.encode(username, StandardCharsets.UTF_8)
                + "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API + "/auth/login"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        Matcher matcher = TOKEN.matcher(response.body());

        if (response.statusCode() != 200 || !matcher.find()) {
            throw new IOException("FAOSTAT login failed (HTTP " + response.statusCode() + "): "
                    + snippet(response.body()));
        }
        token = matcher.group(1);
        return token;
    }

    private static String snippet(String body) {
        return body == null ? "" : body.length() > 300 ? body.substring(0, 300) + "..." : body;
    }
}