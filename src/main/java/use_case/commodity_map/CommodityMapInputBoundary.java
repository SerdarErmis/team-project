package use_case.commodity_map;

import java.io.IOException;

public interface CommodityMapInputBoundary {
    void execute(CommodityMapInputData input) throws IOException, InterruptedException;
}
