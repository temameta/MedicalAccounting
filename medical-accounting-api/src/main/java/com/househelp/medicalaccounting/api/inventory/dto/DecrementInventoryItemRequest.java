package com.househelp.medicalaccounting.api.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record DecrementInventoryItemRequest(
        @NotNull(message = "Количество для списания обязательно")
        @DecimalMin(value = "0.001", message = "Количество для списания должно быть больше нуля")
        @Digits(integer = 9, fraction = 3, message = "Количество должно иметь не более 9 цифр до и 3 после запятой")
        BigDecimal amount
) {
}
