package com.assignment.orderprocessing.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateOrderItemRequest(
        @Schema(example = "SKU-IPHONE-15")
        @NotBlank @Size(max = 128) String productId,
        @Schema(example = "1", minimum = "1")
        @Min(1) Integer quantity,
        @Schema(example = "999.99", minimum = "0.01")
        @DecimalMin(value = "0.01") BigDecimal unitPrice
) {}
