package use_case.backtest;

import entity.PriceBar;

import java.io.IOException;
import java.util.List;

/**
 * Gives the interactor past daily prices. Implemented in data_access (e.g. with Yahoo Finance).
 */
public interface PriceHistoryDataAccessInterface {

    /**
     * @param ticker e.g. "ZW=F"
     * @param years  how many years back from today
     * @return one PriceBar per trading day, oldest first; empty if the ticker is unknown
     * @throws IOException if the price source can't be reached
     */
    List<PriceBar> getDailyPrices(String ticker, int years) throws IOException;
}
