package use_case.commodity_map;

import entity.CommodityInfo;
import interface_adapter.commodity_map.CommodityMapPresenter;

import java.io.IOException;
import java.util.Optional;

public class CommodityMapInteractor implements CommodityMapInputBoundary {
    private final CommodityMapDataAccessInterface mapDAO;
    private final CommodityMapPresenter presenter;

    public CommodityMapInteractor(CommodityMapDataAccessInterface mapDAO, CommodityMapPresenter presenter) {
        this.mapDAO = mapDAO;
        this.presenter = presenter;
    }

    @Override
    public void execute(CommodityMapInputData input) throws IOException, InterruptedException {
        String commodity = input.getCommodityName();
        Optional<CommodityInfo> info = mapDAO.getCommodityInfo("USA", commodity, "2023");
        if (info.isPresent()) {
            presenter.prepareSuccessView(new CommodityMapOutputData(info.get().getProduction()));
        } else {
            presenter.prepareFailView("CommodityInfo is empty");
        }
    }
}
