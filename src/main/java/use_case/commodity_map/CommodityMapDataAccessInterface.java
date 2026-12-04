package use_case.commodity_map;

import entity.CommodityInfo;

import java.io.IOException;
import java.util.Optional;

public interface CommodityMapDataAccessInterface {
    Optional<CommodityInfo> getCommodityInfo(String country, String commodity, String year) throws IOException, InterruptedException;
}
