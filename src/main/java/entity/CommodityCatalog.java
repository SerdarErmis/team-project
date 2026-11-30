package entity;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class CommodityCatalog {

    private static final List<CommodityDefinition> COMMODITIES =
            List.of(
                    new CommodityDefinition(
                            "ZW", "Chicago Wheat",
                            "Grains", "US cents/bushel"),

                    new CommodityDefinition(
                            "ZC", "Corn",
                            "Grains", "US cents/bushel"),

                    new CommodityDefinition(
                            "ZS", "Soybeans",
                            "Oilseeds", "US cents/bushel"),

                    new CommodityDefinition(
                            "ZO", "Oats",
                            "Grains", "US cents/bushel"),

                    new CommodityDefinition(
                            "ZR", "Rough Rice",
                            "Grains", "USD/cwt"),

                    new CommodityDefinition(
                            "KE", "Kansas City Wheat",
                            "Grains", "US cents/bushel"),

                    new CommodityDefinition(
                            "ZM", "Soybean Meal",
                            "Oilseeds", "USD/short ton"),

                    new CommodityDefinition(
                            "ZL", "Soybean Oil",
                            "Oilseeds", "US cents/pound")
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
