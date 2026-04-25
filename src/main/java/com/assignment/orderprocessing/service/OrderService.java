package com.assignment.orderprocessing.service;

import com.assignment.orderprocessing.config.OrderConstants;
import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.assignment.orderprocessing.event.OrderCreatedEvent;
import com.assignment.orderprocessing.event.OrderStatusChangedEvent;
import com.assignment.orderprocessing.exception.ApiException;
import com.assignment.orderprocessing.model.IdempotencyRecord;
import com.assignment.orderprocessing.model.Order;
import com.assignment.orderprocessing.model.OrderItem;
import com.assignment.orderprocessing.model.OrderStatus;
import com.assignment.orderprocessing.repository.IdempotencyRecordRepository;
import com.assignment.orderprocessing.repository.OrderRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OrderService {
    private static final Logger LOGGER = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final Clock clock;
    private final OrderValidator validator;
    private final PriceCalculator priceCalculator;
    private final ApplicationEventPublisher eventPublisher;
    private final CacheManager cacheManager;

    @Value("${app.scheduler.pending-to-processing.batch-size:500}")
    private int schedulerBatchSize;

    @PersistenceContext
    private EntityManager entityManager;

    public OrderService(
            OrderRepository orderRepository,
            IdempotencyRecordRepository idempotencyRecordRepository,
            Clock clock,
            OrderValidator validator,
            PriceCalculator priceCalculator,
            ApplicationEventPublisher eventPublisher,
            CacheManager cacheManager
    ) {
        this.orderRepository = orderRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.clock = clock;
        this.validator = validator;
        this.priceCalculator = priceCalculator;
        this.eventPublisher = eventPublisher;
        this.cacheManager = cacheManager;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request, String idempotencyKey) {
        validator.validate(request);

        Optional<String> normalizedKey = normalizeIdempotencyKey(idempotencyKey);
        if (normalizedKey.isEmpty()) {
            Order order = createOrderInternal(request, null);
            eventPublisher.publishEvent(new OrderCreatedEvent(this, order));
            return order;
        }

        String key = normalizedKey.get();
        UUID deterministicOrderId = UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        Order existing = orderRepository.findById(deterministicOrderId).orElse(null);
        if (existing != null) {
            return existing;
        }

        Order created = null;
        try {
            created = createOrderInternal(request, deterministicOrderId);
        } catch (DataIntegrityViolationException e) {
            return orderRepository.findById(deterministicOrderId).orElseThrow();
        }

        try {
            idempotencyRecordRepository.save(new IdempotencyRecord(key, created.getId(), clock.instant()));
        } catch (DataIntegrityViolationException e) {
            IdempotencyRecord record = idempotencyRecordRepository.findById(key).orElse(null);
            if (record != null) {
                return orderRepository.findById(record.getOrderId()).orElse(created);
            }
        }
        eventPublisher.publishEvent(new OrderCreatedEvent(this, created));
        return created;
    }

    private Optional<String> normalizeIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null) return Optional.empty();
        String key = idempotencyKey.trim();
        if (key.isEmpty()) {
            throw new ApiException("Idempotency-Key must be non-blank", "VALIDATION_ERROR", 400);
        }
        if (key.length() > OrderConstants.IDEMPOTENCY_KEY_MAX_LENGTH) {
            throw new ApiException("Idempotency-Key is too long", "VALIDATION_ERROR", 400);
        }
        return Optional.of(key);
    }

    private Order createOrderInternal(CreateOrderRequest request, UUID deterministicOrderId) {
        String customerId = request.customerId().trim();
        Instant now = clock.instant();

        UUID orderId = deterministicOrderId != null ? deterministicOrderId : UUID.randomUUID();
        Order order = new Order();
        order.setId(orderId);
        order.setCustomerId(customerId);
        order.setStatus(OrderStatus.PENDING);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);

        record AggregatedItem(BigDecimal unitPrice, int quantity) {}
        java.util.LinkedHashMap<String, AggregatedItem> aggregated = new java.util.LinkedHashMap<>();

        for (CreateOrderItemRequest itemRequest : request.items()) {
            String productId = itemRequest.productId().trim();
            BigDecimal unitPriceScaled = priceCalculator.scalePrice(itemRequest.unitPrice());

            AggregatedItem existing = aggregated.get(productId);
            if (existing == null) {
                aggregated.put(productId, new AggregatedItem(unitPriceScaled, itemRequest.quantity()));
            } else {
                if (existing.unitPrice().compareTo(unitPriceScaled) != 0) {
                    throw new ApiException(
                            "Duplicate productId with different unitPrice: " + productId,
                            "VALIDATION_ERROR",
                            400
                    );
                }
                aggregated.put(productId, new AggregatedItem(existing.unitPrice(), existing.quantity() + itemRequest.quantity()));
            }
        }

        if (aggregated.size() > OrderConstants.MAX_ITEMS_PER_ORDER) {
            throw new ApiException("items size exceeds max limit", "VALIDATION_ERROR", 400);
        }

        List<CreateOrderItemRequest> finalItems = aggregated.entrySet().stream()
                .map(e -> new CreateOrderItemRequest(e.getKey(), e.getValue().quantity(), e.getValue().unitPrice()))
                .collect(Collectors.toList());

        for (CreateOrderItemRequest req : finalItems) {
            BigDecimal subtotal = priceCalculator.calculateItemSubtotal(req);
            OrderItem item = new OrderItem();
            item.setId(UUID.randomUUID());
            item.setOrder(order);
            item.setProductId(req.productId());
            item.setQuantity(req.quantity());
            item.setUnitPrice(req.unitPrice());
            item.setSubtotal(subtotal);
            order.getItems().add(item);
        }

        // Integrated use of PriceCalculator.calculateTotal
        order.setTotalAmount(priceCalculator.calculateTotal(finalItems));
        
        LOGGER.info("OrderCreated id={} customerId={} totalAmount={} items={}",
                order.getId(), order.getCustomerId(), order.getTotalAmount(), order.getItems().size());
        return orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "orders", key = "#id")
    public Order getOrder(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ApiException("Order " + id + " not found", "NOT_FOUND", 404));
    }

    @Transactional(readOnly = true)
    public List<Order> listOrders(OrderStatus status, Integer limit) {
        int effectiveLimit = (limit == null) ? OrderConstants.DEFAULT_PAGE_LIMIT : limit;
        Pageable pageable = PageRequest.of(0, effectiveLimit, Sort.by(Sort.Direction.DESC, "createdAt"));
        return status == null ? orderRepository.findAll(pageable).getContent() : orderRepository.findByStatus(status, pageable);
    }

    @Transactional
    @CacheEvict(value = "orders", key = "#id")
    public Order updateStatus(UUID id, OrderStatus targetStatus) {
        if (targetStatus == null) {
            throw new ApiException("status must be provided", "VALIDATION_ERROR", 400);
        }

        Order existing = getOrder(id);
        OrderStatus from = existing.getStatus();
        
        if (!from.canTransitionTo(targetStatus)) {
            throw new ApiException("Invalid status transition from " + from + " to " + targetStatus, "INVALID_TRANSITION", 409);
        }

        try {
            existing.setStatus(targetStatus);
            existing.setUpdatedAt(clock.instant());
            Order saved = orderRepository.save(existing);
            LOGGER.info("OrderStatusUpdated id={} from={} to={}", saved.getId(), from, targetStatus);
            eventPublisher.publishEvent(new OrderStatusChangedEvent(this, saved, from));
            return saved;
        } catch (OptimisticLockingFailureException exception) {
            throw new ApiException(
                    "Order " + id + " was updated concurrently",
                    "CONCURRENT_MODIFICATION",
                    409
                );
        }
    }

    @Transactional
    @CacheEvict(value = "orders", key = "#id")
    public Order cancelOrder(UUID id) {
        return updateStatus(id, OrderStatus.CANCELLED);
    }

    @Transactional
    public int movePendingToProcessing() {
        // Step 1: select the oldest PENDING orders up to the batch limit — avoids a single
        // unbounded UPDATE locking the entire table when order volume is high
        Pageable batch = PageRequest.of(0, schedulerBatchSize, Sort.by(Sort.Direction.ASC, "createdAt"));
        List<UUID> pendingIds = orderRepository.findPendingOrderIds(batch);

        if (pendingIds.isEmpty()) {
            return 0;
        }

        // Step 2: update only the fetched IDs
        int count = orderRepository.movePendingToProcessingByIds(pendingIds, clock.instant());

        if (count > 0) {
            var cache = cacheManager.getCache("orders");
            if (cache != null) {
                cache.clear();
            }
        }
        entityManager.clear();
        return count;
    }

    @Transactional
    public void cleanupOldIdempotencyRecords(Instant olderThan) {
        idempotencyRecordRepository.deleteByCreatedAtBefore(olderThan);
    }
}
