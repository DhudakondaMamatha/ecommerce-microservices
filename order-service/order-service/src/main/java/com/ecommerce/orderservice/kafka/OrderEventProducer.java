package com.ecommerce.orderservice.kafka;

import com.ecommerce.orderservice.dto.OrderEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderEventProducer {

    private final KafkaTemplate<String, OrderEvent> kafkaTemplate;

    private static final String TOPIC = "order-placed";

    public void sendOrderPlacedEvent(OrderEvent event) {
        log.info("📤 Sending event to Kafka topic '{}': Order #{}", TOPIC, event.getOrderId());
        kafkaTemplate.send(TOPIC, event);
        log.info("✅ Event sent to Kafka successfully!");
    }
}