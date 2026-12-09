-- =====================================================
-- MODANIA BABY PERÚ - esquema + datos iniciales (PostgreSQL)
-- =====================================================

-- 1) Catalogo de tipos de usuario
CREATE TABLE user_types (
    user_type_id  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type_name     VARCHAR(30) NOT NULL UNIQUE
);

-- 2) Usuarios 
CREATE TABLE users (
    user_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name      VARCHAR(100) NOT NULL,
    last_name      VARCHAR(100),
    run            VARCHAR(9) UNIQUE,
    email          VARCHAR(150) NOT NULL UNIQUE,
    password_hash  VARCHAR(255),
    user_type_id   BIGINT NOT NULL REFERENCES user_types (user_type_id),
    account_status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE'
                       CHECK (account_status IN ('ACTIVE', 'INACTIVE')),
    auth_provider  VARCHAR(10) NOT NULL DEFAULT 'LOCAL'
                       CHECK (auth_provider IN ('LOCAL', 'GOOGLE')),
    google_sub     VARCHAR(255) UNIQUE,
    birth_date     DATE,
    address        VARCHAR(300),
    region         VARCHAR(100),
    commune        VARCHAR(100),
    phone          VARCHAR(15),
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3) Categorias
CREATE TABLE categories (
    category_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    category_name  VARCHAR(100) NOT NULL UNIQUE
);

-- 4) Productos (stock = suma total de sus tallas en product_sizes)
CREATE TABLE products (
    product_id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_code   VARCHAR(50) NOT NULL UNIQUE CHECK (char_length(product_code) >= 3),
    product_name   VARCHAR(100) NOT NULL,
    image_url      VARCHAR(500),
    stock          INTEGER NOT NULL DEFAULT 0 CHECK (stock >= 0),
    price          NUMERIC(10,2) NOT NULL CHECK (price >= 0),
    offer_price    NUMERIC(10,2) CHECK (offer_price IS NULL OR offer_price >= 0),
    description    VARCHAR(500),
    category_id    BIGINT NOT NULL REFERENCES categories (category_id),
    critical_stock INTEGER NOT NULL DEFAULT 0 CHECK (critical_stock >= 0),
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
-- 5) Inventario por talla / medida
CREATE TABLE product_sizes (
    product_size_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id      BIGINT NOT NULL REFERENCES products (product_id) ON DELETE CASCADE,
    size_name       VARCHAR(60) NOT NULL,
    stock           INTEGER NOT NULL DEFAULT 0 CHECK (stock >= 0),
    UNIQUE (product_id, size_name)
);

-- =====================================================
-- DATOS INICIALES - MODANIA BABY PERÚ (PRECIOS EN SOLES)
-- =====================================================

INSERT INTO user_types (type_name) VALUES ('ADMIN'), ('SELLER'), ('CUSTOMER');

INSERT INTO categories (category_name) VALUES
    ('Accesorios'),
    ('Bodies'),
    ('Conjuntos'),
    ('Vestidos'),
    ('Zapatos');

