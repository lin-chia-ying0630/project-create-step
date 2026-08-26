ALTER TABLE customer.customer_address
  ADD COLUMN address_region_code VARCHAR(20) NOT NULL DEFAULT 'TAIWAN' COMMENT '地址地區代碼' AFTER address_type_code;
