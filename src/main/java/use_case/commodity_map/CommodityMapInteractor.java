package use_case.commodity_map;

import entity.CommodityInfo;

import java.io.IOException;
import java.util.Optional;

public class CommodityMapInteractor implements CommodityMapInputBoundary {
    private final CommodityMapDataAccessInterface mapDAO;
    private final CommodityMapOutputBoundary presenter;

    public CommodityMapInteractor(CommodityMapDataAccessInterface mapDAO, CommodityMapOutputBoundary presenter) {
        this.mapDAO = mapDAO;
        this.presenter = presenter;
    }

    @Override
    public void execute(CommodityMapInputData input) throws IOException, InterruptedException {
        if (input.getCommodityName() == null || input.getYear() == null) {
            presenter.prepareFailView("Select a commodity and year.");
            return;
        }

        Optional<CommodityInfo> info = mapDAO.getCommodityInfo(input.getCommodityName(), input.getYear());

        if (info.isPresent() && !info.get().getProductionByCountry().isEmpty()) {
            CommodityInfo found = info.get();
            presenter.prepareSuccessView(new CommodityMapOutputData(
                    found.getCommodityName(),
                    found.getYear(),
                    found.getProductionByCountry()
            ));
        } else {
            presenter.prepareFailView("No production data for this selection.");
        }
    }
}