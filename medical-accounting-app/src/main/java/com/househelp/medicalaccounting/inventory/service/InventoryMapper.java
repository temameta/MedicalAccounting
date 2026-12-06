package com.househelp.medicalaccounting.inventory.service;

import com.househelp.medicalaccounting.api.inventory.dto.InventoryItemResponse;
import com.househelp.medicalaccounting.common.measure.Quantities;
import com.househelp.medicalaccounting.inventory.domain.InventoryItem;
import com.househelp.medicalaccounting.medication.service.MedicationMapper;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.math.BigDecimal;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        uses = MedicationMapper.class,
        injectionStrategy = InjectionStrategy.CONSTRUCTOR,
        unmappedTargetPolicy = ReportingPolicy.ERROR
)
public interface InventoryMapper {

    @Mapping(target = "unit", source = "medication.stockUnit")
    @Mapping(target = "unitDisplayName", source = "medication.stockUnit.displayName")
    @Mapping(target = "quantity", source = "quantity", qualifiedByName = "normalizedQuantity")
    InventoryItemResponse toResponse(InventoryItem item);

    @Named("normalizedQuantity")
    default BigDecimal normalizedQuantity(BigDecimal quantity) {
        return quantity == null ? null : Quantities.normalize(quantity);
    }
}
