# 覆核跨模組契約與共用快照視窗影響分析

## 範圍與證據

### Confirmed

- `review` 原本直接引用 `customer`、`newcontract` 的 Service 與 DTO；兩個業務 Controller 也直接引用覆核內部 Service、domain 與 util，形成雙向耦合。
- 目前共有客戶建立、客戶修改、客戶刪除、保單登打、保單號碼編發、承保撤回、批次承保、核保決定與首期保費九種 `ReviewOperationType`。
- MySQL 欄位繁中名稱由 table／column `COMMENT` 定義；`metadata` Mapper 執行時直接查詢完成 Flyway 的 `information_schema.columns` 並快取，前端不得另建欄名對照。
- `customer` 與 `newcontract` 原本直接引用 `newcontract.codedefinition` 內部 Service／DTO；`inquiry` 原本直接引用 `newcontract.domain.NewContractApplicationStatus`。
- `review` 原本直接引用 `authorization` 與 `metadata` 的內部 domain／service，且角色檢查只在 Controller 執行。
- 舊 `ReviewWorkQueueView.vue` 依 `CUSTOMER_CREATE／UPDATE／DELETE` 建立三組明細分支，其他操作顯示平面 payload。

### Inferred

- 同一個 metadata-driven 快照視窗可處理所有覆核類型：`before／after` 為比較快照，只有一側時另一側顯示 `—`；舊平面 payload 視為異動後快照。
- 動態代碼的值中文仍應由所屬業務模組透過資料庫代碼服務提供，不能與 schema 欄位名稱混為同一份對照。

### Unknown

- 現有非客戶 payload 尚未全部正規化為 `before／after` envelope；本階段保留平面 payload 相容，不變更既有已加密待審資料。
- schema 無法對應的非 persistence 技術欄位沒有可靠中文名稱；畫面保留原始 API key 供追查，不自行翻譯。

## 目標依賴方向

```text
customer/newcontract ──> review.application
customer/newcontract ──> codedefinition.application
inquiry              ──> newcontract.application
inquiry              ──> codedefinition.application
review               ──> authorization.application
review               ──> metadata.application
common               -X-> all feature
```

每個 `application` package 只包含 JDK 型別、enum、record 與 port，不依賴 Spring、MyBatis、HTTP DTO 或其他 feature。具體 handler 放回擁有 DTO 與正式異動 Service 的 `customer`／`newcontract` 模組。

## 影響矩陣

| 層級 | 變更 | 相容性與風險 |
|---|---|---|
| Database／Flyway | 不變更表、欄位、migration 或既有加密 payload。 | 無資料轉換與 rollback DDL。 |
| Application contract | 新增 `review.application` 最小契約；業務 Controller 改注入 `ReviewSubmissionService`。 | HTTP request／response JSON、operation code 與 business key 不變。 |
| 代碼定義 | `codedefinition` 提升為頂層 feature，跨功能只使用 `CodeDefinitionCatalog`。 | 既有 API path 與資料表 `new_contract.code_definition` 不變。 |
| 狀態契約 | `NewContractApplicationStatus` 留在 `newcontract.domain`，以 `NewContractStageCatalog`／descriptor 對外。 | `inquiry` 不再引用新契約內部 enum；API 欄位不變。 |
| 授權 | 固定角色移至 `authorization.application.SystemRole`，覆核 use case 透過 `AuthorizationGuard` 檢查。 | Controller 不再是唯一授權邊界；HTTP 403 行為維持。 |
| 覆核交易 | `ReviewServiceImpl` 保留待審鎖、加密、Maker／Checker、核准套用及成功稽核的同一交易。 | transaction、concurrency、idempotency 與 audit trail 順序不變。 |
| Operation handler | 九種 handler 移回所屬業務模組，registry 仍以 Strategy 對照唯一 handler。 | 新增 operation 必須同時新增 handler；缺少或重複時啟動失敗。 |
| 欄位 metadata | `review` 只透過 `SqlFieldMetadataCatalog` 取得 payload 實際使用的 `fieldLabels`。 | 中文只來自 schema COMMENT；override 只保存欄位映射，不保存文案。 |
| Vue | 所有 operation 共用 `ReviewSnapshotDialog.vue`；工作台只負責清單、選取、核准與退回。 | 不再新增 `operationType` 專用視窗；既有平面 payload 保持可讀。 |
| 權限 | `/api/v1/reviews/**` 授權與後端 Checker 檢核不變。 | 前端 modal 不是權限邊界。 |

## 模式選用 Review

| 模式 | 實際變化點 | 決策 |
|---|---|---|
| Strategy + Registry | 九種核准後正式異動的 DTO 與 Service 不同。 | 保留；將實作移回擁有者模組，registry 只依 application contract 派送。 |
| Application contract | review 與兩個業務模組原本互相依賴內部類別。 | 新增最小 port，鎖定單向依賴。 |
| Facade | 覆核決行需協調鎖、正式異動、狀態、稽核與解鎖。 | 保留 `ReviewServiceImpl` 作交易 facade，不拆微服務。 |
| 共用 Vue renderer | 所有操作都是欄位快照，差異只在資料內容。 | 單一 `ReviewSnapshotDialog`，不建立每功能元件或 switch。 |

## 邊界與回歸驗收

1. ArchUnit：所有 feature 跨模組只能引用對方 `application`；application contract 只依賴 JDK 與自身 contract；`common` 不反向依賴 feature；頂層 feature 無循環依賴。
2. Java：既有 Controller、Review Service、handler 與資料庫代碼中文測試通過。
3. Vue：任意 `operationType` 都產生同一個三欄快照表；schema 中文欄名與動態代碼中文正確顯示；平面 payload 相容。
4. 響應式：320×568、390×844 與桌面都由 modal 自身及表格容器捲動，不造成整頁水平溢出。
5. Release：本階段不含 commit、push、PR、main merge 或部署，須另經明確核准。

## 回復方式

本次沒有 migration。若需回復，只需還原 Java package／contract、ArchUnit dependency 與 Vue modal 變更；資料庫及既有待審案件不需 repair 或資料回填。
