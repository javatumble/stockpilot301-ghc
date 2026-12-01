package com.stockpilot.web;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public record UpdateCategoryRequest(
        @NotBlank(message = "Category name is required.")
        @Size(min = 2, max = 60, message = "Category name must be between 2 and 60 characters.")
        String name,

        @Size(max = 200, message = "Description must be 200 characters or fewer.")
        String description) {
}