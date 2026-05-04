package com.ecommerce.notificationservice.listener;

import com.ecommerce.notificationservice.dto.OrderEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OrderEventListener {

    @KafkaListener(topics = "order-placed", groupId = "notification-group")
    public void handleOrderPlaced(OrderEvent event) {

        log.info("====================================================");
        log.info("📧 NEW ORDER NOTIFICATION RECEIVED FROM KAFKA!");
        log.info("====================================================");
        log.info("Order ID: {}", event.getOrderId());
        log.info("User: {} ({})", event.getUserName(), event.getUserEmail());
        log.info("Product: {}", event.getProductName());
        log.info("Quantity: {}", event.getQuantity());
        log.info("Total Price: ₹{}", event.getTotalPrice());
        log.info("Status: {}", event.getStatus());
        log.info("====================================================");

        // Simulate sending email
        sendEmail(event);

        // Simulate sending SMS
        sendSms(event);
    }

    private void sendEmail(OrderEvent event) {
        log.info("📧 EMAIL SENT to {} : 'Your order #{} has been placed successfully!'",
                event.getUserEmail(), event.getOrderId());
    }

    private void sendSms(OrderEvent event) {
        log.info("📱 SMS SENT : 'Order #{} placed. Total: ₹{}'",
                event.getOrderId(), event.getTotalPrice());
    }
}