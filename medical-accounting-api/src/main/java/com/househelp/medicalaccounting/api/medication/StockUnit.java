package com.househelp.medicalaccounting.api.medication;

/**
 * Unit in which the remaining amount of a medication is tracked.
 * <p>
 * The unit is always derived from the dosage form and packaging:
 * <ul>
 *     <li>powder in a jar/bottle — grams;</li>
 *     <li>powder in sachets — number of sachets;</li>
 *     <li>any liquid form — milliliters;</li>
 *     <li>tablets/capsules — number of tablets/capsules;</li>
 *     <li>ointments/creams/gels — grams;</li>
 *     <li>suppositories — pieces.</li>
 * </ul>
 */
public enum StockUnit {

    TABLET("таблетка", true),
    CAPSULE("капсула", true),
    SACHET("пакетик", true),
    MILLILITER("мл", false),
    GRAM("г", false),
    PIECE("шт.", true);

    private final String displayName;
    private final boolean discrete;

    StockUnit(String displayName, boolean discrete) {
        this.displayName = displayName;
        this.discrete = discrete;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Discrete units are counted in whole items (tablets, sachets, pieces).
     * Milliliters and grams may have up to three decimal places.
     */
    public boolean isDiscrete() {
        return discrete;
    }
}
