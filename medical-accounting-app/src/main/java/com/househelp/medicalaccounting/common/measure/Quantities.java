package com.househelp.medicalaccounting.common.measure;

import lombok.experimental.UtilityClass;

import java.math.BigDecimal;

@UtilityClass
public class Quantities {

    /**
     * Removes trailing zeros without switching to scientific notation.
     * For example 100.000 becomes 100, and 2.500 becomes 2.5.
     */
    public static BigDecimal normalize(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }

    public static boolean isWhole(BigDecimal value) {
        return value.stripTrailingZeros().scale() <= 0;
    }
}
