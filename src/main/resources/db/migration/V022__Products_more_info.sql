ALTER TABLE products ADD (
    ean_gtin VARCHAR(14) NULL,
    description TEXT NULL,
    weigth DECIMAL(10,3) NULL,
    package_length_mm INT UNSIGNED NULL DEFAULT NULL,
    package_width_mm INT UNSIGNED NULL DEFAULT NULL,
    package_height_mm INT UNSIGNED NULL DEFAULT NULL,
    pricing_mode ENUM('MARGIN_PERCENT','FIXED_PROFIT') NULL,
    target_margin_percent DECIMAL(5,2) NULL,
    target_profit_amount DECIMAL(10,2) NULL,
    min_price DECIMAL(10,2) NULL,
    max_price DECIMAL(10,2) NULL,
    auto_pricing BOOLEAN NOT NULL DEFAULT FALSE,
    pricing_update_at DATETIME NULL
);

