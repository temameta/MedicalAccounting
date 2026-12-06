package com.househelp.medicalaccounting.medication.service;

import com.househelp.medicalaccounting.api.medication.dto.MedicationResponse;
import com.househelp.medicalaccounting.medication.domain.ActiveIngredient;
import com.househelp.medicalaccounting.medication.domain.Medication;

import java.util.List;

public final class MedicationMapper {

    private MedicationMapper() {
    }

    public static MedicationResponse toResponse(Medication medication) {
        List<String> ingredients = medication.getActiveIngredients().stream()
                .map(ActiveIngredient::getName)
                .toList();

        return new MedicationResponse(
                medication.getId(),
                medication.getName(),
                ingredients,
                medication.getDosage(),
                medication.getForm(),
                medication.getForm().getDisplayName(),
                medication.getPackaging(),
                medication.getPackaging().getDisplayName(),
                medication.getStockUnit(),
                medication.getStockUnit().getDisplayName(),
                medication.getCreatedAt(),
                medication.getUpdatedAt()
        );
    }
}
