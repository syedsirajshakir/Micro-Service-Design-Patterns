package com.example.inventoryservice.event;

import java.util.UUID;

public record InventoryCommand(
        UUID orderId,
        String productId,
        int quantity
) {
}

