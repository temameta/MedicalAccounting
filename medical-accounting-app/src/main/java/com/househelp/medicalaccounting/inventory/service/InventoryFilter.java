package com.househelp.medicalaccounting.inventory.service;

import com.househelp.medicalaccounting.api.medication.MedicationForm;
import com.househelp.medicalaccounting.api.medication.Packaging;

import java.math.BigDecimal;

public record InventoryFilter(
        String search,
        String name,
        String activeIngredient,
        MedicationForm form,
        Packaging packaging,
        Boolean inStock,
        BigDecimal minQuantity,
        BigDecimal maxQuantity
) {
}
