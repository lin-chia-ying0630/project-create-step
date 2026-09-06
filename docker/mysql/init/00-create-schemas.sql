CREATE DATABASE IF NOT EXISTS new_contract CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS main CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS customer CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
GRANT CREATE ON *.* TO 'insurance'@'%';
GRANT ALL PRIVILEGES ON new_contract.* TO 'insurance'@'%';
-- 本機 Flyway V2 會建立最小 main 契約表，因此 migration 帳號需要 DDL 權限。
-- V8/V9 也會細分 runtime 權限，因此 main/customer 需要 GRANT OPTION。
GRANT ALL PRIVILEGES ON main.* TO 'insurance'@'%' WITH GRANT OPTION;
GRANT ALL PRIVILEGES ON customer.* TO 'insurance'@'%' WITH GRANT OPTION;
FLUSH PRIVILEGES;
