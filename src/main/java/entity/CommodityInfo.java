package entity;

public class CommodityInfo {
    private final String name;
    private final String production;

    public CommodityInfo(String name, String production) {
        this.name = name;
        this.production = production;
    }

    public String getName() {
        return name;
    }

    public String getProduction() {
        return production;
    }
}
