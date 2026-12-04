package interface_adapter.commodity_map;

import use_case.commodity_map.CommodityMapInputBoundary;
import use_case.commodity_map.CommodityMapInputData;

import java.io.IOException;

public class CommodityMapController {
    private final CommodityMapInputBoundary interactor;

    public CommodityMapController(CommodityMapInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void execute(String name) throws IOException, InterruptedException {
        interactor.execute(new CommodityMapInputData(name));
    }
}
