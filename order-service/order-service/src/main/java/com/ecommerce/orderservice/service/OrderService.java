package com.ecommerce.orderservice.service;

import com.ecommerce.orderservice.client.ProductClient;
import com.ecommerce.orderservice.client.UserClient;
import com.ecommerce.orderservice.dto.*;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.exception.InsufficientStockException;
import com.ecommerce.orderservice.exception.ResourceNotFoundException;
import com.ecommerce.orderservice.kafka.OrderEventProducer;
import com.ecommerce.orderservice.repository.OrderRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserClient userClient;
    private final ProductClient productClient;
    private final OrderEventProducer orderEventProducer;  // ← NEW
    private final OrderService self;

    public OrderService(OrderRepository orderRepository,
                        UserClient userClient,
                        ProductClient productClient,
                        OrderEventProducer orderEventProducer,  // ← NEW
                        @Lazy OrderService self) {
        this.orderRepository = orderRepository;
        this.userClient = userClient;
        this.productClient = productClient;
        this.orderEventProducer = orderEventProducer;  // ← NEW
        this.self = self;
    }

    public OrderResponse placeOrder(OrderRequest request) {

        UserDto user = self.getUserById(request.getUserId());
        ProductDto product = self.getProductById(request.getProductId());

        if (product.getStock() < request.getQuantity()) {
            throw new InsufficientStockException(
                    "Not enough stock for product: " + product.getName() +
                            ". Available: " + product.getStock() +
                            ", Requested: " + request.getQuantity());
        }

        BigDecimal totalPrice = product.getPrice()
                .multiply(BigDecimal.valueOf(request.getQuantity()));

        Order order = Order.builder()
                .userId(user.getId())
                .productId(product.getId())
                .quantity(request.getQuantity())
                .totalPrice(totalPrice)
                .status("PLACED")
                .orderDate(LocalDateTime.now())
                .build();

        Order savedOrder = orderRepository.save(order);

        self.updateStock(product.getId(), product.getStock() - request.getQuantity());

        // ⭐ NEW: Publish event to Kafka!
        OrderEvent event = OrderEvent.builder()
                .orderId(savedOrder.getId())
                .userId(user.getId())
                .userEmail(user.getEmail())
                .userName(user.getName())
                .productId(product.getId())
                .productName(product.getName())
                .quantity(savedOrder.getQuantity())
                .totalPrice(savedOrder.getTotalPrice())
                .status(savedOrder.getStatus())
                .build();

        orderEventProducer.sendOrderPlacedEvent(event);

        return buildOrderResponse(savedOrder, user, product);
    }

    @CircuitBreaker(name = "userService", fallbackMethod = "getUserFallback")
    public UserDto getUserById(Long userId) {
        log.info("Calling user-service for userId: {}", userId);
        return userClient.getUserById(userId);
    }

    public UserDto getUserFallback(Long userId, Throwable ex) {
        log.error("USER-SERVICE is DOWN. Using fallback for userId: {}", userId);
        return UserDto.builder()
                .id(userId)
                .name("Unknown User")
                .email("unknown@fallback.com")
                .phone("N/A")
                .address("N/A")
                .build();
    }

    @CircuitBreaker(name = "productService", fallbackMethod = "getProductFallback")
    public ProductDto getProductById(Long productId) {
        log.info("Calling product-service for productId: {}", productId);
        return productClient.getProductById(productId);
    }

    public ProductDto getProductFallback(Long productId, Throwable ex) {
        log.error("PRODUCT-SERVICE is DOWN.");
        throw new RuntimeException("Product service is down. Please try later.");
    }

    @CircuitBreaker(name = "productService", fallbackMethod = "updateStockFallback")
    public void updateStock(Long productId, Integer newStock) {
        log.info("Updating stock for productId: {} to {}", productId, newStock);
        productClient.updateStock(productId, newStock);
    }

    public void updateStockFallback(Long productId, Integer newStock, Throwable ex) {
        log.warn("Could not update stock for productId: {}", productId);
    }

    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found with id: " + id));

        UserDto user = self.getUserById(order.getUserId());
        ProductDto product = self.getProductById(order.getProductId());

        return buildOrderResponse(order, user, product);
    }

    public List<OrderResponse> getOrdersByUserId(Long userId) {
        self.getUserById(userId);
        List<Order> orders = orderRepository.findByUserId(userId);

        return orders.stream()
                .map(this::enrichOrder)
                .collect(Collectors.toList());
    }

    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
                .map(this::enrichOrder)
                .collect(Collectors.toList());
    }

    private OrderResponse enrichOrder(Order order) {
        UserDto user = self.getUserById(order.getUserId());
        ProductDto product = self.getProductById(order.getProductId());
        return buildOrderResponse(order, user, product);
    }

    private OrderResponse buildOrderResponse(Order order, UserDto user, ProductDto product) {
        return OrderResponse.builder()
                .id(order.getId())
                .userId(user.getId())
                .userName(user.getName())
                .userEmail(user.getEmail())
                .productId(product.getId())
                .productName(product.getName())
                .productPrice(product.getPrice())
                .quantity(order.getQuantity())
                .totalPrice(order.getTotalPrice())
                .status(order.getStatus())
                .orderDate(order.getOrderDate())
                .build();
    }
}