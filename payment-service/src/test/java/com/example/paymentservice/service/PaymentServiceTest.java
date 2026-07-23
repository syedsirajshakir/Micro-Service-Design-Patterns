package com.example.paymentservice.service;

import com.example.paymentservice.entity.Payment;
import com.example.paymentservice.entity.PaymentAction;
import com.example.paymentservice.entity.PaymentStatus;
import com.example.paymentservice.event.PaymentCommand;
import com.example.paymentservice.event.PaymentEvent;
import com.example.paymentservice.event.PaymentEventStatus;
import com.example.paymentservice.kafka.PaymentEventProducer;
import com.example.paymentservice.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentEventProducer paymentEventProducer;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(paymentRepository, paymentEventProducer);
    }

    @Test
    void shouldProcessPaymentAndPublishSuccessEvent() {
        UUID orderId = UUID.randomUUID();
        PaymentCommand command = new PaymentCommand(orderId, BigDecimal.valueOf(70000), PaymentAction.PAYMENT);

        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.process(command);

        ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(paymentCaptor.capture());
        assertEquals(orderId, paymentCaptor.getValue().getOrderId());
        assertEquals(PaymentStatus.SUCCESS, paymentCaptor.getValue().getStatus());

        ArgumentCaptor<PaymentEvent> eventCaptor = ArgumentCaptor.forClass(PaymentEvent.class);
        verify(paymentEventProducer).sendPaymentEvent(eventCaptor.capture());
        assertEquals(PaymentEventStatus.PAYMENT_SUCCESS, eventCaptor.getValue().status());
        assertEquals(orderId, eventCaptor.getValue().orderId());
    }

    @Test
    void shouldNotCreateDuplicatePaymentForSameOrder() {
        UUID orderId = UUID.randomUUID();
        PaymentCommand command = new PaymentCommand(orderId, BigDecimal.valueOf(70000), PaymentAction.PAYMENT);

        Payment existingPayment = Payment.builder()
                .orderId(orderId)
                .amount(BigDecimal.valueOf(70000))
                .status(PaymentStatus.SUCCESS)
                .build();

        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.of(existingPayment));

        paymentService.process(command);

        verify(paymentRepository, never()).save(any(Payment.class));

        ArgumentCaptor<PaymentEvent> eventCaptor = ArgumentCaptor.forClass(PaymentEvent.class);
        verify(paymentEventProducer).sendPaymentEvent(eventCaptor.capture());
        assertSame(orderId, eventCaptor.getValue().orderId());
        assertEquals(PaymentEventStatus.PAYMENT_SUCCESS, eventCaptor.getValue().status());
    }

    @Test
    void shouldProcessRefundAndPublishRefundedEvent() {
        UUID orderId = UUID.randomUUID();
        PaymentCommand command = new PaymentCommand(orderId, BigDecimal.valueOf(70000), PaymentAction.REFUND);

        Payment existingPayment = Payment.builder()
                .orderId(orderId)
                .amount(BigDecimal.valueOf(70000))
                .status(PaymentStatus.SUCCESS)
                .build();

        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.of(existingPayment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.process(command);

        ArgumentCaptor<Payment> paymentCaptor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(paymentCaptor.capture());
        assertEquals(PaymentStatus.REFUNDED, paymentCaptor.getValue().getStatus());

        ArgumentCaptor<PaymentEvent> eventCaptor = ArgumentCaptor.forClass(PaymentEvent.class);
        verify(paymentEventProducer).sendPaymentEvent(eventCaptor.capture());
        assertEquals(PaymentEventStatus.PAYMENT_REFUNDED, eventCaptor.getValue().status());
    }
}

