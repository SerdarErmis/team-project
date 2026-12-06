package interface_adapter.commodity_map;

import use_case.commodity_map.CommodityMapOutputBoundary;
import use_case.commodity_map.CommodityMapOutputData;

import java.util.HashMap;
import java.util.Map;

public class CommodityMapPresenter implements CommodityMapOutputBoundary {
    private final CommodityMapViewModel viewModel;

    public CommodityMapPresenter(CommodityMapViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(CommodityMapOutputData output) {
        Map<String, Double> production = output.getProductionByCountry();

        double max = 0;
        for (double value : production.values()) {
            max = Math.max(max, value);
        }

        // Production is extremely skewed (a few countries dwarf the rest), so use a
        // logarithmic scale: intensity = log(1 + value) / log(1 + max).
        Map<String, Float> intensities = new HashMap<>();
        double denominator = Math.log1p(max);
        for (Map.Entry<String, Double> entry : production.entrySet()) {
            double value = Math.max(0, entry.getValue());
            double intensity = denominator > 0 ? Math.log1p(value) / denominator : 0;
            intensities.put(entry.getKey(), (float) Math.max(0, Math.min(1, intensity)));
        }

        CommodityMapState next = new CommodityMapState(viewModel.getState());
        next.setSelectedCommodity(output.getCommodityName());
        next.setYear(output.getYear());
        next.setProductions(production);
        next.setIntensities(intensities);
        next.setMaxProduction(max);
        next.setError("");
        viewModel.setState(next);
    }

    @Override
    public void prepareFailView(String error) {
        CommodityMapState next = new CommodityMapState(viewModel.getState());
        next.setProductions(new HashMap<>());
        next.setIntensities(new HashMap<>());
        next.setMaxProduction(0);
        next.setError(error);
        viewModel.setState(next);
    }
}