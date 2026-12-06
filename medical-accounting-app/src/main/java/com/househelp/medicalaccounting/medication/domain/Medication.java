package com.househelp.medicalaccounting.medication.domain;

import com.househelp.medicalaccounting.api.medication.MedicationForm;
import com.househelp.medicalaccounting.api.medication.Packaging;
import com.househelp.medicalaccounting.api.medication.StockUnit;
import com.househelp.medicalaccounting.common.text.TextNormalizer;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "medications")
public class Medication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "name_normalized", nullable = false, length = 200)
    private String nameNormalized;

    @ElementCollection
    @CollectionTable(
            name = "medication_active_ingredients",
            joinColumns = @JoinColumn(name = "medication_id")
    )
    @OrderColumn(name = "ingredient_order")
    @BatchSize(size = 50)
    private List<ActiveIngredient> activeIngredients = new ArrayList<>();

    @Column(name = "dosage", nullable = false, length = 100)
    private String dosage;

    @Enumerated(EnumType.STRING)
    @Column(name = "form", nullable = false, length = 32)
    private MedicationForm form;

    @Enumerated(EnumType.STRING)
    @Column(name = "packaging", nullable = false, length = 32)
    private Packaging packaging;

    @Enumerated(EnumType.STRING)
    @Column(name = "stock_unit", nullable = false, length = 32)
    private StockUnit stockUnit;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected Medication() {
    }

    public static Medication create(String name,
                                    List<String> activeIngredients,
                                    String dosage,
                                    MedicationForm form,
                                    Packaging packaging) {
        Medication medication = new Medication();
        medication.apply(name, activeIngredients, dosage, form, packaging);
        return medication;
    }

    public void update(String name,
                       List<String> activeIngredients,
                       String dosage,
                       MedicationForm form,
                       Packaging packaging) {
        apply(name, activeIngredients, dosage, form, packaging);
    }

    private void apply(String name,
                       List<String> activeIngredients,
                       String dosage,
                       MedicationForm form,
                       Packaging packaging) {
        this.name = TextNormalizer.collapseWhitespace(name);
        this.nameNormalized = TextNormalizer.normalizeForSearch(name);
        this.activeIngredients = normalizeIngredients(activeIngredients);
        this.dosage = TextNormalizer.collapseWhitespace(dosage);
        this.form = form;
        this.packaging = packaging;
        this.stockUnit = StockUnitResolver.resolve(form, packaging);
    }

    private List<ActiveIngredient> normalizeIngredients(List<String> rawIngredients) {
        Map<String, ActiveIngredient> unique = new LinkedHashMap<>();
        for (String rawIngredient : rawIngredients) {
            ActiveIngredient ingredient = ActiveIngredient.of(rawIngredient);
            unique.putIfAbsent(ingredient.getNormalizedName(), ingredient);
        }
        return new ArrayList<>(unique.values());
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getNameNormalized() {
        return nameNormalized;
    }

    public List<ActiveIngredient> getActiveIngredients() {
        return activeIngredients;
    }

    public String getDosage() {
        return dosage;
    }

    public MedicationForm getForm() {
        return form;
    }

    public Packaging getPackaging() {
        return packaging;
    }

    public StockUnit getStockUnit() {
        return stockUnit;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public long getVersion() {
        return version;
    }
}
