---
name: implement-full-stack-feature
description: Implement a complete full-stack feature across the layers that actually exist in the repository, with consistent contracts, tests, and documentation. Use when the user explicitly asks to build, add, or complete a cross-layer capability rather than only analyze or specify it.
---

# 實作全端功能

以一條可驗證的垂直切片交付功能，不分次留下互相不一致的資料庫、後端或前端契約。

## 執行流程

1. 讀取 `AGENTS.md`、根目錄 `README.md`、`.github/copilot-instructions.md`、`skills/enforce-code-writing-standards/SKILL.md`、`skills/enforce-mybatis-three-layer/SKILL.md` 與 `docs/analysis/framework-standards/00-development-readiness.md`。
2. 確認使用者已明確要求實作；只有分析或規格要求時停止於文件，不修改產品程式。
3. 搜尋既有 feature、共用元件、API wrapper、代碼定義、錯誤 enum、migration 與測試，保留工作區既有變更。
4. 使用 `impact-analysis` 盤點任務實際涉及的 database、persistence model、DTO、API JSON、frontend type 與 UI metadata；缺少正式需求時標示 `Unknown` 並請求確認。
5. 先固定欄位型別、nullability、資料來源、錯誤狀態、權限、交易、稽核與驗收條件，再依現有架構實作需要的層；不得為湊齊清單建立不存在或不需要的 Entity、Store、API 或畫面。
6. 涉及 API、交易、分頁、稽核、前端狀態或測試時，讀取 `docs/analysis/framework-standards/` 下對應規範；新增抽象或複雜狀態轉換時使用 `design-pattern-guide`。
7. 修改送審若需呈現異動前後，優先在既有加密覆核 payload 保存 `before`／`after` 快照，核准後更新原始正式資料；除非有已確認的法遵、查詢或時態需求，不為每個欄位另建重複歷程表。明文個資不得寫入一般 audit JSON 或 log。
8. 使用 `test-case-generator` 補足本次功能適用的成功、驗證、授權、衝突、rollback、responsive UI 與 regression coverage。
9. 人員候選清單若需排除目前登入者，必須由後端以已驗證 principal 套用 SQL／Service 條件，前端不可自行傳入排除對象或只做畫面過濾；正式執行仍需在 Service 重驗角色與 Maker-Checker 分離。
10. `<backend-module>` 的固定成功訊息只使用共用成功代碼 enum，每個項目必須有不重複的 `{模組}-{四位數字}` code 與繁中 message；Controller 不得將固定成功訊息字串直接傳入 Response DTO。
11. 前端寫入 API、分頁初始狀態與成功／錯誤訊息，分別優先使用既有 `jsonRequest`、`createEmptyPageResult` 與 `StatusMessage.vue`；不得在 feature 重複序列化、空分頁物件或可及性屬性。
12. 既有 page API 新增 cursor 時採選用式相容擴充：保留原 typed client 方法與回傳欄位，另以穩定唯一排序鍵、`pageSize + 1`、綁定查詢條件的不可讀 token 實作 keyset 查詢；只有查詢計畫證明既有索引不足時才新增 migration。
13. 同一業務實體的新增、查詢、修改與刪除若共享相同欄位契約，使用單一模式化視窗與一份欄位控制 metadata；繁中欄名仍由後端 SQL metadata 提供，建立時清空、查詢時唯讀、修改時只解鎖可異動欄位、刪除時只呈現確認狀態，不複製四份表單。
14. 執行受影響 formatter、lint、type-check、架構掃描、測試與 build；需要資料庫語意時使用 MySQL，不以 H2 或測試跳過宣稱完成。
15. 新增或修改 SQL table／column 時，先完成 forward-only migration 與繁中 `COMMENT`，再依 repository 實際提供的 metadata 產生器更新後端欄位契約；CI 必須從完成 Flyway 的資料庫比對全部非系統 schema 欄位，不解析 migration 文字，也不讓前端維護第二份欄位中文名稱。
16. 只修正本次變更造成的失敗；既有問題與未能執行的驗證分開回報。

## 跨層完成條件

- migration、Entity／persistence model、DTO、OpenAPI／JSON、前端型別與 UI metadata 語意一致。
- 業務 API 使用 `ResponseBodyDto<T>`；Entity 不跨越 Controller 邊界。
- 成功回應包含由共用 enum 提供的唯一 `successCode` 與 `message`；錯誤回應維持 `errorCode` 與 `errorMessage`。
- 共用資料與元件只在兩個以上功能具有相同責任時提取；功能專屬邏輯留在 feature。
- 多表寫入與成功稽核位於同一交易，錯誤碼與 HTTP status 符合專案規範。
- 修改覆核能逐欄檢視加密保存的異動前後快照；核准前正式資料不變，版本衝突不得覆蓋較新資料。
- Vue 共用既有元件與樣式，320×568、390×844 及桌面保留相同內容與功能。
- 驗證證據足以重現；跳過、失敗或依賴外部環境的項目不得列為已通過。

## 交付格式

先說明已完成的使用者結果，再列出跨層契約、主要檔案、驗證結果及剩餘風險。只有使用者另外要求時才 commit、push、建立 PR 或部署。
