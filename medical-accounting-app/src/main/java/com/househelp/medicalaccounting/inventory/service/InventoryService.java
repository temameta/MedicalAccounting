package com.househelp.medicalaccounting.inventory.service;

import com.househelp.medicalaccounting.api.common.PageResponse;
import com.househelp.medicalaccounting.api.inventory.dto.CreateInventoryItemRequest;
import com.househelp.medicalaccounting.api.inventory.dto.InventoryItemResponse;
import com.househelp.medicalaccounting.api.medication.StockUnit;
import com.househelp.medicalaccounting.common.api.PageResponseFactory;
import com.househelp.medicalaccounting.common.error.BadRequestException;
import com.househelp.medicalaccounting.common.error.ConflictException;
import com.househelp.medicalaccounting.common.error.NotFoundException;
import com.househelp.medicalaccounting.common.measure.Quantities;
import com.househelp.medicalaccounting.inventory.domain.InventoryItem;
import com.househelp.medicalaccounting.inventory.domain.InventoryItemRepository;
import com.househelp.medicalaccounting.medication.domain.Medication;
import com.househelp.medicalaccounting.medication.domain.MedicationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final InventoryItemRepository inventoryItemRepository;
    private final MedicationRepository medicationRepository;

    public InventoryService(InventoryItemRepository inventoryItemRepository,
                            MedicationRepository medicationRepository) {
        this.inventoryItemRepository = inventoryItemRepository;
        this.medicationRepository = medicationRepository;
    }

    @Transactional
    public InventoryItemResponse add(CreateInventoryItemRequest request) {
        Medication medication = medicationRepository.findDetailedById(request.medicationId())
                .orElseThrow(() -> new NotFoundException(
                        "Лекарство с id " + request.medicationId() + " не найдено"));

        validateAmount(request.quantity(), medication.getStockUnit(), "Количество");

        InventoryItem item = InventoryItem.create(medication, request.quantity());
        InventoryItem saved = inventoryItemRepository.saveAndFlush(item);
        log.info("action=inventory_item_added itemId={} medicationId={} medication='{}' quantity={} unit={}",
                saved.getId(), medication.getId(), medication.getName(),
                Quantities.normalize(saved.getQuantity()), medication.getStockUnit());

        return InventoryMapper.toResponse(saved);
    }

    @Transactional
    public InventoryItemResponse decrement(UUID id, BigDecimal amount) {
        InventoryItem item = inventoryItemRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Позиция аптечки с id " + id + " не найдена"));

        StockUnit unit = item.getMedication().getStockUnit();
        validateAmount(amount, unit, "Количество для списания");

        if (amount.compareTo(item.getQuantity()) > 0) {
            log.warn("action=inventory_decrement_rejected itemId={} medicationId={} reason=insufficient_quantity "
                            + "available={} requested={} unit={}",
                    id, item.getMedication().getId(), Quantities.normalize(item.getQuantity()),
                    Quantities.normalize(amount), unit);
            throw new ConflictException(
                    "Недостаточно лекарства: остаток " + Quantities.normalize(item.getQuantity())
                            + " " + unit.getDisplayName() + ", запрошено "
                            + Quantities.normalize(amount) + " " + unit.getDisplayName());
        }

        item.decrement(amount);
        InventoryItem saved = inventoryItemRepository.saveAndFlush(item);
        log.info("action=inventory_item_decremented itemId={} medicationId={} amount={} remaining={} unit={}",
                id, item.getMedication().getId(), Quantities.normalize(amount),
                Quantities.normalize(saved.getQuantity()), unit);

        return InventoryMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public InventoryItemResponse get(UUID id) {
        log.debug("action=inventory_item_get itemId={}", id);
        InventoryItem item = inventoryItemRepository.findDetailedById(id)
                .orElseThrow(() -> new NotFoundException("Позиция аптечки с id " + id + " не найдена"));
        return InventoryMapper.toResponse(item);
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryItemResponse> search(InventoryFilter filter, Pageable pageable) {
        validateQuantityRange(filter.minQuantity(), filter.maxQuantity());
        log.debug("action=inventory_search search='{}' name='{}' activeIngredient='{}' form={} packaging={} "
                        + "inStock={} page={} size={}",
                filter.search(), filter.name(), filter.activeIngredient(), filter.form(), filter.packaging(),
                filter.inStock(), pageable.getPageNumber(), pageable.getPageSize());

        Page<InventoryItemResponse> page = inventoryItemRepository
                .findAll(InventorySpecifications.filtered(filter), pageable)
                .map(InventoryMapper::toResponse);
        return PageResponseFactory.from(page);
    }

    @Transactional
    public void delete(UUID id) {
        InventoryItem item = inventoryItemRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Позиция аптечки с id " + id + " не найдена"));

        UUID medicationId = item.getMedication().getId();
        String medicationName = item.getMedication().getName();
        BigDecimal remaining = Quantities.normalize(item.getQuantity());

        inventoryItemRepository.delete(item);
        inventoryItemRepository.flush();

        log.info("action=inventory_item_deleted itemId={} medicationId={} medication='{}' remaining={}",
                id, medicationId, medicationName, remaining);
    }

    private void validateAmount(BigDecimal amount, StockUnit unit, String fieldName) {
        if (amount == null || amount.signum() <= 0) {
            throw new BadRequestException(fieldName + " должно быть больше нуля");
        }
        if (unit.isDiscrete() && !Quantities.isWhole(amount)) {
            throw new BadRequestException(
                    fieldName + " для данной формы должно быть целым числом ("
                            + unit.getDisplayName() + ")");
        }
    }

    private void validateQuantityRange(BigDecimal minQuantity, BigDecimal maxQuantity) {
        if (minQuantity != null && minQuantity.signum() < 0) {
            throw new BadRequestException("Минимальное количество не может быть отрицательным");
        }
        if (maxQuantity != null && maxQuantity.signum() < 0) {
            throw new BadRequestException("Максимальное количество не может быть отрицательным");
        }
        if (minQuantity != null && maxQuantity != null && minQuantity.compareTo(maxQuantity) > 0) {
            throw new BadRequestException("Минимальное количество не может быть больше максимального");
        }
    }
}
