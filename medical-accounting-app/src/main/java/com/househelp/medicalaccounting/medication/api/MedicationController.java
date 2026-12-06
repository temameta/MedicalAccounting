package com.househelp.medicalaccounting.medication.api;

import com.househelp.medicalaccounting.api.common.PageResponse;
import com.househelp.medicalaccounting.api.medication.MedicationApi;
import com.househelp.medicalaccounting.api.medication.MedicationForm;
import com.househelp.medicalaccounting.api.medication.Packaging;
import com.househelp.medicalaccounting.api.medication.dto.MedicationRequest;
import com.househelp.medicalaccounting.api.medication.dto.MedicationResponse;
import com.househelp.medicalaccounting.common.api.PageableFactory;
import com.househelp.medicalaccounting.medication.service.MedicationFilter;
import com.househelp.medicalaccounting.medication.service.MedicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@Tag(name = "Справочник лекарств", description = "Добавление, изменение, поиск и удаление лекарств из базы")
public class MedicationController implements MedicationApi {

    private static final Map<String, String> ALLOWED_SORTS;

    static {
        Map<String, String> sorts = new LinkedHashMap<>();
        sorts.put("id", "id");
        sorts.put("name", "nameNormalized");
        sorts.put("dosage", "dosage");
        sorts.put("form", "form");
        sorts.put("packaging", "packaging");
        sorts.put("unit", "stockUnit");
        sorts.put("createdAt", "createdAt");
        sorts.put("updatedAt", "updatedAt");
        ALLOWED_SORTS = Collections.unmodifiableMap(sorts);
    }

    private final MedicationService medicationService;

    public MedicationController(MedicationService medicationService) {
        this.medicationService = medicationService;
    }

    @Override
    @Operation(summary = "Добавить лекарство в справочник")
    public ResponseEntity<MedicationResponse> create(@Valid @RequestBody MedicationRequest request) {
        MedicationResponse created = medicationService.create(request);
        return ResponseEntity
                .created(URI.create("/api/v1/medications/" + created.id()))
                .body(created);
    }

    @Override
    @Operation(summary = "Получить лекарство из справочника по id")
    public MedicationResponse get(@PathVariable UUID id) {
        return medicationService.get(id);
    }

    @Override
    @Operation(summary = "Поиск лекарств в справочнике с фильтрацией и сортировкой")
    public PageResponse<MedicationResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String activeIngredient,
            @RequestParam(required = false) MedicationForm form,
            @RequestParam(required = false) Packaging packaging,
            @ParameterObject Pageable requestedPageable
    ) {
        Pageable pageable = PageableFactory.map(requestedPageable, ALLOWED_SORTS, "nameNormalized");
        MedicationFilter filter = new MedicationFilter(search, name, activeIngredient, form, packaging);
        return medicationService.search(filter, pageable);
    }

    @Override
    @Operation(summary = "Изменить лекарство в справочнике")
    public MedicationResponse update(@PathVariable UUID id,
                                     @Valid @RequestBody MedicationRequest request) {
        return medicationService.update(id, request);
    }

    @Override
    @Operation(summary = "Удалить лекарство из справочника",
            description = "Если лекарство используется в аптечке, нужен параметр cascade=true")
    public void delete(@PathVariable UUID id,
                       @RequestParam(defaultValue = "false") boolean cascade) {
        medicationService.delete(id, cascade);
    }
}
