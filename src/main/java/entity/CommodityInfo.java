package entity;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class CommodityInfo {

    private final String commodityName;
    private final String year;
    private final Map<String, Double> productionByCountry;

    public CommodityInfo(String commodityName, String year, Map<String, Double> productionByCountry) {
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