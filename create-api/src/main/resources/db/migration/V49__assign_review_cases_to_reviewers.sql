ALTER TABLE new_contract.business_review_case
  ADD COLUMN assigned_reviewer_id VARCHAR(100) NULL COMMENT '目前指派覆核人員' AFTER submitted_at,
  ADD COLUMN assigned_at TIMESTAMP(6) NULL COMMENT '最近指派時間' AFTER assigned_reviewer_id,
  ADD COLUMN assigned_by VARCHAR(100) NULL COMMENT '最近指派操作人員' AFTER assigned_at;

-- 已完成案件以實際決行人保留歷史指派；既有待審案件依使用者 ID 固定排序回填。
UPDATE new_contract.business_review_case
   SET assigned_reviewer_id = reviewer_id,
       assigned_at = reviewed_at,
       assigned_by = 'SYSTEM_MIGRATION'
 WHERE review_status IN ('A', 'R');

UPDATE new_contract.business_review_case b
   SET b.assigned_reviewer_id = (
         SELECT u.user_id
           FROM new_contract.app_user u
           JOIN new_contract.app_user_role ur
             ON ur.user_id = u.user_id
            AND ur.role_code = 'REVIEWER'
          WHERE u.active_flag = 'Y'
            AND u.user_id <> b.maker_id
          ORDER BY u.user_id
          LIMIT 1
       ),
       b.assigned_at = b.submitted_at,
       b.assigned_by = 'SYSTEM_MIGRATION'
 WHERE b.review_status = 'P';

-- 任一歷史案件找不到合法指派人時，NOT NULL 會讓 migration 失敗並完整回滾。
ALTER TABLE new_contract.business_review_case
  MODIFY COLUMN assigned_reviewer_id VARCHAR(100) NOT NULL COMMENT '目前指派覆核人員',
  MODIFY COLUMN assigned_at TIMESTAMP(6) NOT NULL COMMENT '最近指派時間',
  MODIFY COLUMN assigned_by VARCHAR(100) NOT NULL COMMENT '最近指派操作人員',
  ADD KEY idx_business_review_assignee (assigned_reviewer_id, review_status, review_id),
  ADD CONSTRAINT chk_business_review_assignee_separation
    CHECK (maker_id <> assigned_reviewer_id);

CREATE TABLE new_contract.pending_review_assignment (
  review_id VARCHAR(36) NOT NULL COMMENT '覆核案件識別碼',
  assigned_reviewer_id VARCHAR(100) NOT NULL COMMENT '待審指派覆核人員',
  assigned_role_code VARCHAR(32) NOT NULL DEFAULT 'REVIEWER' COMMENT '必要覆核角色',
  assigned_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '指派時間',
  assigned_by VARCHAR(100) NOT NULL COMMENT '指派操作人員',
  PRIMARY KEY (review_id),
  KEY idx_pending_review_assignee (assigned_reviewer_id, assigned_role_code),
  CONSTRAINT fk_pending_review_assignment_case FOREIGN KEY (review_id)
    REFERENCES new_contract.business_review_case (review_id) ON DELETE CASCADE,
  CONSTRAINT fk_pending_review_assignment_role FOREIGN KEY (assigned_reviewer_id, assigned_role_code)
    REFERENCES new_contract.app_user_role (user_id, role_code),
  CONSTRAINT chk_pending_review_assignment_role CHECK (assigned_role_code = 'REVIEWER')
) COMMENT='待覆核案件有效角色指派關聯檔';

INSERT INTO new_contract.pending_review_assignment
  (review_id, assigned_reviewer_id, assigned_role_code, assigned_at, assigned_by)
SELECT review_id, assigned_reviewer_id, 'REVIEWER', assigned_at, assigned_by
  FROM new_contract.business_review_case
 WHERE review_status = 'P';

ALTER TABLE new_contract.business_review_audit_event
  ADD COLUMN before_value VARCHAR(100) NULL COMMENT '異動前覆核人員' AFTER result_code,
  ADD COLUMN after_value VARCHAR(100) NULL COMMENT '異動後覆核人員' AFTER before_value;
