package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.assignment.orderprocessing.exception.ApiException;
import com.assignment.orderprocessing.model.Order;
import com.assignment.orderprocessing.model.OrderStatus;
import com.assignment.orderprocessing.repository.IdempotencyRecordRepository;
import com.assignment.orderprocessing.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringBootTest
class OrderServiceExtremeCoverageTest {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private IdempotencyRecordRepository idempotencyRecordRepository;

    @Autowired
    private OrderValidator validator;

    @Autowired
    private PriceCalculator priceCalculator;
    
    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private CacheManager cacheManager;

    @Test
    void getOrder_notFound_throws404() {
        OrderService service = new OrderService(orderRepository, idempotencyRecordRepository, Clock.systemUTC(), validator, priceCalculator, eventPublisher, cacheManager);
        UUID id = UUID.randomUUID();
        ApiException ex = assertThrows(ApiException.class, () -> service.getOrder(id));
        assertEquals(404, ex.getHttpStatus());
    }

    @Test
    void createOrder_raceConditionOnOrderSave() {
        OrderRepository mockOrderRepo = mock(OrderRepository.class);
        OrderService service = new OrderService(mockOrderRepo, idempotencyRecordRepository, Clock.systemUTC(), validator, priceCalculator, eventPublisher, cacheManager);

        CreateOrderRequest request = new CreateOrderRequest("c1", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.TEN)));
        
        // Simulate that findById returns empty, then save throws DataIntegrityViolation (race condition)
        when(mockOrderRepo.findById(any())).thenReturn(Optional.empty());
        when(mockOrderRepo.save(any())).thenThrow(new DataIntegrityViolationException("Conflict"));
        
        // But then on the second findById (in catch block), it finds the order
        Order existing = new Order();
        existing.setId(UUID.randomUUID());
        when(mockOrderRepo.findById(any(UUID.class))).thenReturn(Optional.of(existing));

        Order result = service.createOrder(request, "race-key");
        assertEquals(existing.getId(), result.getId());
    }

    @Test
    void createOrder_raceConditionOnIdempotencyRecordSave() {
        IdempotencyRecordRepository mockIdemRepo = mock(IdempotencyRecordRepository.class);
        OrderService service = new OrderService(orderRepository, mockIdemRepo, Clock.systemUTC(), validator, priceCalculator, eventPublisher, cacheManager);

        CreateOrderRequest request = new CreateOrderRequest("c1", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.TEN)));
        
        // Record save throws exception, but lookup finds it
        when(mockIdemRepo.save(any())).thenThrow(new DataIntegrityViolationException("Conflict"));
        when(mockIdemRepo.findById(any())).thenReturn(Optional.of(new com.assignment.orderprocessing.model.IdempotencyRecord("race-key-2", UUID.randomUUID(), Instant.now())));

        Order result = service.createOrder(request, "race-key-2");
        assertNotNull(result);
    }

    @Test
    void updateStatus_concurrencyFailure() {
        OrderRepository mockOrderRepo = mock(OrderRepository.class);
        OrderService service = new OrderService(mockOrderRepo, idempotencyRecordRepository, Clock.systemUTC(), validator, priceCalculator, eventPublisher, cacheManager);

        Order order = new Order();
        order.setId(UUID.randomUUID());
        order.setStatus(OrderStatus.PENDING);
        
        when(mockOrderRepo.findById(any())).thenReturn(Optional.of(order));
        when(mockOrderRepo.save(any())).thenThrow(new OptimisticLockingFailureException("Conflict"));

        assertThrows(ApiException.class, () -> service.updateStatus(order.getId(), OrderStatus.PROCESSING));
    }
}
