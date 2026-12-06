package com.househelp.medicalaccounting.api.medication.dto;

import com.househelp.medicalaccounting.api.medication.MedicationForm;
import com.househelp.medicalaccounting.api.medication.Packaging;
import com.househelp.medicalaccounting.api.medication.StockUnit;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MedicationResponse(
        UUID id,
        String name,
        List<String> activeIngredients,
        String dosage,
        MedicationForm form,
        String formDisplayName,
        Packaging packaging,
        String packagingDisplayName,
        StockUnit stockUnit,
        String stockUnitDisplayName,
        Instant createdAt,
        Instant updatedAt
) {
}
