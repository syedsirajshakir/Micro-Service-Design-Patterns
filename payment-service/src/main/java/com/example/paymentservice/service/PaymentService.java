package com.example.paymentservice.service;

import com.example.paymentservice.entity.Payment;
import com.example.paymentservice.entity.PaymentAction;
import com.example.paymentservice.entity.PaymentStatus;
import com.example.paymentservice.event.PaymentCommand;
import com.example.paymentservice.event.PaymentEvent;
import com.example.paymentservice.event.PaymentEventStatus;
import com.example.paymentservice.kafka.PaymentEventProducer;
import com.example.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentEventProducer paymentEventProducer;

    @Transactional
    public void process(PaymentCommand command) {
        if (command == null || command.orderId() == null || command.action() == null) {
            log.warn("Ignoring invalid payment command");
            return;
        }

        log.info("Processing {} command for orderId={}", command.action(), command.orderId());

        if (command.action() == PaymentAction.PAYMENT) {
            processInitialPayment(command);
            return;
        }

        if (command.action() == PaymentAction.REFUND) {
            processRefund(command);
        }
    }

    private void processInitialPayment(PaymentCommand command) {
        Optional<Payment> existingPayment = paymentRepository.findByOrderId(command.orderId());
        if (existingPayment.isPresent()) {
            Payment payment = existingPayment.get();
            log.info("Payment already exists for orderId={}, status={}", command.orderId(), payment.getStatus());
            publishFromStoredStatus(payment);
            return;
        }

        boolean paymentSuccessful = processPayment(command);
        PaymentStatus status = paymentSuccessful ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;

        Payment payment = Payment.builder()
                .orderId(command.orderId())
                .amount(command.amount())
                .status(status)
                .build();
        paymentRepository.save(payment);

        if (paymentSuccessful) {
            log.info("Payment successful for orderId={}", command.orderId());
            paymentEventProducer.sendPaymentEvent(new PaymentEvent(command.orderId(), PaymentEventStatus.PAYMENT_SUCCESS));
        } else {
            log.info("Payment failed for orderId={}", command.orderId());
            paymentEventProducer.sendPaymentEvent(new PaymentEvent(command.orderId(), PaymentEventStatus.PAYMENT_FAILED));
        }
    }

    private void processRefund(PaymentCommand command) {
        log.info("Refunding payment for orderId={}", command.orderId());

        Optional<Payment> existingPayment = paymentRepository.findByOrderId(command.orderId());
        if (existingPayment.isEmpty()) {
            log.warn("No payment found for refund, orderId={}", command.orderId());
            paymentEventProducer.sendPaymentEvent(new PaymentEvent(command.orderId(), PaymentEventStatus.PAYMENT_FAILED));
            return;
        }

        Payment payment = existingPayment.get();
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            log.info("Payment already refunded for orderId={}", command.orderId());
            paymentEventProducer.sendPaymentEvent(new PaymentEvent(command.orderId(), PaymentEventStatus.PAYMENT_REFUNDED));
            return;
        }

        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            log.warn("Refund rejected for orderId={} because status={}", command.orderId(), payment.getStatus());
            paymentEventProducer.sendPaymentEvent(new PaymentEvent(command.orderId(), PaymentEventStatus.PAYMENT_FAILED));
            return;
        }

        boolean refundSuccessful = processRefundInternal(command);
        if (refundSuccessful) {
            payment.setStatus(PaymentStatus.REFUNDED);
            paymentRepository.save(payment);
            log.info("Payment refunded for orderId={}", command.orderId());
            paymentEventProducer.sendPaymentEvent(new PaymentEvent(command.orderId(), PaymentEventStatus.PAYMENT_REFUNDED));
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            log.info("Refund failed for orderId={}", command.orderId());
            paymentEventProducer.sendPaymentEvent(new PaymentEvent(command.orderId(), PaymentEventStatus.PAYMENT_FAILED));
        }
    }

    private void publishFromStoredStatus(Payment payment) {
        PaymentEventStatus eventStatus;
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            eventStatus = PaymentEventStatus.PAYMENT_SUCCESS;
        } else if (payment.getStatus() == PaymentStatus.REFUNDED) {
            eventStatus = PaymentEventStatus.PAYMENT_REFUNDED;
        } else {
            eventStatus = PaymentEventStatus.PAYMENT_FAILED;
        }
        paymentEventProducer.sendPaymentEvent(new PaymentEvent(payment.getOrderId(), eventStatus));
    }

    private boolean processPayment(PaymentCommand command) {
        // Easy learning hook: set to false to simulate a payment failure path.
        return true;
    }

    private boolean processRefundInternal(PaymentCommand command) {
        // Easy learning hook: set to false to simulate a refund failure path.
        return true;
    }
}

