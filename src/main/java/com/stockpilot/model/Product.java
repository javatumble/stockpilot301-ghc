package com.stockpilot.model;

import java.math.BigDecimal;

public record Product(
        Long id,
        Long categoryId,
        String categoryName,
        String sku,
        String name,
        Integer quantityOnHand,
        Integer reorderLevel,
        BigDecimal unitPrice,
        Boolean active) {
    public boolean isLowStock() {
        return quantityOnHand <= reorderLevel;
    }
}