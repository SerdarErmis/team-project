package use_case.commodity_map;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class CommodityMapOutputData {
    private final String commodityName;
    private final String year;
    private final Map<String, Double> productionByCountry;

    /** productionByCountry is keyed by ISO3 country code, values in tonnes. */
    public CommodityMapOutputData(String commodityName, String year, Map<String, Double> productionByCountry) {
        this.commodityName = commodityName;
        this.year = year;
        this.productionByCountry = Collections.unmodifiableMap(new HashMap<>(productionByCountry));
    }

    public String getCommodityName() {
        return commodityName;
    }

    public String getYear() {
        return year;
    }

    public Map<String, Double> getProductionByCountry() {
        return productionByCountry;
    }
}