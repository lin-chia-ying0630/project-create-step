#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="$ROOT_DIR/.env"

if [ -f "$ENV_FILE" ]; then
  set -a
  source "$ENV_FILE"
  set +a
fi

export AUTH_MODE="${AUTH_MODE:-demo}"
export PII_ENCRYPTION_KEY="${PII_ENCRYPTION_KEY:-local-only-customer-pii-key-20260808-change-me}"
export DB_URL="${DB_URL:-jdbc:mysql://localhost:3306/new_contract?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC}"
export DB_USER="${DB_USER:-insurance}"
export DB_PASSWORD="${DB_PASSWORD:-insurance-local-only}"
export DB_MIGRATION_USER="${DB_MIGRATION_USER:-insurance}"
export DB_MIGRATION_PASSWORD="${DB_MIGRATION_PASSWORD:-insurance-local-only}"
export SERVER_PORT="${SERVER_PORT:-8080}"
export VITE_API_BASE_URL="${VITE_API_BASE_URL:-http://localhost:8080}"

cd "$ROOT_DIR"
mysql -uroot -p12345678 -e "DROP DATABASE IF EXISTS new_contract; CREATE DATABASE IF NOT EXISTS new_contract CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci; CREATE USER IF NOT EXISTS 'insurance'@'localhost' IDENTIFIED BY 'insurance-local-only'; GRANT ALL PRIVILEGES ON new_contract.* TO 'insurance'@'localhost'; GRANT SELECT, INSERT, UPDATE ON main.* TO 'insurance'@'localhost'; FLUSH PRIVILEGES;" >/dev/null

cd "$ROOT_DIR/create-api"
AUTH_MODE="$AUTH_MODE" \
PII_ENCRYPTION_KEY="$PII_ENCRYPTION_KEY" \
DB_URL="$DB_URL" \
DB_USER="$DB_USER" \
DB_PASSWORD="$DB_PASSWORD" \
DB_MIGRATION_USER="$DB_MIGRATION_USER" \
DB_MIGRATION_PASSWORD="$DB_MIGRATION_PASSWORD" \
./mvnw spring-boot:run &
API_PID=$!

cd "$ROOT_DIR/create-web"
VITE_API_BASE_URL="$VITE_API_BASE_URL" npm run dev -- --host 0.0.0.0 &
WEB_PID=$!

cleanup() {
  kill "$API_PID" "$WEB_PID" 2>/dev/null || true
}
trap cleanup EXIT

printf '\nAPI: http://localhost:%s\n' "$SERVER_PORT"
printf 'WEB: http://localhost:5173\n\n'
wait "$API_PID" "$WEB_PID"
