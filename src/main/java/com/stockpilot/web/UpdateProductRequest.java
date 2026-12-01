package com.stockpilot.web;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateProductRequest(
        @NotBlank(message = "SKU is required.")
        @Size(min = 3, max = 20, message = "SKU must be between 3 and 20 characters.")
        @Pattern(regexp = "^[A-Z0-9-]+$", message = "Use uppercase letters, digits, and dashes only.")
        String sku,

        @NotBlank(message = "Product name is required.")
        @Size(min = 3, max = 100, message = "Name must be between 3 and 100 characters.")
        String name,

        @NotNull(message = "Select a category.")
        @Positive(message = "Select a valid category.")
        Long categoryId,

        @NotNull(message = "Reorder level is required.")
        @Min(value = 0, message = "Reorder level cannot be negative.")
        Integer reorderLevel,

        @NotNull(message = "Unit price is required.")
        @DecimalMin(value = "0.00", message = "Unit price cannot be negative.")
        BigDecimal unitPrice,

        @NotNull(message = "Choose whether the product is active.")
        Boolean active) {
}