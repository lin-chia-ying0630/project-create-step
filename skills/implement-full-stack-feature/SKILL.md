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
4. 任務新增 feature、改變兩個以上 feature、移動業務所有權、建立共用 abstraction 或改變跨模組依賴時，先使用 `grill-me` 的 `improve-codebase-architecture` 焦點執行 Architecture Gate。依該 Skill 查證 repository 並逐項確認所有權、application contract、權威來源、依賴圖與自動化防線；未取得共同理解前不得修改產品程式。單一 feature 內、不改契約與依賴方向的局部修復不觸發此 Gate。
5. 使用 `impact-analysis` 盤點任務實際涉及的 database、persistence model、DTO、API JSON、frontend type 與 UI metadata；缺少正式需求時標示 `Unknown` 並請求確認。
6. 先固定欄位型別、nullability、資料來源、錯誤狀態、權限、交易、稽核與驗收條件，再依現有架構實作需要的層；不得為湊齊清單建立不存在或不需要的 Entity、Store、API 或畫面。
7. 涉及 API、交易、分頁、稽核、前端狀態或測試時，讀取 `docs/analysis/framework-standards/` 下對應規範；新增抽象或複雜狀態轉換時使用 `design-pattern-guide`。
8. 依資料分類保護個資、健康與財務資料；沿用 repository 已核准的加密、遮罩、稽核與 log 契約，不在 Skill 中另創產品規則。
9. 使用 `test-case-generator` 補足本次功能適用的成功、驗證、授權、衝突、rollback、responsive UI 與 regression coverage。
10. 實作前搜尋並沿用既有 API wrapper、狀態容器、共用元件、錯誤／成功契約與 metadata 來源；只有兩個以上相同責任的實際使用者才提取 shared／common。
11. 執行受影響 formatter、lint、type-check、架構掃描、測試與 build；需要資料庫語意時使用與正式環境相容的資料庫，不以替代資料庫或測試跳過宣稱完成。
12. 新增或修改 SQL table／column 時，使用 forward-only migration 並遵循 repository 的欄位 metadata 契約；不得讓前端或其他 consumer 維護第二份權威名稱。
13. 只修正本次變更造成的失敗；既有問題與未能執行的驗證分開回報。

## 跨層完成條件

- migration、Entity／persistence model、DTO、OpenAPI／JSON、前端型別與 UI metadata 語意一致。
- 業務 API 使用 `ResponseBodyDto<T>`；Entity 不跨越 Controller 邊界。
- API 成功與錯誤回應沿用 repository 的既有共用契約，不在 Controller 或 feature 建立第二套固定格式。
- 共用資料與元件只在兩個以上功能具有相同責任時提取；功能專屬邏輯留在 feature。
- 多表寫入與成功稽核位於同一交易，錯誤碼與 HTTP status 符合專案規範。
- 前端共用既有元件、狀態與樣式，並通過 repository 定義的響應式與可及性驗收範圍。
- 驗證證據足以重現；跳過、失敗或依賴外部環境的項目不得列為已通過。

## 交付格式

先說明已完成的使用者結果，再列出跨層契約、主要檔案、驗證結果及剩餘風險。只有使用者另外要求時才 commit、push、建立 PR 或部署。
