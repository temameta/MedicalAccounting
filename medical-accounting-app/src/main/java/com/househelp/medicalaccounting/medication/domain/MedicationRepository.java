package com.househelp.medicalaccounting.medication.domain;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface MedicationRepository extends JpaRepository<Medication, UUID>, JpaSpecificationExecutor<Medication> {

    @EntityGraph(attributePaths = "activeIngredients")
    @Query("select m from Medication m where m.id = :id")
    Optional<Medication> findDetailedById(@Param("id") UUID id);
}
