package com.example.paymentservice.kafka;

import com.example.paymentservice.event.PaymentCommand;
import com.example.paymentservice.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentCommandConsumer {

    public static final String PAYMENT_COMMANDS_TOPIC = "payment-commands";

    private final PaymentService paymentService;

    @KafkaListener(
            topics = PAYMENT_COMMANDS_TOPIC,
            groupId = "payment-service",
            properties = {
                    "spring.json.value.default.type=com.example.paymentservice.event.PaymentCommand",
                    "spring.json.trusted.packages=com.example.paymentservice.event,com.example.orderservice.event,com.example.orderservice.dto,com.example.*"
            }
    )
    @SuppressWarnings("unused")
    public void consume(PaymentCommand command) {
        if (command == null || command.orderId() == null) {
            log.warn("Received invalid payment command");
            return;
        }
        log.info("Received payment command for orderId={} action={}", command.orderId(), command.action());
        paymentService.process(command);
    }
}

