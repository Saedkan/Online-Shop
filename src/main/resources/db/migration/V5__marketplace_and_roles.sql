-- Extend shop_order for marketplace lifecycle, ownership, and delivery address
ALTER TABLE shop_order DROP CONSTRAINT IF EXISTS shop_order_status_check;
ALTER TABLE shop_order
    ADD CONSTRAINT shop_order_status_check
    CHECK (status IN ('CATALOG', 'CART', 'PAID', 'SHIPPED', 'DELIVERED', 'RETURNED'));

ALTER TABLE shop_order
    ADD COLUMN IF NOT EXISTS owner_username VARCHAR(64) NOT NULL DEFAULT 'legacy',
    ADD COLUMN IF NOT EXISTS delivery_address VARCHAR(300),
    ADD COLUMN IF NOT EXISTS total_amount NUMERIC(12, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS shipped_by VARCHAR(64),
    ADD COLUMN IF NOT EXISTS delivered_by VARCHAR(64),
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now();

-- Allow USER, CLERK, MANAGER in app_user_role and track creation timestamp on app_user
ALTER TABLE app_user
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now();

ALTER TABLE app_user_role DROP CONSTRAINT IF EXISTS app_user_role_role_check;
ALTER TABLE app_user_role
    ADD CONSTRAINT app_user_role_role_check
    CHECK (role IN ('USER', 'CLERK', 'MANAGER'));

-- Marketplace product catalog
CREATE TABLE IF NOT EXISTS catalog_product (
    id UUID PRIMARY KEY,
    sku VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(48) NOT NULL,
    price NUMERIC(12, 2) NOT NULL CHECK (price > 0),
    description VARCHAR(500) NOT NULL,
    image_url VARCHAR(500) NOT NULL DEFAULT '',
    in_stock BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Order line items linked to catalog_product
CREATE TABLE IF NOT EXISTS shop_order_item (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES shop_order(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES catalog_product(id),
    sku VARCHAR(32) NOT NULL,
    name VARCHAR(100) NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    UNIQUE (order_id, product_id)
);

-- Starter catalog seed (idempotent by sku)
INSERT INTO catalog_product (id, sku, name, category, price, description, image_url, in_stock)
VALUES
    ('11111111-1111-4111-8111-111111111101', 'HW-LAP-14', 'Aura Workstation 14', 'Computing', 1490.00,
     'CNC-milled aluminum chassis, 14-inch matte display, and 18-hour battery life built for focused desk work.',
     '/src/assets/images/product_laptop_pro_1796650013271.jpg', TRUE),
    ('11111111-1111-4111-8111-111111111102', 'HW-KBD-65', 'Tactile 65 Mechanical Keyboard', 'Peripherals', 185.00,
     'Gasket-mounted 65% wireless mechanical keyboard with PBT keycaps and lubricated linear switches.',
     '/src/assets/images/product_mech_keyboard_1796650013682.jpg', TRUE),
    ('11111111-1111-4111-8111-111111111103', 'AU-HDP-01', 'Studio Reference Headphones', 'Audio', 320.00,
     'Closed-back wireless reference headphones with breathable woven earpads and 40-hour playback.',
     '/src/assets/images/product_studio_headphones_1796650013312.jpg', TRUE),
    ('11111111-1111-4111-8111-111111111104', 'LT-LMP-02', 'Cantilever LED Task Lamp', 'Lighting', 210.00,
     'Brushed aluminum architectural desk lamp with stepless warm-to-neutral dimming and high CRI optics.',
     '/src/assets/images/product_desk_lamp_1796650013653.jpg', TRUE),
    ('11111111-1111-4111-8111-111111111105', 'HW-DOC-08', 'Machined USB-C Pro Dock', 'Accessories', 95.00,
     'Precision aluminum 7-in-1 multiport hub supporting 4K 60Hz HDMI, 100W PD pass-through, and SD/microSD.',
     '/src/assets/images/product_usb_hub_1796650013888.jpg', TRUE),
    ('11111111-1111-4111-8111-111111111106', 'DK-MAT-03', 'Merino Felt Desk Pad', 'Accessories', 68.00,
     'Dense 4mm natural wool desk mat with anti-slip cork backing, sized for keyboard and pointer.',
     '', TRUE)
ON CONFLICT (sku) DO NOTHING;
