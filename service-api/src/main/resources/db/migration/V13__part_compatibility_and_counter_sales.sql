ALTER TABLE parts
    ADD COLUMN IF NOT EXISTS compatibility VARCHAR(500);

CREATE TABLE IF NOT EXISTS counter_sales (
    id UUID PRIMARY KEY,
    workshop_id UUID NOT NULL REFERENCES workshops(id) ON DELETE CASCADE,
    sale_number BIGSERIAL,
    customer_name VARCHAR(150),
    payment_method VARCHAR(30) NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL,
    notes VARCHAR(500),
    sold_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sold_by_id UUID REFERENCES users(id),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_counter_sales_workshop_sold
    ON counter_sales (workshop_id, sold_at DESC);

CREATE TABLE IF NOT EXISTS counter_sale_items (
    id UUID PRIMARY KEY,
    counter_sale_id UUID NOT NULL REFERENCES counter_sales(id) ON DELETE CASCADE,
    part_id UUID NOT NULL REFERENCES parts(id),
    part_name VARCHAR(150) NOT NULL,
    part_code VARCHAR(60),
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,
    total_price NUMERIC(12, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_counter_sale_items_sale
    ON counter_sale_items (counter_sale_id);
