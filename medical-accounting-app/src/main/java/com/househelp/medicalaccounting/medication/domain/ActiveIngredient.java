package com.househelp.medicalaccounting.medication.domain;

import com.househelp.medicalaccounting.common.text.TextNormalizer;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;

@Embeddable
public class ActiveIngredient {

    @Column(name = "ingredient", nullable = false, length = 200)
    private String name;

    @Column(name = "normalized_ingredient", nullable = false, length = 200)
    private String normalizedName;

    protected ActiveIngredient() {
    }

    private ActiveIngredient(String name, String normalizedName) {
        this.name = name;
        this.normalizedName = normalizedName;
    }

    public static ActiveIngredient of(String rawName) {
        String displayName = TextNormalizer.collapseWhitespace(rawName);
        return new ActiveIngredient(displayName, TextNormalizer.normalizeForSearch(displayName));
    }

    public String getName() {
        return name;
    }

    public String getNormalizedName() {
        return normalizedName;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ActiveIngredient that)) {
            return false;
        }
        return Objects.equals(normalizedName, that.normalizedName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(normalizedName);
    }
}
