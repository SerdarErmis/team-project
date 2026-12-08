package interface_adapter.commodity_map;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class CommodityMapViewModel {
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private CommodityMapState mapState = new CommodityMapState();

    public synchronized CommodityMapState getState() {
        return mapState;
    }

    public synchronized void setState(CommodityMapState next) {
        CommodityMapState old = mapState;
        mapState = next;
        changes.firePropertyChange("state", old, next);
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }
}
