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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class MedicationService {

    private static final Logger log = LoggerFactory.getLogger(MedicationService.class);

    private final MedicationRepository medicationRepository;
    private final InventoryItemRepository inventoryItemRepository;

    public MedicationService(MedicationRepository medicationRepository,
                             InventoryItemRepository inventoryItemRepository) {
        this.medicationRepository = medicationRepository;
        this.inventoryItemRepository = inventoryItemRepository;
    }

    @Transactional
    public MedicationResponse create(MedicationRequest request) {
        Medication medication = Medication.create(
                request.name(),
                request.activeIngredients(),
                request.dosage(),
                request.form(),
                request.packaging()
        );

        Medication saved = medicationRepository.saveAndFlush(medication);
        log.info("action=medication_created medicationId={} name='{}' form={} packaging={} unit={}",
                saved.getId(), saved.getName(), saved.getForm(), saved.getPackaging(), saved.getStockUnit());

        return MedicationMapper.toResponse(saved);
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

        return MedicationMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public MedicationResponse get(UUID id) {
        log.debug("action=medication_get medicationId={}", id);
        return MedicationMapper.toResponse(getDetailedEntity(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<MedicationResponse> search(MedicationFilter filter, Pageable pageable) {
        log.debug("action=medication_search search='{}' name='{}' activeIngredient='{}' form={} packaging={} "
                        + "page={} size={}",
                filter.search(), filter.name(), filter.activeIngredient(), filter.form(), filter.packaging(),
                pageable.getPageNumber(), pageable.getPageSize());

        Page<MedicationResponse> page = medicationRepository
                .findAll(MedicationSpecifications.filtered(filter), pageable)
                .map(MedicationMapper::toResponse);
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
