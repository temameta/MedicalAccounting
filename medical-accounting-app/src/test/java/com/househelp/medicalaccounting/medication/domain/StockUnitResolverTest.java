package com.househelp.medicalaccounting.medication.domain;

import com.househelp.medicalaccounting.api.medication.MedicationForm;
import com.househelp.medicalaccounting.api.medication.Packaging;
import com.househelp.medicalaccounting.api.medication.StockUnit;
import com.househelp.medicalaccounting.common.error.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StockUnitResolverTest {

    @Test
    void derivesUnitFromFormAndPackaging() {
        assertThat(StockUnitResolver.resolve(MedicationForm.POWDER, Packaging.SACHET)).isEqualTo(StockUnit.SACHET);
        assertThat(StockUnitResolver.resolve(MedicationForm.POWDER, Packaging.JAR)).isEqualTo(StockUnit.GRAM);
        assertThat(StockUnitResolver.resolve(MedicationForm.POWDER, Packaging.BOTTLE)).isEqualTo(StockUnit.GRAM);
        assertThat(StockUnitResolver.resolve(MedicationForm.LIQUID, Packaging.BOTTLE)).isEqualTo(StockUnit.MILLILITER);
        assertThat(StockUnitResolver.resolve(MedicationForm.SYRUP, Packaging.BOTTLE)).isEqualTo(StockUnit.MILLILITER);
        assertThat(StockUnitResolver.resolve(MedicationForm.TABLET, Packaging.BLISTER)).isEqualTo(StockUnit.TABLET);
        assertThat(StockUnitResolver.resolve(MedicationForm.CAPSULE, Packaging.JAR)).isEqualTo(StockUnit.CAPSULE);
        assertThat(StockUnitResolver.resolve(MedicationForm.OINTMENT, Packaging.TUBE)).isEqualTo(StockUnit.GRAM);
        assertThat(StockUnitResolver.resolve(MedicationForm.SUPPOSITORY, Packaging.BLISTER)).isEqualTo(StockUnit.PIECE);
    }

    @Test
    void rejectsPackagingThatDoesNotMatchForm() {
        assertThatThrownBy(() -> StockUnitResolver.resolve(MedicationForm.POWDER, Packaging.BLISTER))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("несовместима");

        assertThatThrownBy(() -> StockUnitResolver.resolve(MedicationForm.SUPPOSITORY, Packaging.TUBE))
                .isInstanceOf(BadRequestException.class);
    }
}
