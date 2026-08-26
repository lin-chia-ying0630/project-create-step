-- 客戶建立 API 與動態代碼設定均使用 1／2；將 V39 暫時恢復的舊英文值轉回目前正式契約。
ALTER TABLE customer.customer_master
  DROP CHECK chk_customer_type;

UPDATE customer.customer_master
   SET customer_type_code = CASE customer_type_code
     WHEN 'PERSON' THEN '1'
     WHEN 'ORGANIZATION' THEN '2'
     ELSE customer_type_code
   END;

ALTER TABLE customer.customer_master
  ADD CONSTRAINT chk_customer_type
    CHECK (customer_type_code IN ('1', '2'));
