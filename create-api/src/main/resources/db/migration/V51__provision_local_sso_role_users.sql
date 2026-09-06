INSERT INTO new_contract.app_user (user_id, user_name)
SELECT source.user_id, source.user_name
FROM (
  SELECT 'sso-admin' user_id, 'SSO 管理員' user_name
  UNION ALL SELECT 'sso-maker', 'SSO 經辦'
  UNION ALL SELECT 'sso-reviewer', 'SSO 覆核'
) source
WHERE NOT EXISTS (
  SELECT 1 FROM new_contract.app_user existing WHERE existing.user_id = source.user_id
);

INSERT INTO new_contract.app_user_role (user_id, role_code)
SELECT source.user_id, source.role_code
FROM (
  SELECT 'sso-admin' user_id, 'ADMIN' role_code
  UNION ALL SELECT 'sso-maker', 'MAKER'
  UNION ALL SELECT 'sso-reviewer', 'REVIEWER'
) source
WHERE NOT EXISTS (
  SELECT 1 FROM new_contract.app_user_role existing
  WHERE existing.user_id = source.user_id AND existing.role_code = source.role_code
);
