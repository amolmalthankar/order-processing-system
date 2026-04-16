package com.assignment.orderprocessing.controller;

import com.assignment.orderprocessing.dto.OrderItemResponse;
import com.assignment.orderprocessing.dto.OrderResponse;
import com.assignment.orderprocessing.model.Order;
import com.assignment.orderprocessing.model.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    OrderResponse toResponse(Order order);

    @Mapping(target = "id", source = "id")
    OrderItemResponse toItemResponse(OrderItem item);

    List<OrderResponse> toResponseList(List<Order> orders);
}
