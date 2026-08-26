-- 保單相關正式資料與其支援表統一由 main schema 管理。
-- MySQL 的跨 schema RENAME TABLE 會保留資料、索引、AUTO_INCREMENT 與 COMMENT，且三表原子搬移。
RENAME TABLE
  new_contract.policy_number_sequence TO main.policy_number_sequence,
  new_contract.policy_issuance_reversal_audit TO main.policy_issuance_reversal_audit,
  new_contract.policy_materialization_map TO main.policy_materialization_map;
