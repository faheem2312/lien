CREATE TABLE IF NOT EXISTS stores (
    id         UUID         PRIMARY KEY,
    name       VARCHAR(150) NOT NULL,
    area       VARCHAR(150) NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS products (
    id               UUID         PRIMARY KEY,
    store_id         UUID         NOT NULL REFERENCES stores (id) ON DELETE CASCADE,
    sku              VARCHAR(60)  NOT NULL,
    name             VARCHAR(150) NOT NULL,
    category         VARCHAR(80)  NOT NULL,
    unit_price_minor BIGINT       NOT NULL,
    currency         VARCHAR(3)   NOT NULL DEFAULT 'INR',
    stock_qty        INTEGER      NOT NULL,
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_products_store_sku UNIQUE (store_id, sku),
    CONSTRAINT chk_products_price_positive CHECK (unit_price_minor > 0),
    CONSTRAINT chk_products_stock_non_negative CHECK (stock_qty >= 0)
);

CREATE TABLE IF NOT EXISTS grocery_orders (
    id                          UUID         PRIMARY KEY,
    store_id                    UUID         NOT NULL REFERENCES stores (id),
    customer_account_id         UUID         NOT NULL,
    assigned_partner_account_id UUID,
    idempotency_key             VARCHAR(100) NOT NULL,
    total_minor                 BIGINT       NOT NULL,
    currency                    VARCHAR(3)   NOT NULL DEFAULT 'INR',
    status                      VARCHAR(30)  NOT NULL DEFAULT 'PLACED',
    created_at                  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_grocery_customer_idempotency UNIQUE (customer_account_id, idempotency_key),
    CONSTRAINT chk_grocery_status CHECK (status IN (
        'PLACED', 'CONFIRMED', 'PACKING', 'READY_FOR_PICKUP',
        'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED'
    ))
);

CREATE TABLE IF NOT EXISTS grocery_order_items (
    id               UUID         PRIMARY KEY,
    order_id         UUID         NOT NULL REFERENCES grocery_orders (id) ON DELETE CASCADE,
    product_id       UUID         NOT NULL REFERENCES products (id),
    product_name     VARCHAR(150) NOT NULL,
    quantity         INTEGER      NOT NULL,
    unit_price_minor BIGINT       NOT NULL,
    line_total_minor BIGINT       NOT NULL,

    CONSTRAINT chk_order_item_qty_positive CHECK (quantity > 0)
);

CREATE INDEX IF NOT EXISTS idx_products_store ON products (store_id);
CREATE INDEX IF NOT EXISTS idx_grocery_orders_customer ON grocery_orders (customer_account_id, created_at DESC);