MERGE INTO categories (id, name, description) KEY(id) VALUES
(1, 'Electronics', 'Devices, cables and accessories'),
(2, 'Office Supplies', 'Paper, pens and stationery');

ALTER TABLE categories ALTER COLUMN id RESTART WITH 3;

MERGE INTO products (id, category_id, sku, name, quantity_on_hand, reorder_level, unit_price, active) KEY(id) VALUES
(1, 1, 'USB-C-1M', 'USB-C Cable 1m', 120, 25, 7.99, TRUE),
(2, 1, 'KB-MECH-01', 'Mechanical Keyboard', 4, 5, 89.5, TRUE),
(3, 2, 'PAPER-A4', 'A4 Copy Paper (500 sheets)', 60, 20, 5.25, TRUE);

ALTER TABLE products ALTER COLUMN id RESTART WITH 4;

MERGE INTO stock_movements (id, product_id, movement_type, quantity, note, created_at) KEY(id) VALUES
(1, 1, 'IN', 150, 'Initial purchase order', CURRENT_TIMESTAMP),
(2, 1, 'OUT', 30, 'Shipped to customer #1001', CURRENT_TIMESTAMP),
(3, 2, 'OUT', 6, 'Holiday sale', CURRENT_TIMESTAMP);

ALTER TABLE stock_movements ALTER COLUMN id RESTART WITH 4;
