package interface_adapter.load_commodity_quotes;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

public class LoadCommodityQuotesViewModel {

    private final PropertyChangeSupport support =
            new PropertyChangeSupport(this);

    private List<CommodityQuoteRowState> rows = List.of();
    private List<String> unavailableIds = List.of();
    private String errorMessage = "";

    public List<CommodityQuoteRowState> getRows() {
        return rows;
    }

    public List<String> getUnavailableIds() {
        return unavailableIds;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setRows(
            List<CommodityQuoteRowState> rows,
            List<String> unavailableIds) {

        this.rows = List.copyOf(rows);
        this.unavailableIds = List.copyOf(unavailableIds);
        this.errorMessage = "";

        support.firePropertyChange(
                "state", null, new Object());
    }

    public void setError(String errorMessage) {
        this.rows = List.of();
        this.unavailableIds = List.of();
        this.errorMessage = errorMessage;

        support.firePropertyChange(
                "state", null, new Object());
    }

    public void addPropertyChangeListener(
            PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
