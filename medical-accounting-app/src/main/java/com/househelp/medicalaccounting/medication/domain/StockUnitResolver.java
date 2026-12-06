package com.househelp.medicalaccounting.medication.domain;

import com.househelp.medicalaccounting.api.medication.MedicationForm;
import com.househelp.medicalaccounting.api.medication.Packaging;
import com.househelp.medicalaccounting.api.medication.StockUnit;
import com.househelp.medicalaccounting.common.error.BadRequestException;
import lombok.experimental.UtilityClass;

import java.util.stream.Collectors;

/**
 * Application-side rule that derives the tracked stock unit from the API contract's
 * dosage form and packaging combination.
 */
@UtilityClass
public class StockUnitResolver {

    public static StockUnit resolve(MedicationForm form, Packaging packaging) {
        if (!form.supports(packaging)) {
            String allowed = form.getSupportedPackaging().stream()
                    .map(Enum::name)
                    .collect(Collectors.joining(", "));
            throw new BadRequestException(
                    "Упаковка " + packaging.name() + " несовместима с формой " + form.name()
                            + ". Допустимые упаковки: " + allowed);
        }

        return switch (form) {
            case TABLET -> StockUnit.TABLET;
            case CAPSULE -> StockUnit.CAPSULE;
            case SUPPOSITORY -> StockUnit.PIECE;
            case POWDER -> packaging == Packaging.SACHET ? StockUnit.SACHET : StockUnit.GRAM;
            case LIQUID, SYRUP, SUSPENSION, SOLUTION, DROPS, SPRAY -> StockUnit.MILLILITER;
            case OINTMENT, CREAM, GEL -> StockUnit.GRAM;
        };
    }
}
