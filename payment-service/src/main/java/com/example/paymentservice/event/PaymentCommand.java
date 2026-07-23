package com.example.paymentservice.event;

import com.example.paymentservice.entity.PaymentAction;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentCommand(
        UUID orderId,
        BigDecimal amount,
        PaymentAction action
) {
}

