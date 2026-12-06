package com.househelp.medicalaccounting.api.medication;

/**
 * The physical package the medication is stored in. Together with {@link MedicationForm}
 * this defines exactly what kind of item is kept in the cabinet, for example
 * {@code POWDER + SACHET} or {@code POWDER + JAR}.
 */
public enum Packaging {

    JAR("баночка"),
    SACHET("пакетик"),
    BOTTLE("флакон"),
    BLISTER("блистер"),
    TUBE("туба"),
    AMPOULE("ампула"),
    VIAL("флакон для инъекций"),
    DROPPER_BOTTLE("флакон-капельница"),
    SPRAY_BOTTLE("флакон со спрей-насадкой"),
    PACKAGE("упаковка");

    private final String displayName;

    Packaging(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
