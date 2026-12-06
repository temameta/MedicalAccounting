package com.househelp.medicalaccounting.api.medication;

import com.househelp.medicalaccounting.api.common.PageResponse;
import com.househelp.medicalaccounting.api.medication.dto.MedicationRequest;
import com.househelp.medicalaccounting.api.medication.dto.MedicationResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.UUID;

/**
 * Public REST contract for the medication catalog.
 * <p>
 * The application module implements this interface; clients can depend on this module alone
 * to obtain request/response types and endpoint definitions.
 */
@RequestMapping("/api/v1/medications")
public interface MedicationApi {

    @PostMapping
    ResponseEntity<MedicationResponse> create(@Valid @RequestBody MedicationRequest request);

    @GetMapping("/{id}")
    MedicationResponse get(@PathVariable UUID id);

    @GetMapping
    PageResponse<MedicationResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String activeIngredient,
            @RequestParam(required = false) MedicationForm form,
            @RequestParam(required = false) Packaging packaging,
            Pageable requestedPageable
    );

    @PutMapping("/{id}")
    MedicationResponse update(@PathVariable UUID id,
                              @Valid @RequestBody MedicationRequest request);

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id,
                @RequestParam(defaultValue = "false") boolean cascade);
}
