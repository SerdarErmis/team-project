package view;

import interface_adapter.commodity_map.CommodityMapController;
import interface_adapter.commodity_map.CommodityMapState;
import interface_adapter.commodity_map.CommodityMapViewModel;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;

import org.controlsfx.control.SearchableComboBox;
import org.controlsfx.control.WorldMapView;
import org.controlsfx.control.WorldMapView.Country;
import org.controlsfx.control.WorldMapView.CountryView;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;

public class CommodityMapView extends BorderPane implements PropertyChangeListener {
    // Green scale (ColorBrewer "Greens"): light = low production, dark = high.
    private static final Color LOW_COLOUR = Color.web("#edf8e9");
    private static final Color HIGH_COLOUR = Color.web("#00441b");
    private static final Color NO_DATA_COLOUR = Color.web("#d9d9d9");

    private final SearchableComboBox<String> commoditySelector = new SearchableComboBox<>();
    private final ComboBox<String> yearSelector = new ComboBox<>();
    private final Label infoLabel = new Label("Select a commodity and year.");
    private final Label legendHighLabel = new Label("High");
    private final WorldMapView worldMap = new WorldMapView();
    private final Map<Country, CountryView> countryViews = new EnumMap<>(Country.class);
    private final Map<Country, String> iso3ByCountry = new EnumMap<>(Country.class);
    private final CommodityMapController controller;

    private Map<String, List<String>> yearsByCommodity = Map.of();
    private CommodityMapState currentState;
    private Country selectedCountry;
    private String preferredYear;     // last year the user picked, kept when switching commodity
    private boolean ready;            // commodity list has loaded
    private boolean loading;          // a production request is running
    private boolean updatingYears;    // suppresses the year dropdown's action while we refill it

