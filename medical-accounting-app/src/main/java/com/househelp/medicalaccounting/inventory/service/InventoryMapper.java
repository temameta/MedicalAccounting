package com.househelp.medicalaccounting.inventory.service;

import com.househelp.medicalaccounting.api.inventory.dto.InventoryItemResponse;
import com.househelp.medicalaccounting.api.medication.StockUnit;
import com.househelp.medicalaccounting.common.measure.Quantities;
import com.househelp.medicalaccounting.inventory.domain.InventoryItem;
import com.househelp.medicalaccounting.medication.service.MedicationMapper;

public final class InventoryMapper {

    private InventoryMapper() {
    }

    public static InventoryItemResponse toResponse(InventoryItem item) {
        StockUnit unit = item.getMedication().getStockUnit();

        return new InventoryItemResponse(
                item.getId(),
                MedicationMapper.toResponse(item.getMedication()),
                Quantities.normalize(item.getQuantity()),
                unit,
                unit.getDisplayName(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
