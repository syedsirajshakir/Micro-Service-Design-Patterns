package com.example.inventoryservice.kafka;

import com.example.inventoryservice.event.InventoryEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryEventProducer {

    public static final String INVENTORY_EVENTS_TOPIC = "inventory-events";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void sendInventoryEvent(InventoryEvent event) {
        kafkaTemplate.send(INVENTORY_EVENTS_TOPIC, event.orderId().toString(), event);
        log.info("Published inventory event status={} for orderId={} productId={} quantity={}",
                event.status(), event.orderId(), event.productId(), event.quantity());
    }
}

