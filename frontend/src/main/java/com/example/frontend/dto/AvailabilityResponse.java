package com.example.frontend.dto;

import java.util.List;

public class AvailabilityResponse {
    private Boolean available;
    private List<WarehouseInfo> warehouses;

    // Constructors
    public AvailabilityResponse() {}

    public AvailabilityResponse(Boolean available, List<WarehouseInfo> warehouses) {
        this.available = available;
        this.warehouses = warehouses;
    }

    // Getters and Setters
    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }

    public List<WarehouseInfo> getWarehouses() {
        return warehouses;
    }

    public void setWarehouses(List<WarehouseInfo> warehouses) {
        this.warehouses = warehouses;
    }

    // Helper method
    public boolean isAvailable() {
        return available != null && available;
    }

    public static class WarehouseInfo {
        private Integer warehouseId;
        private String warehouseName;
        private Integer availableQuantity;

        // Getters and Setters
        public Integer getWarehouseId() {
            return warehouseId;
        }

        public void setWarehouseId(Integer warehouseId) {
            this.warehouseId = warehouseId;
        }

        public String getWarehouseName() {
            return warehouseName;
        }

        public void setWarehouseName(String warehouseName) {
            this.warehouseName = warehouseName;
        }

        public Integer getAvailableQuantity() {
            return availableQuantity;
        }

        public void setAvailableQuantity(Integer availableQuantity) {
            this.availableQuantity = availableQuantity;
        }
    }
}
