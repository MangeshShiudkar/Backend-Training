package com.training.orders.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OrderRequest(
        @NotBlank
        @Pattern(regexp = "[a-z][a-z0-9_-]*", message = "Category must be a lowercase slug")
        String category,
        int quantity) {
}