package interface_adapter.price_history;

import entity.PriceBar;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

public class PriceHistoryViewModel {
    private static final String STATE_PROPERTY = "state";


    private final PropertyChangeSupport support =
            new PropertyChangeSupport(this);

    private String commodityId = "";
    private List<PriceBar> priceBars = List.of();
    private String errorMessage = "";
    private boolean loading = false;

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
        this.loading = false;

        support.firePropertyChange(
                STATE_PROPERTY, null, new Object());
    }

    public void setError(String errorMessage) {
        this.commodityId = "";
        this.priceBars = List.of();
        this.errorMessage = errorMessage;
        this.loading = false;

        support.firePropertyChange(
                STATE_PROPERTY, null, new Object());
    }

    public void addPropertyChangeListener(
            PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    public boolean isLoading() {
        return loading;
    }

    public void setLoading(String commodityId) {
        this.commodityId = commodityId;
        this.priceBars = List.of();
        this.errorMessage = "";
        this.loading = true;

        support.firePropertyChange(STATE_PROPERTY, null, new Object());
    }
}
