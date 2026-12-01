package com.stockpilot.web;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

public record CreateStockMovementRequest(
        @NotBlank(message = "Choose a movement type.")
        @Pattern(regexp = "IN|OUT|ADJUST", message = "Choose IN, OUT, or ADJUST.")
        String movementType,

        @NotNull(message = "Quantity is required.")
        @Min(value = 1, message = "Quantity must be at least 1.")
        Integer quantity,

        @Size(max = 200, message = "Note must be 200 characters or fewer.")
        String note) {
}