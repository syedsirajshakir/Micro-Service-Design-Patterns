# inventory-service

Inventory microservice for Saga orchestration with Kafka.

## Responsibilities

- Consumes `InventoryCommand` from `inventory-commands`.
- Checks product stock.
- Reserves inventory for an order.
- Persists inventory updates and reservation tracking for idempotency.
- Publishes `InventoryEvent` to `inventory-events` using `orderId` as Kafka key.

## Package layout

- `com.example.inventoryservice.kafka` - Kafka consumer/producer.
- `com.example.inventoryservice.service` - Inventory business logic.
- `com.example.inventoryservice.entity` - JPA entities and enums.
- `com.example.inventoryservice.repository` - JPA repositories.
- `com.example.inventoryservice.event` - command/event records.
- `com.example.inventoryservice.config` - Kafka topics.

## Local run

```powershell
cd D:\DSA\Sorting\inventory-service
.\mvnw.cmd spring-boot:run
```

## Run tests

```powershell
cd D:\DSA\Sorting\inventory-service
.\mvnw.cmd test
```

## Kafka test idea

1. Start Kafka locally.
2. Start this service.
3. Send `InventoryCommand` to `inventory-commands` with key `orderId`.
4. Read `inventory-events` and validate `INVENTORY_RESERVED` or `INVENTORY_FAILED`.

