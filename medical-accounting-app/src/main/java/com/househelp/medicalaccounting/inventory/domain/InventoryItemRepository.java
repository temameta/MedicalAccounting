package com.househelp.medicalaccounting.inventory.domain;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface InventoryItemRepository
        extends JpaRepository<InventoryItem, UUID>, JpaSpecificationExecutor<InventoryItem> {

    boolean existsByMedicationId(UUID medicationId);

    long countByMedicationId(UUID medicationId);

    @EntityGraph(attributePaths = {"medication", "medication.activeIngredients"})
    @Query("select i from InventoryItem i where i.id = :id")
    Optional<InventoryItem> findDetailedById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "medication")
    @Query("select i from InventoryItem i where i.id = :id")
    Optional<InventoryItem> findByIdForUpdate(@Param("id") UUID id);

    @Modifying
    @Query("delete from InventoryItem i where i.medication.id = :medicationId")
    int deleteByMedicationId(@Param("medicationId") UUID medicationId);
}
