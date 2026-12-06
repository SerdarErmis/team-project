package use_case.commodity_map;

public interface CommodityMapOutputBoundary {
    void prepareSuccessView(CommodityMapOutputData output);
    void prepareFailView(String error);

}