WITH raw_products (product_code, product_name, image_url, stock, price, description, sizes_csv, category_name, critical_stock) AS (
    VALUES
    -- ACCESORIOS (1)
    ('ACC-001', 'Accesorio Delicado Bebé', '/products/ACC-001.jpg', 15, 14.90, 'Accesorio suave y delicado diseñado para complementar cualquier tenida de bebé.', 'Talla Única', 'Accesorios', 4),

    -- BODIES (6)
    ('BOD-001', 'Body Algodón Clásico', '/products/BOD-001.jpg', 18, 19.90, 'Body hipoalergénico de algodón ultra suave para el uso diario.', '0-3 Meses, 3-6 Meses, 6-12 Meses', 'Bodies', 4),
    ('BOD-002', 'Body Algodón Clásico', '/products/BOD-002.jpg', 14, 21.90, 'Body cómodo con broches inferiores reforzados para facilitar el cambio.', '0-3 Meses, 3-6 Meses, 6-12 Meses', 'Bodies', 4),
    ('BOD-003', 'Body Algodón Clásico', '/products/BOD-003.jpg', 12, 21.90, 'Body respirable de confección delicada para cuidar la piel del bebé.', '0-3 Meses, 3-6 Meses, 6-12 Meses', 'Bodies', 4),
    ('BOD-004', 'Body Algodón Clásico', '/products/BOD-004.jpg', 16, 22.90, 'Body diseño tierno con terminaciones suaves sin costuras irritantes.', '0-3 Meses, 3-6 Meses, 6-12 Meses', 'Bodies', 4),
    ('BOD-005', 'Body Especial Detalles', '/products/BOD-005.jpg', 10, 24.90, 'Body de edición especial con finos detalles (incluye vistas adicionales).', '0-3 Meses, 3-6 Meses, 6-12 Meses', 'Bodies', 3),
    ('BOD-006', 'Body Algodón Clásico', '/products/BOD-006.jpg', 15, 22.90, 'Body versátil de algodón natural ideal para toda temporada.', '0-3 Meses, 3-6 Meses, 6-12 Meses', 'Bodies', 4),

    -- CONJUNTOS (9)
    ('CON-001', 'Conjunto Bebé Ternura', '/products/CON-001.jpg', 12, 32.90, 'Conjunto completo de algodón suave ideal para regalo o salida.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Conjuntos', 3),
    ('CON-002', 'Conjunto Bebé Ternura', '/products/CON-002.jpg', 10, 34.90, 'Conjunto coordinado cómodo y ligero para los primeros meses.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Conjuntos', 3),
    ('CON-003', 'Conjunto Bebé Ternura', '/products/CON-003.jpg', 14, 34.90, 'Conjunto de dos piezas confeccionado en tela respirable.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Conjuntos', 4),
    ('CON-004', 'Conjunto Bebé Ternura', '/products/CON-004.jpg', 9, 36.90, 'Conjunto elegante y suave diseñado para ocasiones especiales.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Conjuntos', 3),
    ('CON-005', 'Conjunto Bebé Ternura', '/products/CON-005.jpg', 11, 35.90, 'Conjunto infantil con calce cómodo y libertad de movimiento.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Conjuntos', 3),
    ('CON-006', 'Conjunto Bebé Ternura', '/products/CON-006.jpg', 8, 37.90, 'Conjunto delicado con acabados finos para bebé.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Conjuntos', 3),
    ('CON-007', 'Conjunto Especial Gala', '/products/CON-007.jpg', 7, 39.90, 'Conjunto de gala con detalles bordados (incluye vistas adicionales).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Conjuntos', 3),
    ('CON-008', 'Conjunto Bebé Ternura', '/products/CON-008.jpg', 13, 33.90, 'Conjunto suave de uso diario con cintura elástica cómoda.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Conjuntos', 4),
    ('CON-009', 'Conjunto Bebé Ternura', '/products/CON-009.jpg', 10, 36.90, 'Conjunto dulce y abrigado ideal para paseos.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Conjuntos', 3),

    -- VESTIDOS (31)
    ('VES-001', 'Vestido Maxilazo Perlas', '/products/VES-001.jpg', 12, 50.00, 'Vestido pomposo con escote en espalda de perlas y maxilazo trasero.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-002', 'Vestido Pañalero Blanco', '/products/VES-002.jpg', 15, 35.00, 'Vestido pañalero blanco con delicado escote en la espalda. Talla 3-6M.', '3-6 Meses', 'Vestidos', 4),
    ('VES-003', 'Vestido Blanco Manga Corta', '/products/VES-003.jpg', 10, 35.00, 'Vestido blanco de algodón suave manga corta (no incluye accesorios).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-004', 'Vestido Princesa Encaje', '/products/VES-004.jpg', 9, 42.90, 'Vestido infantil con detalles de encaje suave y forro de algodón.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-005', 'Vestido Dulce Ceremonia', '/products/VES-005.jpg', 11, 38.90, 'Vestido liviano ideal para celebraciones y sesiones de fotos.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-006', 'Vestido Gala Bordado', '/products/VES-006.jpg', 8, 45.90, 'Vestido de fiesta con falda vaporosa (incluye vistas adicionales).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-007', 'Vestido Clásico Tul', '/products/VES-007.jpg', 14, 39.90, 'Vestido con capas de tul suave que no pican ni irritan la piel.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 4),
    ('VES-008', 'Vestido Ternura Pastel', '/products/VES-008.jpg', 12, 36.90, 'Vestido en tonos suaves con cierre trasero cómodo.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-009', 'Vestido Primaveral', '/products/VES-009.jpg', 16, 32.90, 'Vestido fresco y ligero confeccionado para máxima comodidad.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 4),
    ('VES-010', 'Vestido Delicado Lazo', '/products/VES-010.jpg', 10, 41.90, 'Vestido con lazo decorativo y caída elegante.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-011', 'Vestido Bautizo y Fiesta', '/products/VES-011.jpg', 7, 48.90, 'Vestido de ceremonia con acabados artesanales.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-012', 'Vestido Colección Premium', '/products/VES-012.jpg', 6, 52.90, 'Vestido de alta costura infantil con múltiples detalles (3 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 2),
    ('VES-013', 'Vestido Colección Premium', '/products/VES-013.jpg', 8, 49.90, 'Vestido pomposo con bordados finos y forro interior suave (3 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-014', 'Vestido Encanto Bebé', '/products/VES-014.jpg', 13, 37.90, 'Vestido cómodo de corte clásico para toda ocasión.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 4),
    ('VES-015', 'Vestido Especial Detalles', '/products/VES-015.jpg', 9, 44.90, 'Vestido con aplicaciones delicadas en el pecho (2 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-016', 'Vestido Colección Premium', '/products/VES-016.jpg', 7, 51.90, 'Vestido de gala con falda amplia y terminaciones de lujo (3 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-017', 'Vestido Edición Limitada', '/products/VES-017.jpg', 5, 54.90, 'Diseño exclusivo Modania Baby con detalles únicos (4 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 2),
    ('VES-018', 'Vestido Suave Algodón', '/products/VES-018.jpg', 15, 34.90, 'Vestido respirable ideal para días cálidos y paseos.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 4),
    ('VES-019', 'Vestido Fantasía', '/products/VES-019.jpg', 10, 43.90, 'Vestido con diseño encantador y falda con volumen.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-020', 'Vestido Gala Especial', '/products/VES-020.jpg', 8, 46.90, 'Vestido elegante con detalles en la cintura (2 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-021', 'Vestido Dulzura', '/products/VES-021.jpg', 12, 38.90, 'Vestido tierno confeccionado con materiales hipoalergénicos.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-022', 'Vestido Ceremonia', '/products/VES-022.jpg', 9, 45.90, 'Vestido ideal para cumpleaños, bautizos y eventos familiares.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-023', 'Vestido Clásico', '/products/VES-023.jpg', 14, 36.90, 'Vestido cómodo y fácil de poner con botones suaves.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 4),
    ('VES-024', 'Vestido Colección Premium', '/products/VES-024.jpg', 7, 49.90, 'Vestido de fiesta con acabado sedoso y forro de algodón (3 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-025', 'Vestido Jardín', '/products/VES-025.jpg', 11, 39.90, 'Vestido ligero con detalles románticos.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-026', 'Vestido Estrellita', '/products/VES-026.jpg', 10, 41.90, 'Vestido suave con caída fluida y lazo.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-027', 'Vestido Primavera', '/products/VES-027.jpg', 13, 35.90, 'Vestido fresco para bebé con costuras delicadas.', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 4),
    ('VES-028', 'Vestido Gala Especial', '/products/VES-028.jpg', 8, 47.90, 'Vestido de celebración con detalles en espalda (2 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-029', 'Vestido Edición Limitada', '/products/VES-029.jpg', 6, 53.90, 'Vestido de ceremonia con bordados artesanales (4 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 2),
    ('VES-030', 'Vestido Gala Especial', '/products/VES-030.jpg', 9, 46.90, 'Vestido elegante de corte princesa (2 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),
    ('VES-031', 'Vestido Colección Premium', '/products/VES-031.jpg', 7, 50.90, 'Vestido pomposo de fiesta con forro suave (3 vistas disponibles).', '3-6 Meses, 6-12 Meses, 12-18 Meses', 'Vestidos', 3),

    -- ZAPATOS (7)
    ('ZAP-001', 'Zapatos Dorados Corazón 11cm', '/products/ZAP-001.jpg', 18, 25.90, 'Calzado blando de 11 cm con lazo dorado, ideal para bebés de 0-6 meses.', '11 cm', 'Zapatos', 5),
    ('ZAP-002', 'Zapatos Blancos Bordado Corazón', '/products/ZAP-002.jpg', 2, 25.90, 'Talla 1 (11 cm) con bordado de corazón, ideal para bebés de 0-6 meses.', '11 cm', 'Zapatos', 4),
    ('ZAP-003', 'Zapatos Color Vino Lazo 12cm', '/products/ZAP-003.jpg', 9, 29.90, 'Zapatos clásicos color vino de 12 cm con correa y lazo, talla 6-11 meses (2 vistas).', '12 cm', 'Zapatos', 3),
    ('ZAP-004', 'Zapatos Infantiles Suaves', '/products/ZAP-004.jpg', 14, 24.90, 'Calzado ligero y flexible pensado para los primeros meses.', '11 cm, 12 cm, 13 cm', 'Zapatos', 4),
    ('ZAP-005', 'Zapatos Ceremonia Bebé', '/products/ZAP-005.jpg', 11, 27.90, 'Zapatitos elegantes con suela blanda antideslizante.', '11 cm, 12 cm, 13 cm', 'Zapatos', 3),
    ('ZAP-006', 'Zapatos Especiales Lazo', '/products/ZAP-006.jpg', 8, 28.90, 'Zapatitos con acabado brillante y correa segura (2 vistas disponibles).', '11 cm, 12 cm, 13 cm', 'Zapatos', 3),
    ('ZAP-007', 'Zapatos Clásicos Bebé', '/products/ZAP-007.jpg', 12, 26.90, 'Calzado cómodo que se adapta suavemente al pie del bebé.', '11 cm, 12 cm, 13 cm', 'Zapatos', 4)
),
inserted_products AS (
    INSERT INTO products (product_code, product_name, image_url, stock, price, description, category_id, critical_stock)
    SELECT r.product_code, r.product_name, r.image_url, r.stock, r.price, r.description, c.category_id, r.critical_stock
    FROM raw_products r
    JOIN categories c ON c.category_name = r.category_name
    RETURNING product_id, product_code, stock
),
expanded_sizes AS (
    SELECT
        ip.product_id,
        ip.stock AS total_stock,
        trim(s.size_name) AS size_name,
        s.ord::int AS ord,
        count(*) OVER (PARTITION BY ip.product_id) AS size_count
    FROM inserted_products ip
    JOIN raw_products r ON r.product_code = ip.product_code
    CROSS JOIN LATERAL unnest(string_to_array(r.sizes_csv, ',')) WITH ORDINALITY AS s(size_name, ord)
)
INSERT INTO product_sizes (product_id, size_name, stock)
SELECT
    product_id,
    size_name,
    (total_stock / size_count) + CASE WHEN ord <= (total_stock % size_count) THEN 1 ELSE 0 END AS stock
FROM expanded_sizes;