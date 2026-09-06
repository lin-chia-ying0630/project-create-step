INSERT INTO new_contract.app_user (user_id, user_name)
SELECT 'developer', 'Developer'
WHERE NOT EXISTS (
  SELECT 1
  FROM new_contract.app_user
  WHERE user_id = 'developer'
);

INSERT INTO new_contract.app_user_role (user_id, role_code)
SELECT 'developer', role.role_code
FROM new_contract.app_role role
WHERE role.role_code IN ('ADMIN', 'REVIEWER', 'MAKER')
  AND NOT EXISTS (
    SELECT 1
    FROM new_contract.app_user_role existing
    WHERE existing.user_id = 'developer'
      AND existing.role_code = role.role_code
  );
