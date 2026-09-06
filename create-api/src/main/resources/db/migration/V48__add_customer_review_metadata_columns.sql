-- 正規化聯絡與地址資料維持單一儲存欄位；虛擬欄位只提供可辨識的資料庫繁中 metadata。
ALTER TABLE customer.customer_contact
  ADD COLUMN registered_phone_ciphertext VARBINARY(1024)
    GENERATED ALWAYS AS (
      CASE WHEN contact_type_code = 'REGISTERED_PHONE' THEN contact_value_ciphertext ELSE NULL END
    ) VIRTUAL COMMENT '戶籍電話',
  ADD COLUMN contact_phone_ciphertext VARBINARY(1024)
    GENERATED ALWAYS AS (
      CASE WHEN contact_type_code = 'CONTACT_PHONE' THEN contact_value_ciphertext ELSE NULL END
    ) VIRTUAL COMMENT '通訊電話',
  ADD COLUMN company_phone_ciphertext VARBINARY(1024)
    GENERATED ALWAYS AS (
      CASE WHEN contact_type_code = 'COMPANY_PHONE' THEN contact_value_ciphertext ELSE NULL END
    ) VIRTUAL COMMENT '公司電話',
  ADD COLUMN mobile_phone_ciphertext VARBINARY(1024)
    GENERATED ALWAYS AS (
      CASE WHEN contact_type_code = 'MOBILE' THEN contact_value_ciphertext ELSE NULL END
    ) VIRTUAL COMMENT '手機',
  ADD COLUMN email_ciphertext VARBINARY(1024)
    GENERATED ALWAYS AS (
      CASE WHEN contact_type_code = 'EMAIL' THEN contact_value_ciphertext ELSE NULL END
    ) VIRTUAL COMMENT '電子郵件';

ALTER TABLE customer.customer_address
  ADD COLUMN registered_address_region_code VARCHAR(20)
    GENERATED ALWAYS AS (
      CASE WHEN address_type_code = 'REGISTERED' THEN address_region_code ELSE NULL END
    ) VIRTUAL COMMENT '戶籍地址地區代碼',
  ADD COLUMN contact_address_region_code VARCHAR(20)
    GENERATED ALWAYS AS (
      CASE WHEN address_type_code = 'CONTACT' THEN address_region_code ELSE NULL END
    ) VIRTUAL COMMENT '通訊地址地區代碼',
  ADD COLUMN company_address_region_code VARCHAR(20)
    GENERATED ALWAYS AS (
      CASE WHEN address_type_code = 'COMPANY' THEN address_region_code ELSE NULL END
    ) VIRTUAL COMMENT '公司地址地區代碼',
  ADD COLUMN registered_postal_code VARCHAR(10)
    GENERATED ALWAYS AS (
      CASE WHEN address_type_code = 'REGISTERED' THEN postal_code ELSE NULL END
    ) VIRTUAL COMMENT '戶籍地址郵遞區號',
  ADD COLUMN contact_postal_code VARCHAR(10)
    GENERATED ALWAYS AS (
      CASE WHEN address_type_code = 'CONTACT' THEN postal_code ELSE NULL END
    ) VIRTUAL COMMENT '通訊地址郵遞區號',
  ADD COLUMN company_postal_code VARCHAR(10)
    GENERATED ALWAYS AS (
      CASE WHEN address_type_code = 'COMPANY' THEN postal_code ELSE NULL END
    ) VIRTUAL COMMENT '公司地址郵遞區號',
  ADD COLUMN registered_address_ciphertext VARBINARY(2048)
    GENERATED ALWAYS AS (
      CASE WHEN address_type_code = 'REGISTERED' THEN address_ciphertext ELSE NULL END
    ) VIRTUAL COMMENT '戶籍地址',
  ADD COLUMN contact_address_ciphertext VARBINARY(2048)
    GENERATED ALWAYS AS (
      CASE WHEN address_type_code = 'CONTACT' THEN address_ciphertext ELSE NULL END
    ) VIRTUAL COMMENT '通訊地址',
  ADD COLUMN company_address_ciphertext VARBINARY(2048)
    GENERATED ALWAYS AS (
      CASE WHEN address_type_code = 'COMPANY' THEN address_ciphertext ELSE NULL END
    ) VIRTUAL COMMENT '公司地址';
