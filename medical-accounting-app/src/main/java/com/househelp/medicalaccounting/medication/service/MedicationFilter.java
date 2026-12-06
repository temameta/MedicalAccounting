package com.househelp.medicalaccounting.medication.service;

import com.househelp.medicalaccounting.api.medication.MedicationForm;
import com.househelp.medicalaccounting.api.medication.Packaging;

public record MedicationFilter(
        String search,
        String name,
        String activeIngredient,
        MedicationForm form,
        Packaging packaging
) {
}
