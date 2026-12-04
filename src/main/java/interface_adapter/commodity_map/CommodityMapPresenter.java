package interface_adapter.commodity_map;

import use_case.commodity_map.*;

public class CommodityMapPresenter implements CommodityMapOutputBoundary {
    private final CommodityMapViewModel viewModel;

    public CommodityMapPresenter(CommodityMapViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void prepareSuccessView(CommodityMapOutputData output) {
        CommodityMapState next = new CommodityMapState();
        next.setIntensityByCountry(output.getProduction(), (float) 0.5);
        viewModel.setState(next);
    }

    @Override
    public void prepareFailView(String error) {
        CommodityMapState next = new CommodityMapState();
        next.setIntensityByCountry("Error: " + error, (float) 0.2);
        viewModel.setState(next);
    }
}
