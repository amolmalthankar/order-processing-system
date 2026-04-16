package com.assignment.orderprocessing.controller;

import com.assignment.orderprocessing.config.OrderConstants;
import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.assignment.orderprocessing.dto.OrderResponse;
import com.assignment.orderprocessing.dto.OrderStatusFilter;
import com.assignment.orderprocessing.dto.UpdateOrderStatusRequest;
import com.assignment.orderprocessing.exception.ApiException;
import com.assignment.orderprocessing.model.OrderStatus;
import com.assignment.orderprocessing.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders", description = "Order management endpoints")
public class OrderController {
    private final OrderService orderService;
    private final OrderMapper orderMapper;

    public OrderController(OrderService orderService, OrderMapper orderMapper) {
        this.orderService = orderService;
        this.orderMapper = orderMapper;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new order", description = "Uses Idempotency-Key for duplicate prevention")
    public OrderResponse createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader(name = OrderConstants.IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey
    ) {
        return orderMapper.toResponse(orderService.createOrder(request, idempotencyKey));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order by ID")
    public OrderResponse getOrder(@PathVariable UUID id) {
        return orderMapper.toResponse(orderService.getOrder(id));
    }

    @GetMapping
    @Operation(summary = "List orders with filtering and pagination")
    public List<OrderResponse> listOrders(
            @RequestParam(required = false) OrderStatusFilter status,
            @RequestParam(required = false) Integer limit
    ) {
        if (limit != null && (limit < 1 || limit > OrderConstants.MAX_PAGE_LIMIT)) {
            throw new ApiException(
                    "limit must be between 1 and " + OrderConstants.MAX_PAGE_LIMIT,
                    "VALIDATION_ERROR",
                    400
            );
        }
        OrderStatus parsedStatus = status == null ? null : status.toOrderStatusOrNull();
        return orderMapper.toResponseList(orderService.listOrders(parsedStatus, limit));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update order status", description = "Validates against the status transition matrix")
    public OrderResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateOrderStatusRequest request) {
        return orderMapper.toResponse(orderService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel an order", description = "Only works if order is PENDING")
    public OrderResponse cancelOrder(@PathVariable UUID id) {
        return orderMapper.toResponse(orderService.cancelOrder(id));
    }
}
