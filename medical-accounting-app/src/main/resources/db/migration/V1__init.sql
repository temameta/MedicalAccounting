CREATE TABLE medications
(
    id              UUID PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    name_normalized VARCHAR(200) NOT NULL,
    dosage          VARCHAR(100) NOT NULL,
    form            VARCHAR(32)  NOT NULL,
    packaging       VARCHAR(32)  NOT NULL,
    stock_unit      VARCHAR(32)  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL,
    version         BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX idx_medications_name_normalized ON medications (name_normalized);
CREATE INDEX idx_medications_form ON medications (form);
CREATE INDEX idx_medications_packaging ON medications (packaging);

CREATE TABLE medication_active_ingredients
(
    medication_id         UUID         NOT NULL REFERENCES medications (id) ON DELETE CASCADE,
    ingredient_order      INTEGER      NOT NULL,
    ingredient            VARCHAR(200) NOT NULL,
    normalized_ingredient VARCHAR(200) NOT NULL,
    PRIMARY KEY (medication_id, ingredient_order)
);

CREATE INDEX idx_active_ingredients_normalized ON medication_active_ingredients (normalized_ingredient);

CREATE TABLE inventory_items
(
    id            UUID PRIMARY KEY,
    medication_id UUID           NOT NULL REFERENCES medications (id) ON DELETE RESTRICT,
    quantity      NUMERIC(12, 3) NOT NULL,
    created_at    TIMESTAMPTZ    NOT NULL,
    updated_at    TIMESTAMPTZ    NOT NULL,
    version       BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT chk_inventory_quantity_non_negative CHECK (quantity >= 0)
);

CREATE INDEX idx_inventory_medication_id ON inventory_items (medication_id);
CREATE INDEX idx_inventory_quantity ON inventory_items (quantity);
