-- 身分文件類型由代碼設定表維護；後端 enum 僅保留格式驗證演算法，不提供畫面中文。
INSERT INTO new_contract.code_definition
  (code_group, code_group_description_zh_tw, code_field, code_field_description_zh_tw,
   code_value, code_description_zh_tw, code_description_en, display_order, active_flag,
   effective_from, source_system, source_version)
VALUES
  ('customer-master', '客戶主檔', 'identity_type_code', '身分文件類型',
   'NATIONAL_ID', '國民身分證', 'National ID', 10, 'Y', '2026-08-24', '新契約客戶作業', '1.0'),
  ('customer-master', '客戶主檔', 'identity_type_code', '身分文件類型',
   'RESIDENT_CERTIFICATE', '居留證', 'Resident Certificate', 20, 'Y', '2026-08-24', '新契約客戶作業', '1.0'),
  ('customer-master', '客戶主檔', 'identity_type_code', '身分文件類型',
   'PASSPORT', '護照', 'Passport', 30, 'Y', '2026-08-24', '新契約客戶作業', '1.0'),
  ('customer-master', '客戶主檔', 'identity_type_code', '身分文件類型',
   'BUSINESS_REGISTRATION_NO', '統一編號', 'Business Registration Number', 40, 'Y', '2026-08-24',
   '新契約客戶作業', '1.0');
