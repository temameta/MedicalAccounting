package com.househelp.medicalaccounting.medication.service;

import com.househelp.medicalaccounting.common.text.TextNormalizer;
import com.househelp.medicalaccounting.medication.domain.ActiveIngredient;
import com.househelp.medicalaccounting.medication.domain.Medication;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class MedicationSpecifications {

    private static final char LIKE_ESCAPE = '\\';

    private MedicationSpecifications() {
    }

    public static Specification<Medication> filtered(MedicationFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (TextNormalizer.hasText(filter.search())) {
                predicates.add(root.get("id").in(idsMatchingSearch(query, cb, filter.search())));
            }

            if (TextNormalizer.hasText(filter.name())) {
                predicates.add(cb.like(
                        root.get("nameNormalized"),
                        TextNormalizer.likePattern(filter.name()),
                        LIKE_ESCAPE));
            }

            if (TextNormalizer.hasText(filter.activeIngredient())) {
                predicates.add(root.get("id").in(idsWithIngredient(query, cb, filter.activeIngredient())));
            }

            if (filter.form() != null) {
                predicates.add(cb.equal(root.get("form"), filter.form()));
            }

            if (filter.packaging() != null) {
                predicates.add(cb.equal(root.get("packaging"), filter.packaging()));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Subquery<UUID> idsMatchingSearch(CriteriaQuery<?> query,
                                                    CriteriaBuilder cb,
                                                    String searchTerm) {
        String pattern = TextNormalizer.likePattern(searchTerm);

        Subquery<UUID> subquery = query.subquery(UUID.class);
        Root<Medication> medication = subquery.from(Medication.class);
        Join<Medication, ActiveIngredient> ingredient =
                medication.join("activeIngredients", JoinType.LEFT);

        subquery.select(medication.get("id"))
                .where(cb.or(
                        cb.like(medication.get("nameNormalized"), pattern, LIKE_ESCAPE),
                        cb.like(ingredient.get("normalizedName"), pattern, LIKE_ESCAPE)));

        return subquery;
    }

    private static Subquery<UUID> idsWithIngredient(CriteriaQuery<?> query,
                                                    CriteriaBuilder cb,
                                                    String ingredientName) {
        Subquery<UUID> subquery = query.subquery(UUID.class);
        Root<Medication> medication = subquery.from(Medication.class);
        Join<Medication, ActiveIngredient> ingredient = medication.join("activeIngredients");

        subquery.select(medication.get("id"))
                .where(cb.like(
                        ingredient.get("normalizedName"),
                        TextNormalizer.likePattern(ingredientName),
                        LIKE_ESCAPE));

        return subquery;
    }
}
