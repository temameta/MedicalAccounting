package com.househelp.medicalaccounting.medication.domain;

import com.househelp.medicalaccounting.common.text.TextNormalizer;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EqualsAndHashCode(of = "normalizedName")
public class ActiveIngredient {

    @Column(name = "ingredient", nullable = false, length = 200)
    private String name;

    @Column(name = "normalized_ingredient", nullable = false, length = 200)
    private String normalizedName;

    private ActiveIngredient(String name, String normalizedName) {
        this.name = name;
        this.normalizedName = normalizedName;
    }

    public static ActiveIngredient of(String rawName) {
        String displayName = TextNormalizer.collapseWhitespace(rawName);
        return new ActiveIngredient(displayName, TextNormalizer.normalizeForSearch(displayName));
    }
}
