package interface_adapter.commodity_map;

import java.util.HashMap;
import java.util.Map;

public class CommodityMapState {
    private String selectedCommodity = "";
    private String year = "";
    // Both maps are keyed by ISO3 country code.
    private Map<String, Float> intensityByCountry = new HashMap<>(); // 0..1, drives the colour
    private Map<String, Double> productionByCountry = new HashMap<>(); // tonnes
    private double maxProduction;
    private String error = "";

    public CommodityMapState() {}

    public CommodityMapState(CommodityMapState other) {
        selectedCommodity = other.selectedCommodity;
        year = other.year;
        intensityByCountry = new HashMap<>(other.intensityByCountry);
        productionByCountry = new HashMap<>(other.productionByCountry);
        maxProduction = other.maxProduction;
        error = other.error;
    }

    public String getSelectedCommodity() {
        return selectedCommodity;
    }

    public void setSelectedCommodity(String selectedCommodity) {
        this.selectedCommodity = selectedCommodity;
    }

    public String getYear() {
        return year;
    }

    public void setYear(String year) {
        this.year = year;
    }

    /** Returns null when there is no data for the country. */
    public Float getIntensityByCountry(String iso3) {
        return intensityByCountry.get(iso3);
    }

    public void setIntensities(Map<String, Float> intensities) {
        this.intensityByCountry = new HashMap<>(intensities);
    }

    /** Returns null when there is no data for the country. */
    public Double getProductionByCountry(String iso3) {
        return productionByCountry.get(iso3);
    }

    public void setProductions(Map<String, Double> productions) {
        this.productionByCountry = new HashMap<>(productions);
    }

    public boolean hasData() {
        return !productionByCountry.isEmpty();
    }

    public double getMaxProduction() {
        return maxProduction;
    }

    public void setMaxProduction(double maxProduction) {
        this.maxProduction = maxProduction;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}