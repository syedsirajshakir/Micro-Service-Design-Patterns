package com.example.inventoryservice.service;

import com.example.inventoryservice.entity.Inventory;
import com.example.inventoryservice.entity.InventoryReservation;
import com.example.inventoryservice.entity.InventoryStatus;
import com.example.inventoryservice.entity.ReservationStatus;
import com.example.inventoryservice.event.InventoryCommand;
import com.example.inventoryservice.event.InventoryEvent;
import com.example.inventoryservice.kafka.InventoryEventProducer;
import com.example.inventoryservice.repository.InventoryRepository;
import com.example.inventoryservice.repository.InventoryReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private InventoryReservationRepository inventoryReservationRepository;

    @Mock
    private InventoryEventProducer inventoryEventProducer;

    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(inventoryRepository, inventoryReservationRepository, inventoryEventProducer);
    }

    @Test
    void shouldReserveInventoryAndPublishReservedEvent() {
        UUID orderId = UUID.randomUUID();
        InventoryCommand command = new InventoryCommand(orderId, "IPHONE-15", 2);

        Inventory inventory = Inventory.builder()
                .productId("IPHONE-15")
                .availableQuantity(10)
                .reservedQuantity(0)
                .build();

        when(inventoryReservationRepository.findByOrderId(orderId)).thenReturn(Optional.empty());
        when(inventoryRepository.findByProductId("IPHONE-15")).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(invocation -> invocation.getArgument(0));

        inventoryService.reserveInventory(command);

        ArgumentCaptor<Inventory> inventoryCaptor = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryRepository).save(inventoryCaptor.capture());
        assertEquals(8, inventoryCaptor.getValue().getAvailableQuantity());
        assertEquals(2, inventoryCaptor.getValue().getReservedQuantity());

        verify(inventoryReservationRepository).save(any(InventoryReservation.class));

        ArgumentCaptor<InventoryEvent> eventCaptor = ArgumentCaptor.forClass(InventoryEvent.class);
        verify(inventoryEventProducer).sendInventoryEvent(eventCaptor.capture());
        assertEquals(InventoryStatus.INVENTORY_RESERVED, eventCaptor.getValue().status());
    }

    @Test
    void shouldPublishFailedWhenInsufficientStock() {
        UUID orderId = UUID.randomUUID();
        InventoryCommand command = new InventoryCommand(orderId, "IPHONE-15", 5);

        Inventory inventory = Inventory.builder()
                .productId("IPHONE-15")
                .availableQuantity(1)
                .reservedQuantity(0)
                .build();

        when(inventoryReservationRepository.findByOrderId(orderId)).thenReturn(Optional.empty());
        when(inventoryRepository.findByProductId("IPHONE-15")).thenReturn(Optional.of(inventory));

        inventoryService.reserveInventory(command);

        verify(inventoryRepository, never()).save(any(Inventory.class));
        verify(inventoryReservationRepository, never()).save(any(InventoryReservation.class));

        ArgumentCaptor<InventoryEvent> eventCaptor = ArgumentCaptor.forClass(InventoryEvent.class);
        verify(inventoryEventProducer).sendInventoryEvent(eventCaptor.capture());
        assertEquals(InventoryStatus.INVENTORY_FAILED, eventCaptor.getValue().status());
    }

    @Test
    void shouldIgnoreDuplicateReservationAndRepublishReservedEvent() {
        UUID orderId = UUID.randomUUID();
        InventoryCommand command = new InventoryCommand(orderId, "IPHONE-15", 1);

        InventoryReservation reservation = InventoryReservation.builder()
                .orderId(orderId)
                .productId("IPHONE-15")
                .quantity(1)
                .status(ReservationStatus.RESERVED)
                .build();

        when(inventoryReservationRepository.findByOrderId(orderId)).thenReturn(Optional.of(reservation));

        inventoryService.reserveInventory(command);

        verify(inventoryRepository, never()).findByProductId(any(String.class));

        ArgumentCaptor<InventoryEvent> eventCaptor = ArgumentCaptor.forClass(InventoryEvent.class);
        verify(inventoryEventProducer).sendInventoryEvent(eventCaptor.capture());
        assertEquals(InventoryStatus.INVENTORY_RESERVED, eventCaptor.getValue().status());
    }
}

