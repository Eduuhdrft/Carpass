-- ---------------------------------------------------------------------------
-- Custos fixos mensais e abonos por competencia
-- ---------------------------------------------------------------------------
CREATE TABLE fixed_expenses
(
    id            uuid          NOT NULL,
    workshop_id   uuid          NOT NULL,
    description   varchar(180)  NOT NULL,
    amount        numeric(12,2) NOT NULL,
    due_day       smallint      NOT NULL,
    category_id   uuid          NOT NULL,
    notes         varchar(1000),
    active        boolean       NOT NULL DEFAULT true,
    created_by_id uuid,
    created_at    timestamp     NOT NULL,
    updated_at    timestamp,
    CONSTRAINT pk_fixed_expenses PRIMARY KEY (id),
    CONSTRAINT fk_fixed_expenses_workshop FOREIGN KEY (workshop_id) REFERENCES workshops (id),
    CONSTRAINT fk_fixed_expenses_category FOREIGN KEY (category_id) REFERENCES expense_categories (id),
    CONSTRAINT fk_fixed_expenses_created_by FOREIGN KEY (created_by_id) REFERENCES users (id),
    CONSTRAINT ck_fixed_expenses_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_fixed_expenses_due_day CHECK (due_day BETWEEN 1 AND 31)
);

CREATE INDEX idx_fixed_expenses_workshop ON fixed_expenses (workshop_id);
CREATE INDEX idx_fixed_expenses_workshop_active ON fixed_expenses (workshop_id, active);

CREATE TABLE fixed_expense_waivers
(
    id               uuid         NOT NULL,
    workshop_id      uuid         NOT NULL,
    fixed_expense_id uuid         NOT NULL,
    competence_month varchar(7)   NOT NULL,
    reason           varchar(300),
    created_by_id    uuid,
    created_at       timestamp    NOT NULL,
    updated_at       timestamp,
    CONSTRAINT pk_fixed_expense_waivers PRIMARY KEY (id),
    CONSTRAINT fk_fixed_waivers_workshop FOREIGN KEY (workshop_id) REFERENCES workshops (id),
    CONSTRAINT fk_fixed_waivers_fixed FOREIGN KEY (fixed_expense_id) REFERENCES fixed_expenses (id) ON DELETE CASCADE,
    CONSTRAINT fk_fixed_waivers_created_by FOREIGN KEY (created_by_id) REFERENCES users (id),
    CONSTRAINT uk_fixed_expense_waivers UNIQUE (fixed_expense_id, competence_month)
);

CREATE INDEX idx_fixed_waivers_workshop_month ON fixed_expense_waivers (workshop_id, competence_month);

ALTER TABLE expenses
    ADD COLUMN fixed_expense_id uuid,
    ADD COLUMN competence_month varchar(7),
    ADD CONSTRAINT fk_expenses_fixed_expense FOREIGN KEY (fixed_expense_id) REFERENCES fixed_expenses (id) ON DELETE SET NULL;

CREATE UNIQUE INDEX uk_expenses_fixed_month
    ON expenses (fixed_expense_id, competence_month)
    WHERE fixed_expense_id IS NOT NULL;

CREATE INDEX idx_expenses_workshop_fixed_month
    ON expenses (workshop_id, competence_month)
    WHERE fixed_expense_id IS NOT NULL;
