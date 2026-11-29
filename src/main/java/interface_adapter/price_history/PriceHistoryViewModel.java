package interface_adapter.price_history;

import entity.PriceBar;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

public class PriceHistoryViewModel {

    private final PropertyChangeSupport support =
            new PropertyChangeSupport(this);

    private String commodityId = "";
    private List<PriceBar> priceBars = List.of();
    private String errorMessage = "";

    public String getCommodityId() {
        return commodityId;
    }

    public List<PriceBar> getPriceBars() {
        return priceBars;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setHistory(
            String commodityId,
            List<PriceBar> priceBars) {

        this.commodityId = commodityId;
        this.priceBars = List.copyOf(priceBars);
        this.errorMessage = "";

        support.firePropertyChange(
                "state", null, new Object());
    }

    public void setError(String errorMessage) {
        this.commodityId = "";
        this.priceBars = List.of();
        this.errorMessage = errorMessage;

        support.firePropertyChange(
                "state", null, new Object());
    }

    public void addPropertyChangeListener(
            PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
