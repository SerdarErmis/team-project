package interface_adapter.commodity_map;

import java.util.HashMap;
import java.util.Map;

public class CommodityMapState {
    String selectedCommodity = "";
    Map<String, Float> intensityByCountry = new HashMap<String, Float>();

    public String getSelectedCommodity() {
        return selectedCommodity;
    }

    public void setSelectedCommodity(String comm) {
        selectedCommodity = comm;
    }

    public Float getIntensityByCountry(String country) {
        return intensityByCountry.get(country);
    }

    public void setIntensityByCountry(String country, Float intensity) {
        intensityByCountry.put(country, intensity);
    }
}