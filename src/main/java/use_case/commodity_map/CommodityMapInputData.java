package use_case.commodity_map;

import javafx.scene.control.ListView;

public class CommodityMapInputData {
    private final String commodityName;
    public CommodityMapInputData(String name) {
        this.commodityName = name;
    }

    public String getCommodityName() {
        return commodityName;
    }
}
