package com.househelp.medicalaccounting.api.medication.dto;

import com.househelp.medicalaccounting.api.medication.MedicationForm;
import com.househelp.medicalaccounting.api.medication.Packaging;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record MedicationRequest(
        @NotBlank(message = "Название обязательно")
        @Size(max = 200, message = "Название не должно быть длиннее 200 символов")
        String name,

        @NotEmpty(message = "Нужен хотя бы один активный компонент")
        @Size(max = 20, message = "Нельзя указать больше 20 активных компонентов")
        List<@NotBlank(message = "Активный компонент не может быть пустым")
        @Size(max = 200, message = "Активный компонент не должен быть длиннее 200 символов")
                String> activeIngredients,

        @NotBlank(message = "Дозировка обязательна")
        @Size(max = 100, message = "Дозировка не должна быть длиннее 100 символов")
        String dosage,

        @NotNull(message = "Лекарственная форма обязательна")
        MedicationForm form,

        @NotNull(message = "Упаковка обязательна")
        Packaging packaging
) {
}
