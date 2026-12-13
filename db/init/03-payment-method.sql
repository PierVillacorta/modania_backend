-- Método de pago de la boleta (hoy solo Mercado Pago).
-- Es idempotente: también se puede ejecutar a mano sobre una base ya creada.
ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS payment_method VARCHAR(20) NOT NULL DEFAULT 'MERCADOPAGO';

ALTER TABLE orders ALTER COLUMN payment_method SET DEFAULT 'MERCADOPAGO';
ALTER TABLE orders DROP CONSTRAINT IF EXISTS orders_payment_method_check;