package com.example.paymentservice.event;

import java.util.UUID;

public record PaymentEvent(
        UUID orderId,
        PaymentEventStatus status
) {
}

