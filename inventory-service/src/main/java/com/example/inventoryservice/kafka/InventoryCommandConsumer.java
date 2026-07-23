package com.example.inventoryservice.kafka;

import com.example.inventoryservice.event.InventoryCommand;
import com.example.inventoryservice.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryCommandConsumer {

    public static final String INVENTORY_COMMANDS_TOPIC = "inventory-commands";

    private final InventoryService inventoryService;

    @KafkaListener(
            topics = INVENTORY_COMMANDS_TOPIC,
            groupId = "inventory-service",
            properties = {
                    "spring.json.value.default.type=com.example.inventoryservice.event.InventoryCommand",
                    "spring.json.trusted.packages=com.example.inventoryservice.event,com.example.orderservice.event,com.example.orderservice.dto,com.example.*"
            }
    )
    @SuppressWarnings("unused")
    public void consume(InventoryCommand command) {
        if (command == null || command.orderId() == null) {
            log.warn("Received invalid inventory command");
            return;
        }
        log.info("Received inventory command for orderId={} productId={} quantity={}", command.orderId(), command.productId(), command.quantity());
        inventoryService.reserveInventory(command);
    }
}

