package com.assignment.orderprocessing.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @Schema(example = "cust-1001")
        @NotBlank @Size(max = 128) String customerId,
        @ArraySchema(minItems = 1, schema = @Schema(implementation = CreateOrderItemRequest.class))
        @NotEmpty List<@Valid CreateOrderItemRequest> items
) {}
