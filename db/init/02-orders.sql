-- Boleta: compra de un cliente registrado o invitado (user_id NULL)
CREATE TABLE orders (
    order_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id          BIGINT REFERENCES users (user_id),
    customer_name    VARCHAR(100) NOT NULL,
    customer_email   VARCHAR(150) NOT NULL,
    delivery_address VARCHAR(300) NOT NULL,
    delivery_region  VARCHAR(100) NOT NULL,
    delivery_commune VARCHAR(100) NOT NULL,
    delivery_notes   VARCHAR(500),
    total            NUMERIC(12,2) NOT NULL CHECK (total >= 0),
    status           VARCHAR(15) NOT NULL DEFAULT 'PENDING'
                       CHECK (status IN ('PENDING', 'PAID', 'CANCELLED', 'FAILED')),
    created_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Detalle de boleta (con referencia a la talla comprada + respaldo histórico en product_name)
CREATE TABLE order_items (
    order_item_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id        BIGINT NOT NULL REFERENCES orders (order_id) ON DELETE CASCADE,
    product_id      BIGINT NOT NULL REFERENCES products (product_id),
    product_size_id BIGINT REFERENCES product_sizes (product_size_id) ON DELETE SET NULL,
    product_name    VARCHAR(100) NOT NULL,
    unit_price      NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
    quantity        INTEGER NOT NULL CHECK (quantity > 0),
    UNIQUE (order_id, product_id, product_name)
);

CREATE INDEX idx_orders_user ON orders (user_id);