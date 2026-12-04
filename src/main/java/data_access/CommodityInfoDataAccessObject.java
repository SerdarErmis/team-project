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
import java.time.Duration;
import java.util.Optional;

public class CommodityInfoDataAccessObject implements CommodityMapDataAccessInterface {

    private static final String BASE_URL =
            "https://faostatservices.fao.org/api/v1/en/data/QCL";

    private final HttpClient httpClient;

    public CommodityInfoDataAccessObject() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @Override
    public Optional<CommodityInfo> getCommodityInfo(String country, String commodity, String year)
            throws IOException, InterruptedException {

        String url = BASE_URL
                + "?output_type=objects"
                + "&area=" + URLEncoder.encode(
                country, StandardCharsets.UTF_8)
                + "&item=" + URLEncoder.encode(
                commodity, StandardCharsets.UTF_8)
                + "&element=5510"
                + "&year=" + URLEncoder.encode(
                year, StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(60))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            return Optional.empty();
        }

        return Optional.of(new CommodityInfo(commodity, response.body()));
    }
}
