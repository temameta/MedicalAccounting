package com.househelp.medicalaccounting.api.inventory.dto;

import com.househelp.medicalaccounting.api.medication.StockUnit;
import com.househelp.medicalaccounting.api.medication.dto.MedicationResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record InventoryItemResponse(
        UUID id,
        MedicationResponse medication,
        BigDecimal quantity,
        StockUnit unit,
        String unitDisplayName,
        Instant createdAt,
        Instant updatedAt
) {
}
