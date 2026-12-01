package com.stockpilot.model;

import java.time.LocalDateTime;

public record StockMovement(
        Long id,
        Long productId,
        String productName,
        String movementType,
        Integer quantity,
        String note,
        LocalDateTime createdAt) {
}