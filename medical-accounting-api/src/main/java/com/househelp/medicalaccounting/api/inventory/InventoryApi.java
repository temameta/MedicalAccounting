package com.househelp.medicalaccounting.api.inventory;

import com.househelp.medicalaccounting.api.common.PageResponse;
import com.househelp.medicalaccounting.api.inventory.dto.CreateInventoryItemRequest;
import com.househelp.medicalaccounting.api.inventory.dto.DecrementInventoryItemRequest;
import com.househelp.medicalaccounting.api.inventory.dto.InventoryItemResponse;
import com.househelp.medicalaccounting.api.medication.MedicationForm;
import com.househelp.medicalaccounting.api.medication.Packaging;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Public REST contract for the home cabinet inventory.
 */
@RequestMapping("/api/v1/inventory")
public interface InventoryApi {

    @PostMapping
    ResponseEntity<InventoryItemResponse> add(@Valid @RequestBody CreateInventoryItemRequest request);

    @GetMapping("/{id}")
    InventoryItemResponse get(@PathVariable UUID id);

    @GetMapping
    PageResponse<InventoryItemResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String activeIngredient,
            @RequestParam(required = false) MedicationForm form,
            @RequestParam(required = false) Packaging packaging,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(required = false) BigDecimal minQuantity,
            @RequestParam(required = false) BigDecimal maxQuantity,
            Pageable requestedPageable
    );

    @PostMapping("/{id}/decrement")
    InventoryItemResponse decrement(@PathVariable UUID id,
                                    @Valid @RequestBody DecrementInventoryItemRequest request);

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id);
}