    public CommodityMapView(CommodityMapViewModel model, CommodityMapController controller) {
        this.controller = controller;
        this.currentState = model.getState();

        commoditySelector.setPrefWidth(260);
        commoditySelector.setPromptText("Select commodity");
        yearSelector.setPromptText("Select commodity first");

        // Show the prompt text again after the year selection is cleared.
        yearSelector.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? yearSelector.getPromptText() : item);
            }
        });

        worldMap.setCountryViewFactory(country -> {
            CountryView view = new CountryView(country);
            view.setStroke(Color.WHITE);
            view.setFill(colourFor(country));

            view.setOnMouseClicked(event -> {
                selectedCountry = country;
                updateInfo();
            });

            countryViews.put(country, view);
            return view;
        });

        HBox selectors = new HBox(10, commoditySelector, yearSelector);
        selectors.setPadding(new Insets(8));
        selectors.setAlignment(Pos.CENTER_LEFT);

        setTop(selectors);
        setCenter(worldMap);
        setBottom(buildBottomPanel());

        commoditySelector.setOnAction(event -> onCommodityChosen());
        yearSelector.setOnAction(event -> {
            if (updatingYears) {
                return;
            }
            if (yearSelector.getValue() != null) {
                preferredYear = yearSelector.getValue();
            }
            requestData();
        });

        refreshEnabled();
        model.addPropertyChangeListener(this);
        updateMap(currentState);
    }

    private VBox buildBottomPanel() {
        Rectangle bar = new Rectangle(180, 12);
        bar.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, LOW_COLOUR), new Stop(1, HIGH_COLOUR)));
        bar.setStroke(Color.GRAY);

        Rectangle noData = new Rectangle(12, 12, NO_DATA_COLOUR);
        noData.setStroke(Color.GRAY);

        HBox legend = new HBox(6,
                new Label("Low"), bar, legendHighLabel,
                new Label("   (log scale)   "),
                noData, new Label("No data"));
        legend.setAlignment(Pos.CENTER_LEFT);

        VBox panel = new VBox(6, infoLabel, legend);
        panel.setPadding(new Insets(8));
        return panel;
    }

    // ---------- Commodity / year availability ----------

    /** Disables the dropdowns and tells the user the commodity list is on its way. */
    public void showCommoditiesLoading() {
        ready = false;
        commoditySelector.setPromptText("Loading commodities...");
        infoLabel.setText("Loading commodities from FAOSTAT...");
        refreshEnabled();
    }

    /** Fills the searchable commodity dropdown; each commodity's year dropdown only offers years with data. */
    public void setAvailability(Map<String, List<String>> availability) {
        yearsByCommodity = availability;
        commoditySelector.getItems().setAll(availability.keySet());
        commoditySelector.setPromptText("Select commodity");
        ready = true;
        infoLabel.setText("Select a commodity (type to search), then a year.");
        refreshEnabled();
    }

    /** Leaves the dropdowns disabled and explains why. */
    public void showCommoditiesError(String message) {
        ready = false;
        commoditySelector.setPromptText("Unavailable");
        infoLabel.setText("Could not load commodities from FAOSTAT. " + message);
        refreshEnabled();
    }

    private void onCommodityChosen() {
        String commodity = commoditySelector.getValue();
        List<String> years = commodity == null
                ? List.of()
                : yearsByCommodity.getOrDefault(commodity, List.of());

        // Keep the chosen year if this commodity also has data for it.
        updatingYears = true;
        yearSelector.getItems().setAll(years);
        yearSelector.setValue(preferredYear != null && years.contains(preferredYear) ? preferredYear : null);
        yearSelector.setPromptText(commodity == null ? "Select commodity first" : "Select year");
        updatingYears = false;

        refreshEnabled();

        if (commodity == null) {
            return;
        }

        if (yearSelector.getValue() == null) {
            infoLabel.setText(years.isEmpty()
                    ? "No years available."
                    : "Select a year (" + years.get(years.size() - 1) + " - " + years.get(0) + " available).");
        } else {
            requestData();
        }
    }

    private void refreshEnabled() {
        boolean busy = loading || !ready;
        commoditySelector.setDisable(busy);
        yearSelector.setDisable(busy || commoditySelector.getValue() == null);
    }

    // ---------- Requests ----------

    private void requestData() {
        if (loading) {
            return;
        }

        String commodity = commoditySelector.getValue();
        String year = yearSelector.getValue();

        if (commodity == null || year == null) {
            return;
        }

        infoLabel.setText("Loading production data...");
        setLoading(true);

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                try {
                    controller.execute(commodity, year);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw exception;
                }
                return null;
            }
        };

        task.setOnSucceeded(event -> setLoading(false));

        task.setOnFailed(event -> {
            setLoading(false);
            Throwable cause = task.getException();
            String detail = cause == null || cause.getMessage() == null ? "" : " " + cause.getMessage();
            infoLabel.setText("Could not load production data." + detail);
        });

        Thread thread = new Thread(task, "commodity-map-request");
        thread.setDaemon(true);
        thread.start();
    }

    private void setLoading(boolean loading) {
        this.loading = loading;
        refreshEnabled();
    }

    // ---------- Colours ----------

    private Color colourFor(Country country) {
        String iso3 = iso3(country);
        Float intensity = iso3 == null ? null : currentState.getIntensityByCountry(iso3);

        if (intensity == null) {
            return NO_DATA_COLOUR;
        }
        double t = Math.max(0, Math.min(1, intensity));
        return LOW_COLOUR.interpolate(HIGH_COLOUR, t);
    }

    private String iso3(Country country) {
        if (iso3ByCountry.containsKey(country)) {
            return iso3ByCountry.get(country);
        }
        String iso3 = toIso3(country);
        iso3ByCountry.put(country, iso3);
        return iso3;
    }

    /** Returns null if the code can't be converted. */
    private static String toIso3(Country country) {
        String code = country.name();

        if (code.length() == 3) {
            return code;
        }

        if (code.length() == 2) {
            try {
                String iso3 = new Locale("", code).getISO3Country();
                if (!iso3.isEmpty()) {
                    return iso3;
                }
            } catch (MissingResourceException exception) {
                // unsupported code: treated as no data
            }
        }
        return null;
    }

    private static String displayName(Country country) {
        String name = new Locale("", country.name()).getDisplayCountry(Locale.ENGLISH);
        return name.isEmpty() ? country.name() : name;
    }

    // ---------- Updates ----------

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        if (!"state".equals(event.getPropertyName())) {
            return;
        }

        CommodityMapState state = (CommodityMapState) event.getNewValue();

        if (Platform.isFxApplicationThread()) {
            updateMap(state);
        } else {
            Platform.runLater(() -> updateMap(state));
        }
    }

    private void updateMap(CommodityMapState state) {
        currentState = state;

        for (Map.Entry<Country, CountryView> entry : countryViews.entrySet()) {
            entry.getValue().setFill(colourFor(entry.getKey()));
        }

        legendHighLabel.setText(state.getMaxProduction() > 0
                ? "High (" + formatTonnes(state.getMaxProduction()) + ")"
                : "High");

        updateInfo();
    }

    private void updateInfo() {
        CommodityMapState state = currentState;

        if (!state.getError().isEmpty()) {
            infoLabel.setText(state.getError());
            return;
        }

        if (!state.hasData()) {
            infoLabel.setText("Select a commodity (type to search), then a year.");
            return;
        }

        String title = state.getSelectedCommodity() + " production, " + state.getYear();

        if (selectedCountry == null) {
            infoLabel.setText(title + " - click a country for details.");
            return;
        }

        String iso3 = iso3(selectedCountry);
        Double production = iso3 == null ? null : state.getProductionByCountry(iso3);

        infoLabel.setText(title + " - " + displayName(selectedCountry) + ": "
                + (production == null ? "no data" : formatTonnes(production)));
    }

    private static String formatTonnes(double tonnes) {
        return String.format(Locale.US, "%,.0f t", tonnes);
    }
}