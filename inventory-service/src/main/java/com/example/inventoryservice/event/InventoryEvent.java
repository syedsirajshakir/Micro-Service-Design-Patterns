package com.example.inventoryservice.event;

import com.example.inventoryservice.entity.InventoryStatus;

import java.util.UUID;

public record InventoryEvent(
        UUID orderId,
        String productId,
        int quantity,
        InventoryStatus status
) {
}

