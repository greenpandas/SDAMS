package model;

import java.time.LocalDate;

public final class Equipment {

    private final String equipmentId;
    private final String name;
    private final String category;
    private final int quantity;
    private final String condition;
    private final String location;
    private final int reorderLevel;
    private final LocalDate lastUpdated;
    private final boolean active;

    public Equipment(String equipmentId, String name, String category,
            int quantity, String condition, String location, int reorderLevel,
            LocalDate lastUpdated, boolean active) {
        this.equipmentId = equipmentId;
        this.name = name;
        this.category = category;
        this.quantity = quantity;
        this.condition = condition;
        this.location = location;
        this.reorderLevel = reorderLevel;
        this.lastUpdated = lastUpdated;
        this.active = active;
    }

    public String getEquipmentId() { return equipmentId; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public int getQuantity() { return quantity; }
    public String getCondition() { return condition; }
    public String getLocation() { return location; }
    public int getReorderLevel() { return reorderLevel; }
    public LocalDate getLastUpdated() { return lastUpdated; }
    public boolean isActive() { return active; }

    public String getStockStatus() {
        if (quantity == 0) {
            return "Out of Stock";
        }
        return quantity <= reorderLevel ? "Low Stock" : "In Stock";
    }
}
