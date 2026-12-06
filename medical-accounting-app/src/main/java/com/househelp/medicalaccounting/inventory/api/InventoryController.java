package com.househelp.medicalaccounting.inventory.api;

import com.househelp.medicalaccounting.api.common.PageResponse;
import com.househelp.medicalaccounting.api.inventory.InventoryApi;
import com.househelp.medicalaccounting.api.inventory.dto.CreateInventoryItemRequest;
import com.househelp.medicalaccounting.api.inventory.dto.DecrementInventoryItemRequest;
import com.househelp.medicalaccounting.api.inventory.dto.InventoryItemResponse;
import com.househelp.medicalaccounting.api.medication.MedicationForm;
import com.househelp.medicalaccounting.api.medication.Packaging;
import com.househelp.medicalaccounting.common.api.PageableFactory;
import com.househelp.medicalaccounting.inventory.service.InventoryFilter;
import com.househelp.medicalaccounting.inventory.service.InventoryService;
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

import java.math.BigDecimal;
import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@Tag(name = "Домашняя аптечка", description = "Позиции в аптечке, остатки, поиск, фильтрация и списание")
public class InventoryController implements InventoryApi {

    private static final Map<String, String> ALLOWED_SORTS;

    static {
        Map<String, String> sorts = new LinkedHashMap<>();
        sorts.put("id", "id");
        sorts.put("name", "medication.nameNormalized");
        sorts.put("dosage", "medication.dosage");
        sorts.put("form", "medication.form");
        sorts.put("packaging", "medication.packaging");
        sorts.put("unit", "medication.stockUnit");
        sorts.put("quantity", "quantity");
        sorts.put("createdAt", "createdAt");
        sorts.put("updatedAt", "updatedAt");
        ALLOWED_SORTS = Collections.unmodifiableMap(sorts);
    }

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @Override
    @Operation(summary = "Добавить позицию лекарства в аптечку")
    public ResponseEntity<InventoryItemResponse> add(
            @Valid @RequestBody CreateInventoryItemRequest request) {
        InventoryItemResponse created = inventoryService.add(request);
        return ResponseEntity
                .created(URI.create("/api/v1/inventory/" + created.id()))
                .body(created);
    }

    @Override
    @Operation(summary = "Получить позицию аптечки по id")
    public InventoryItemResponse get(@PathVariable UUID id) {
        return inventoryService.get(id);
    }

    @Override
    @Operation(summary = "Просмотр лекарств в аптечке с поиском, фильтрацией и сортировкой")
    public PageResponse<InventoryItemResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String activeIngredient,
            @RequestParam(required = false) MedicationForm form,
            @RequestParam(required = false) Packaging packaging,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(required = false) BigDecimal minQuantity,
            @RequestParam(required = false) BigDecimal maxQuantity,
            @ParameterObject Pageable requestedPageable
    ) {
        Pageable pageable = PageableFactory.map(requestedPageable, ALLOWED_SORTS, "medication.nameNormalized");
        InventoryFilter filter = new InventoryFilter(
                search, name, activeIngredient, form, packaging, inStock, minQuantity, maxQuantity);
        return inventoryService.search(filter, pageable);
    }

    @Override
    @Operation(summary = "Уменьшить остаток лекарства",
            description = "Единица списания определяется формой и упаковкой: мл, г, пакетики, таблетки и т.д.")
    public InventoryItemResponse decrement(@PathVariable UUID id,
                                           @Valid @RequestBody DecrementInventoryItemRequest request) {
        return inventoryService.decrement(id, request.amount());
    }

    @Override
    @Operation(summary = "Удалить позицию из аптечки")
    public void delete(@PathVariable UUID id) {
        inventoryService.delete(id);
    }
}
