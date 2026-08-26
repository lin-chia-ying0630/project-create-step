CREATE TABLE new_contract.app_user (
  user_id VARCHAR(100) NOT NULL COMMENT 'SSO 使用者識別碼',
  user_name VARCHAR(100) NOT NULL COMMENT '使用者姓名',
  active_flag CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '是否啟用',
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '新增時間',
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '修改時間',
  PRIMARY KEY (user_id),
  CONSTRAINT chk_app_user_active CHECK (active_flag IN ('Y','N'))
) COMMENT='使用者授權主檔';

CREATE TABLE new_contract.app_role (
  role_code VARCHAR(32) NOT NULL COMMENT '角色代碼',
  role_name_zh_tw VARCHAR(100) NOT NULL COMMENT '角色繁體中文名稱',
  active_flag CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '是否啟用',
  PRIMARY KEY (role_code),
  CONSTRAINT chk_app_role_active CHECK (active_flag IN ('Y','N'))
) COMMENT='角色主檔';

CREATE TABLE new_contract.screen_permission (
  screen_code VARCHAR(64) NOT NULL COMMENT '畫面權限代碼',
  screen_name_zh_tw VARCHAR(100) NOT NULL COMMENT '畫面繁體中文名稱',
  route_name VARCHAR(100) NOT NULL COMMENT '前端路由名稱',
  active_flag CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '是否啟用',
  PRIMARY KEY (screen_code),
  UNIQUE KEY uk_screen_permission_route (route_name),
  CONSTRAINT chk_screen_permission_active CHECK (active_flag IN ('Y','N'))
) COMMENT='畫面權限主檔';

CREATE TABLE new_contract.app_user_role (
  user_id VARCHAR(100) NOT NULL COMMENT 'SSO 使用者識別碼',
  role_code VARCHAR(32) NOT NULL COMMENT '角色代碼',
  assigned_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '角色指派時間',
  PRIMARY KEY (user_id,role_code),
  CONSTRAINT fk_app_user_role_user FOREIGN KEY (user_id) REFERENCES new_contract.app_user(user_id),
  CONSTRAINT fk_app_user_role_role FOREIGN KEY (role_code) REFERENCES new_contract.app_role(role_code)
) COMMENT='使用者角色關聯檔';

CREATE TABLE new_contract.app_role_screen (
  role_code VARCHAR(32) NOT NULL COMMENT '角色代碼',
  screen_code VARCHAR(64) NOT NULL COMMENT '畫面權限代碼',
  assigned_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '畫面權限指派時間',
  PRIMARY KEY (role_code,screen_code),
  CONSTRAINT fk_app_role_screen_role FOREIGN KEY (role_code) REFERENCES new_contract.app_role(role_code),
  CONSTRAINT fk_app_role_screen_screen FOREIGN KEY (screen_code) REFERENCES new_contract.screen_permission(screen_code)
) COMMENT='角色畫面權限關聯檔';

CREATE TABLE new_contract.authorization_audit_event (
  audit_event_id VARCHAR(36) NOT NULL COMMENT '授權稽核事件識別碼',
  operator_id VARCHAR(100) NOT NULL COMMENT '操作人員識別碼',
  target_type VARCHAR(32) NOT NULL COMMENT '異動目標類型',
  target_key VARCHAR(100) NOT NULL COMMENT '異動目標鍵值',
  action_type VARCHAR(32) NOT NULL COMMENT '授權異動類型',
  before_value TEXT NULL COMMENT '異動前內容',
  after_value TEXT NULL COMMENT '異動後內容',
  occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) COMMENT '異動發生時間',
  PRIMARY KEY (audit_event_id),
  KEY idx_authorization_audit_target (target_type,target_key,occurred_at)
) COMMENT='授權異動稽核事件檔';

INSERT INTO new_contract.app_role (role_code,role_name_zh_tw) VALUES
('ADMIN','授權管理員'),('REVIEWER','覆核人員'),('MAKER','登打人員');

INSERT INTO new_contract.screen_permission (screen_code,screen_name_zh_tw,route_name) VALUES
('REVIEW_WORK_QUEUE','覆核工作台','review-work-queue'),
('CODE_DEFINITION','代碼定義查詢','code-definition-lookup'),
('CUSTOMER_QUERY','客戶資料查詢','customer-query'),
('CUSTOMER_ADJUST','客戶資料調整','customer-create'),
('APPLICATION_ENTRY','保單登打新增','application-entry'),
('POLICY_QUERY','保單資料查詢','policy-query'),
('INITIAL_PREMIUM','首期保費收款','initial-premium'),
('UNDERWRITING_BATCH','新契約批次承保作業','underwriting-batch'),
('UNDERWRITING_REVIEW','核保審查作業','underwriting-review'),
('UNDERWRITING_INQUIRY','核保照會單','underwriting-inquiry'),
('POLICY_REVERSAL','承保撤回','policy-reversal'),
('AUTHORIZATION_ADMIN','使用者角色與畫面授權','authorization-admin'),
('REVIEWER_DIRECTORY','覆核人員清單','reviewer-directory');

INSERT INTO new_contract.app_user (user_id,user_name) VALUES ('demo-user','Demo 使用者');
INSERT INTO new_contract.app_user_role (user_id,role_code) VALUES
('demo-user','ADMIN'),('demo-user','REVIEWER'),('demo-user','MAKER');
INSERT INTO new_contract.app_role_screen (role_code,screen_code)
SELECT 'ADMIN',screen_code FROM new_contract.screen_permission;
INSERT INTO new_contract.app_role_screen (role_code,screen_code) VALUES
('REVIEWER','REVIEW_WORK_QUEUE'),
('MAKER','CODE_DEFINITION'),('MAKER','CUSTOMER_QUERY'),('MAKER','CUSTOMER_ADJUST'),
('MAKER','APPLICATION_ENTRY'),('MAKER','POLICY_QUERY'),('MAKER','INITIAL_PREMIUM'),
('MAKER','UNDERWRITING_BATCH'),('MAKER','UNDERWRITING_REVIEW'),('MAKER','UNDERWRITING_INQUIRY'),
('MAKER','POLICY_REVERSAL'),('MAKER','REVIEWER_DIRECTORY');
