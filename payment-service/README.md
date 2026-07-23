# payment-service

Payment microservice for Saga orchestration using Kafka.

## What this service does

- Consumes `PaymentCommand` from Kafka topic `payment-commands`.
- Processes payment or refund business logic.
- Persists `Payment` data in H2.
- Publishes `PaymentEvent` to topic `payment-events` using `orderId` as key.
- Handles idempotency by checking existing payment per `orderId`.

## Package overview

- `com.example.paymentservice.kafka` - Kafka consumer and producer.
- `com.example.paymentservice.service` - Payment business logic.
- `com.example.paymentservice.entity` - JPA entity and enums.
- `com.example.paymentservice.repository` - Persistence repository.
- `com.example.paymentservice.event` - Kafka message records and event status.
- `com.example.paymentservice.config` - Kafka topic bean configuration.

## Local run

```powershell
cd D:\DSA\Sorting\payment-service
.\mvnw.cmd spring-boot:run
```

## Run tests

```powershell
cd D:\DSA\Sorting\payment-service
.\mvnw.cmd test
```

## Manual Kafka test idea

1. Start Kafka locally (for example with your workspace `docker-compose.yml`).
2. Start this service.
3. Publish a `PaymentCommand` to `payment-commands` with key = `orderId`.
4. Consume from `payment-events` and verify `PAYMENT_SUCCESS`, `PAYMENT_FAILED`, or `PAYMENT_REFUNDED`.

