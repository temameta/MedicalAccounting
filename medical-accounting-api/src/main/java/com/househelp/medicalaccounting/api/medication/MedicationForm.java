package com.househelp.medicalaccounting.api.medication;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Dosage form. Each form explicitly lists the packaging variants that make sense for it,
 * so "powder in a jar" and "powder in sachets" are different, unambiguous combinations.
 */
public enum MedicationForm {

    TABLET("таблетки", EnumSet.of(
            Packaging.BLISTER, Packaging.JAR, Packaging.BOTTLE, Packaging.PACKAGE)),
    CAPSULE("капсулы", EnumSet.of(
            Packaging.BLISTER, Packaging.JAR, Packaging.BOTTLE, Packaging.PACKAGE)),
    POWDER("порошок", EnumSet.of(
            Packaging.JAR, Packaging.SACHET, Packaging.BOTTLE)),
    LIQUID("жидкость", EnumSet.of(
            Packaging.BOTTLE, Packaging.AMPOULE, Packaging.VIAL, Packaging.SACHET, Packaging.DROPPER_BOTTLE)),
    SYRUP("сироп", EnumSet.of(
            Packaging.BOTTLE, Packaging.VIAL)),
    SUSPENSION("суспензия", EnumSet.of(
            Packaging.BOTTLE, Packaging.VIAL, Packaging.AMPOULE)),
    SOLUTION("раствор", EnumSet.of(
            Packaging.BOTTLE, Packaging.AMPOULE, Packaging.VIAL, Packaging.DROPPER_BOTTLE, Packaging.SACHET)),
    DROPS("капли", EnumSet.of(
            Packaging.DROPPER_BOTTLE, Packaging.VIAL, Packaging.AMPOULE)),
    SPRAY("спрей", EnumSet.of(
            Packaging.SPRAY_BOTTLE, Packaging.BOTTLE)),
    OINTMENT("мазь", EnumSet.of(
            Packaging.TUBE, Packaging.JAR)),
    CREAM("крем", EnumSet.of(
            Packaging.TUBE, Packaging.JAR)),
    GEL("гель", EnumSet.of(
            Packaging.TUBE, Packaging.JAR)),
    SUPPOSITORY("суппозитории", EnumSet.of(
            Packaging.BLISTER, Packaging.PACKAGE));

    private final String displayName;
    private final Set<Packaging> supportedPackaging;

    MedicationForm(String displayName, Set<Packaging> supportedPackaging) {
        this.displayName = displayName;
        this.supportedPackaging = Collections.unmodifiableSet(supportedPackaging);
    }

    public String getDisplayName() {
        return displayName;
    }

    public Set<Packaging> getSupportedPackaging() {
        return supportedPackaging;
    }

    public boolean supports(Packaging packaging) {
        return supportedPackaging.contains(packaging);
    }
}
