package entity;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class CommodityCatalog {

    private static final String GRAINS = "Grains";
    private static final String OILSEEDS = "Oilseeds";
    private static final String US_CENTS_PER_BUSHEL = "US cents/bushel";

    private static final List<CommodityDefinition> COMMODITIES =
            List.of(
                    new CommodityDefinition(
                            "ZW", "Chicago Wheat",
                            GRAINS, US_CENTS_PER_BUSHEL),

                    new CommodityDefinition(
                            "ZC", "Corn",
                            GRAINS, US_CENTS_PER_BUSHEL),

                    new CommodityDefinition(
                            "ZS", "Soybeans",
                            OILSEEDS, US_CENTS_PER_BUSHEL),

                    new CommodityDefinition(
                            "ZO", "Oats",
                            GRAINS, US_CENTS_PER_BUSHEL),

                    new CommodityDefinition(
                            "ZR", "Rough Rice",
                            GRAINS, "USD/cwt"),

                    new CommodityDefinition(
                            "KE", "Kansas City Wheat",
                            GRAINS, US_CENTS_PER_BUSHEL),

                    new CommodityDefinition(
                            "ZM", "Soybean Meal",
                            OILSEEDS, "USD/short ton"),

                    new CommodityDefinition(
                            "ZL", "Soybean Oil",
                            OILSEEDS, "US cents/pound")
            );

    private static final Map<String, CommodityDefinition> BY_ID =
            COMMODITIES.stream().collect(
                    Collectors.toUnmodifiableMap(
                            CommodityDefinition::getId,
                            Function.identity()
                    )
            );

    private CommodityCatalog() {
    }

    public static List<CommodityDefinition> getAll() {
        return COMMODITIES;
    }

    public static Optional<CommodityDefinition> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(
                BY_ID.get(id.strip().toUpperCase(Locale.ROOT))
        );
    }
}
