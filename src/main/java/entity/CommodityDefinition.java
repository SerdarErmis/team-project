package entity;

import java.util.Objects;

public final class CommodityDefinition {

    private final String id;
    private final String name;
    private final String category;
    private final String priceUnit;

    public CommodityDefinition(
            String id,
            String name,
            String category,
            String priceUnit) {

        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.category = Objects.requireNonNull(category);
        this.priceUnit = Objects.requireNonNull(priceUnit);

        if (id.isBlank() || name.isBlank()
                || category.isBlank() || priceUnit.isBlank()) {
            throw new IllegalArgumentException(
                    "Commodity fields cannot be blank");
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getPriceUnit() {
        return priceUnit;
    }
}
