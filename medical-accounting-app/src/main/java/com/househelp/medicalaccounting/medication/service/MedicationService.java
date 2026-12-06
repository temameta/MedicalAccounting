package com.househelp.medicalaccounting.medication.service;

import com.househelp.medicalaccounting.api.common.PageResponse;
import com.househelp.medicalaccounting.api.medication.dto.MedicationRequest;
import com.househelp.medicalaccounting.api.medication.dto.MedicationResponse;
import com.househelp.medicalaccounting.common.api.PageResponseFactory;
import com.househelp.medicalaccounting.common.error.ConflictException;
import com.househelp.medicalaccounting.common.error.NotFoundException;
import com.househelp.medicalaccounting.inventory.domain.InventoryItemRepository;
import com.househelp.medicalaccounting.medication.domain.Medication;
import com.househelp.medicalaccounting.medication.domain.MedicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MedicationService {

    private final MedicationRepository medicationRepository;
    private final InventoryItemRepository inventoryItemRepository;
    private final MedicationMapper medicationMapper;

    @Transactional
    public MedicationResponse create(MedicationRequest request) {
        Medication medication = Medication.builder()
                .name(request.name())
                .activeIngredients(request.activeIngredients())
                .dosage(request.dosage())
                .form(request.form())
                .packaging(request.packaging())
                .build();

        Medication saved = medicationRepository.saveAndFlush(medication);
        log.info("action=medication_created medicationId={} name='{}' form={} packaging={} unit={}",
                saved.getId(), saved.getName(), saved.getForm(), saved.getPackaging(), saved.getStockUnit());

        return medicationMapper.toResponse(saved);
    }

    @Transactional
    public MedicationResponse update(UUID id, MedicationRequest request) {
        Medication medication = getEntity(id);

        boolean unitDefiningFieldsChanged = medication.getForm() != request.form()
                || medication.getPackaging() != request.packaging();

        if (unitDefiningFieldsChanged && inventoryItemRepository.existsByMedicationId(id)) {
            log.warn("action=medication_update_rejected medicationId={} reason=unit_defining_fields_changed "
                            + "form={} packaging={}",
                    id, request.form(), request.packaging());
            throw new ConflictException(
                    "Нельзя изменить лекарственную форму или упаковку, пока лекарство есть в аптечке. "
                            + "Сначала удалите его позиции из аптечки.");
        }

        medication.update(
                request.name(),
                request.activeIngredients(),
                request.dosage(),
                request.form(),
                request.packaging()
        );

        Medication saved = medicationRepository.saveAndFlush(medication);
        log.info("action=medication_updated medicationId={} name='{}' form={} packaging={} unit={}",
                saved.getId(), saved.getName(), saved.getForm(), saved.getPackaging(), saved.getStockUnit());

        return medicationMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public MedicationResponse get(UUID id) {
        log.debug("action=medication_get medicationId={}", id);
        return medicationMapper.toResponse(getDetailedEntity(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<MedicationResponse> search(MedicationFilter filter, Pageable pageable) {
        log.debug("action=medication_search search='{}' name='{}' activeIngredient='{}' form={} packaging={} "
                        + "page={} size={}",
                filter.search(), filter.name(), filter.activeIngredient(), filter.form(), filter.packaging(),
                pageable.getPageNumber(), pageable.getPageSize());

        Page<MedicationResponse> page = medicationRepository
                .findAll(MedicationSpecifications.filtered(filter), pageable)
                .map(medicationMapper::toResponse);
        return PageResponseFactory.from(page);
    }

    @Transactional
    public void delete(UUID id, boolean cascade) {
        Medication medication = medicationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Лекарство с id " + id + " не найдено"));

        long inventoryItemCount = inventoryItemRepository.countByMedicationId(id);
        if (inventoryItemCount > 0) {
            if (!cascade) {
                log.warn("action=medication_delete_rejected medicationId={} reason=used_in_inventory "
                        + "inventoryItems={}", id, inventoryItemCount);
                throw new ConflictException(
                        "Лекарство используется в аптечке (" + inventoryItemCount
                                + " поз.). Удалите позиции или повторите запрос с cascade=true.");
            }
            inventoryItemRepository.deleteByMedicationId(id);
        }

        String name = medication.getName();
        medicationRepository.delete(medication);
        medicationRepository.flush();

        log.info("action=medication_deleted medicationId={} name='{}' cascade={} inventoryItemsDeleted={}",
                id, name, cascade, inventoryItemCount);
    }

    private Medication getEntity(UUID id) {
        return medicationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Лекарство с id " + id + " не найдено"));
    }

    private Medication getDetailedEntity(UUID id) {
        return medicationRepository.findDetailedById(id)
                .orElseThrow(() -> new NotFoundException("Лекарство с id " + id + " не найдено"));
    }
}
