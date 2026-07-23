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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryReservationRepository inventoryReservationRepository;
    private final InventoryEventProducer inventoryEventProducer;

    @Transactional
    public void reserveInventory(InventoryCommand command) {
        if (command == null || command.orderId() == null || command.productId() == null || command.productId().isBlank() || command.quantity() <= 0) {
            log.warn("Received invalid inventory command");
            return;
        }

        log.info("Checking inventory for orderId={} productId={} quantity={}", command.orderId(), command.productId(), command.quantity());

        Optional<InventoryReservation> existingReservation = inventoryReservationRepository.findByOrderId(command.orderId());
        if (existingReservation.isPresent()) {
            InventoryReservation reservation = existingReservation.get();
            log.info("Duplicate inventory command detected for orderId={} reservationStatus={}", command.orderId(), reservation.getStatus());
            InventoryStatus status = reservation.getStatus() == ReservationStatus.RESERVED
                    ? InventoryStatus.INVENTORY_RESERVED
                    : InventoryStatus.INVENTORY_FAILED;
            inventoryEventProducer.sendInventoryEvent(new InventoryEvent(command.orderId(), command.productId(), command.quantity(), status));
            return;
        }

        Optional<Inventory> inventoryOptional = inventoryRepository.findByProductId(command.productId());
        if (inventoryOptional.isEmpty()) {
            log.info("Inventory reservation failed for orderId={} because productId={} does not exist", command.orderId(), command.productId());
            inventoryEventProducer.sendInventoryEvent(new InventoryEvent(command.orderId(), command.productId(), command.quantity(), InventoryStatus.INVENTORY_FAILED));
            return;
        }

        Inventory inventory = inventoryOptional.get();
        Integer available = inventory.getAvailableQuantity();
        if (available == null || available < command.quantity()) {
            log.info("Inventory reservation failed for orderId={} productId={} available={} requested={}",
                    command.orderId(), command.productId(), available, command.quantity());
            inventoryEventProducer.sendInventoryEvent(new InventoryEvent(command.orderId(), command.productId(), command.quantity(), InventoryStatus.INVENTORY_FAILED));
            return;
        }

        inventory.setAvailableQuantity(available - command.quantity());
        inventory.setReservedQuantity(inventory.getReservedQuantity() + command.quantity());
        inventoryRepository.save(inventory);

        InventoryReservation reservation = InventoryReservation.builder()
                .orderId(command.orderId())
                .productId(command.productId())
                .quantity(command.quantity())
                .status(ReservationStatus.RESERVED)
                .build();
        inventoryReservationRepository.save(reservation);

        log.info("Inventory reservation successful for orderId={} productId={} quantity={}", command.orderId(), command.productId(), command.quantity());
        inventoryEventProducer.sendInventoryEvent(new InventoryEvent(command.orderId(), command.productId(), command.quantity(), InventoryStatus.INVENTORY_RESERVED));
    }
}

