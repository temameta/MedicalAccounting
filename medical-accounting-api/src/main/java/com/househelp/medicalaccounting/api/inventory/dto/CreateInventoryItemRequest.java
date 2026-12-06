package com.househelp.medicalaccounting.api.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateInventoryItemRequest(
        @NotNull(message = "Идентификатор лекарства обязателен")
        UUID medicationId,

        @NotNull(message = "Количество обязательно")
        @DecimalMin(value = "0.001", message = "Количество должно быть больше нуля")
        @Digits(integer = 9, fraction = 3, message = "Количество должно иметь не более 9 цифр до и 3 после запятой")
        BigDecimal quantity
) {
}
