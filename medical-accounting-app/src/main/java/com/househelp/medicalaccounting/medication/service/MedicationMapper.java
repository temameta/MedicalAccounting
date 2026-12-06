package com.househelp.medicalaccounting.medication.service;

import com.househelp.medicalaccounting.api.medication.dto.MedicationResponse;
import com.househelp.medicalaccounting.medication.domain.ActiveIngredient;
import com.househelp.medicalaccounting.medication.domain.Medication;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface MedicationMapper {

    @Mapping(target = "activeIngredients", source = "activeIngredients", qualifiedByName = "ingredientNames")
    @Mapping(target = "formDisplayName", source = "form.displayName")
    @Mapping(target = "packagingDisplayName", source = "packaging.displayName")
    @Mapping(target = "stockUnitDisplayName", source = "stockUnit.displayName")
    MedicationResponse toResponse(Medication medication);

    @Named("ingredientNames")
    default List<String> ingredientNames(List<ActiveIngredient> ingredients) {
        if (ingredients == null) {
            return List.of();
        }
        return ingredients.stream()
                .map(ActiveIngredient::getName)
                .toList();
    }
}
