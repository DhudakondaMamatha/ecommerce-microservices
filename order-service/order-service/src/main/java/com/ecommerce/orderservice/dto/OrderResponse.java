package com.ecommerce.orderservice.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderResponse {

    private Long id;
    private Long userId;
    private String userName;       // fetched from User Service
    private String userEmail;      // fetched from User Service
    private Long productId;
    private String productName;    // fetched from Product Service
    private BigDecimal productPrice; // fetched from Product Service
    private Integer quantity;
    private BigDecimal totalPrice;
    private String status;
    private LocalDateTime orderDate;
}