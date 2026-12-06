package use_case.commodity_map;

public class CommodityMapInputData {
    private final String commodityName;
    private final String year;

    public CommodityMapInputData(String commodityName, String year) {
        this.commodityName = commodityName;
        this.year = year;
    }

    public String getCommodityName() {
        return commodityName;
    }

    public String getYear() {
        return year;
    }
}