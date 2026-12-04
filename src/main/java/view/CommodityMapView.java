
package view;

import interface_adapter.commodity_map.CommodityMapController;
import interface_adapter.commodity_map.CommodityMapState;
import interface_adapter.commodity_map.CommodityMapViewModel;

import javafx.application.Platform;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;

import org.controlsfx.control.WorldMapView;
import org.controlsfx.control.WorldMapView.Country;
import org.controlsfx.control.WorldMapView.CountryView;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

public class CommodityMapView extends BorderPane
        implements PropertyChangeListener {

    private final ComboBox<String> commoditySelector =
            new ComboBox<>();

    private final WorldMapView worldMap =
            new WorldMapView();

    private final Map<Country, CountryView> countryViews =
            new EnumMap<>(Country.class);

    public CommodityMapView(
            CommodityMapViewModel model,
            CommodityMapController controller) {

        commoditySelector.setPromptText("Select commodity");

        // Display the world map.
        worldMap.setCountryViewFactory(country -> {
            CountryView view = new CountryView(country);
            view.setStroke(Color.WHITE);

            countryViews.put(country, view);
            return view;
        });

        setTop(commoditySelector);
        setCenter(worldMap);

        // Handle commodity selection.
        commoditySelector.setOnAction(event -> {
            String commodity = commoditySelector.getValue();

            if (commodity != null) {
                try {
                    controller.execute(commodity);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        });

        // Listen for ViewModel updates.
        model.addPropertyChangeListener(this);
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {

        if (!"state".equals(event.getPropertyName())) {
            return;
        }

        CommodityMapState state =
                (CommodityMapState) event.getNewValue();

        if (Platform.isFxApplicationThread()) {
            updateMap(state);
        } else {
            Platform.runLater(() -> updateMap(state));
        }
    }

    private void updateMap(CommodityMapState state) {

        for (Map.Entry<Country, CountryView> entry :
                countryViews.entrySet()) {

            Float intensity =
                    state.getIntensityByCountry(
                            entry.getKey().name()
                    );

            Color colour = intensity == null
                    ? Color.LIGHTGRAY
                    : Color.LIGHTGREEN.interpolate(
                    Color.DARKGREEN,
                    Math.max(0, Math.min(1, intensity))
            );

            entry.getValue().setFill(colour);
        }
    }

    public void setCommodities(String... commodities) {
        commoditySelector.getItems().setAll(commodities);
    }
}


