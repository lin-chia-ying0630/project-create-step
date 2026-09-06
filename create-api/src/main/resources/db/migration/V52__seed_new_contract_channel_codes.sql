INSERT IGNORE INTO new_contract.code_definition
  (code_group, code_group_description_zh_tw, code_field, code_field_description_zh_tw,
   code_value, code_description_zh_tw, code_description_en, display_order, active_flag,
   effective_from, source_system, source_version)
VALUES
  ('new-contract', '新契約作業', 'channel_code', '通路', 'AGENT', '業務員', 'Insurance agent', 10, 'Y',
   '2026-09-06', '新契約作業', '1.0'),
  ('new-contract', '新契約作業', 'channel_code', '通路', 'BANK', '銀行保險', 'Bancassurance', 20, 'Y',
   '2026-09-06', '新契約作業', '1.0'),
  ('new-contract', '新契約作業', 'channel_code', '通路', 'WEB', '網路投保', 'Online insurance', 30, 'Y',
   '2026-09-06', '新契約作業', '1.0');
