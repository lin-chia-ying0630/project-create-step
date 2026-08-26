# 設計模式清單與專案檢查

## 目的與範圍

本文件集中保存本專案可採用的設計模式、選擇條件及目前程式檢查結果。設計模式只用來處理已存在或正式確認的變化點，不以類別數量、名稱或預測性需求增加抽象。

本次檢查範圍包含 `create-api`、`create-batch` 與 `create-web`；資料庫 Migration、正式資料及業務規則未修改。

> 本文件是本專案的產品檢查證據，不是新專案搬移模板。本文所有識別碼、findings、改善結果、程式識別字、業務代碼及優先順序均不得搬到下個專案。

## 規範來源

- 模式選擇流程、停止條件及 review 格式：`skills/design-pattern-guide/SKILL.md`
- 通用模式 Catalog 與技術邊界：`skills/design-pattern-guide/references/pattern-catalog.md`
- 新專案搬移方式與空白產物要求：`專案第一步.md`

本文件不重複定義上述通用 rule，只記錄本專案依該規範取得的證據、判定、改善狀態及尚待確認事項。

## 證據等級

- `Confirmed`：程式、測試、SQL 或設定可直接證明。
- `Inferred`：結構顯示可能的演進方向，但尚未取得正式需求或第二個實作。
- `Unknown`：缺少外部介接、正式狀態矩陣、交易量或需求證據。

## 已正確實現

| 項目 | 證據 | 判定 |
|---|---|---|
| Persistence Gateway | 各 feature 透過 `persistence/*Mapper.java` 定義契約，SQL 留在 `resources/mapper`；Java 未發現 SQL annotation 或 JDBC | `Confirmed`：維持現況 |
| Facade／Application Service | `CustomerServiceImpl`、`ReviewServiceImpl`、`NewContractServiceImpl`、`InitialPremiumServiceImpl` 與批次 Service 協調 Mapper、交易及領域規則 | `Confirmed`：首期保費已拆為專責 use case，其餘新契約 Facade 責任仍待逐步收斂 |
| Policy | `ReviewDecisionPolicy` 集中驗證待審狀態與 Maker-Checker 職務分離 | `Confirmed`：規則純粹且可直接單元測試 |
| 固定 enum | `NewContractApplicationStatus`、`UnderwritingDecisionOutcome`、`ReviewStatus` 等集中固定封閉代碼與繁中說明 | `Confirmed`：符合固定狀態唯一來源原則 |
| Vue component composition | `QueryListPanels.vue`、`CodeDefinitionSelect.vue`、`PageNavigator.vue` 等由 props／slots 組成跨頁 UI | `Confirmed`：屬元件組合，不需再包裝成 Factory |
| 專責 utility | PDF、遮蔽、分頁排序等無狀態技術轉換維持專責 class／function | `Confirmed`：不建立假 Service 或 Singleton state |
| 前端 server-state cache | `codeDefinitionApi.ts` 以 module cache 合併相同請求，限制容量並提供清除入口 | `Confirmed`：這是有生命週期的快取，不宣稱為 GoF Singleton |

## 應改善項目

### DP-001 覆核操作派送

| 項目 | 結論 |
|---|---|
| 證據 | `ReviewServiceImpl.execute` 依七種 `ReviewOperationType` 解析不同 DTO 並呼叫不同 use case |
| 問題與變化點 | 每新增一種覆核操作都必須修改同一個 `switch`、依賴清單與 payload 解析流程 |
| 現有第二種行為 | 已有客戶建立、保單登打、保單號碼保留、承保撤回、批次排程、核保決定及首期保費七種 |
| 建議模式 | `Command Handler`／Strategy registry；每個 handler 聲明唯一 operation type、payload type 與執行方式 |
| 放置層級 | `review/service/handler`；`ReviewServiceImpl` 保留鎖定、交易、決行及稽核編排 |
| 交易與錯誤邊界 | handler 不自行開始覆核交易；業務例外原樣保留，payload 格式錯誤統一轉 `ReviewErrorCode.INVALID_PAYLOAD` |
| 測試方式 | 七個 handler contract、operation type 唯一性、未知類型、錯誤映射及覆核 rollback integration |
| 實作狀態 | `Implemented`：七個 handler 與完整性受控 registry 已建立，原 application service `switch` 已移除 |

### DP-002 批次核保檢核 Pipeline

| 項目 | 結論 |
|---|---|
| 證據 | `BasicPolicyValidator` 檢查基本資料；`DefaultUnderwritingBatchService.processCandidate` 另行追加案件階段、首期保費與保單號碼規則 |
| 問題與變化點 | 同一份 `ValidationIssue` 集合由 validator 與 service 兩處維護，新增規則會修改交易編排 Service |
| 現有第二種行為 | 基本資料、金額、日期、案件階段、首期保費及保單號碼已是多組獨立規則 |
| 建議模式 | Strategy＋Composite／Pipeline，以 `UnderwritingValidationRule` 組合規則並完整收集問題 |
| 放置層級 | `create-batch/.../underwriting/validation`；規則不可呼叫 Mapper 或改狀態 |
| 交易與錯誤邊界 | Service 根據彙總結果在單一交易內承保或轉照會；規則只回傳不可變 `ValidationIssue` |
| 測試方式 | 每條規則、執行順序、問題彙總、無規則及全通過案例 |
| 實作狀態 | `Implemented`：基本、案件階段、首期保費及保單號碼規則已由 Pipeline 依序完整彙總 |

### DP-003 新契約狀態轉換

| 項目 | 結論 |
|---|---|
| 證據 | enum 已集中階段 metadata，但 `matchPremium`、`enqueue`、`decideUnderwriting`、批次及撤回各自檢查或寫入狀態 |
| 問題與變化點 | enum 可解讀代碼，尚不能證明「目前狀態 → 動作 → 下一狀態」是否合法 |
| 現有第二種行為 | 收費銷帳、排入批次、核保決定、承保完成及承保撤回均會影響不同階段 |
| 建議模式 | 保留 enum，另建立純 `Transition Policy`；不要讓 enum 呼叫 Mapper |
| 放置層級 | `newcontract/domain/...policy`，Service 在交易及鎖定後呼叫 |
| 交易與錯誤邊界 | policy 只判定合法性與目標狀態；Service 負責 optimistic lock、寫入及稽核 |
| 測試方式 | 由正式需求建立完整狀態轉移矩陣，逐格測試合法及非法轉換 |
| 優先度 | `P1`；正式矩陣目前為 `Unknown`，取得前不得自行補規則 |

### DP-004 新契約 Application Service 過大

| 項目 | 結論 |
|---|---|
| 證據 | 改善前 `NewContractServiceImpl` 約 824 行，同時處理要保建立、查詢、收費、批次、人工核保及承保撤回 |
| 問題與變化點 | 多個獨立 use case 共用同一 class，任何一類變更都擴大 constructor、測試與回歸範圍 |
| 建議模式 | 仍採 Facade／Application Service，但依已存在 use case 拆成建立、查詢、收費、批次、核保與撤回服務；不建立萬用 Manager |
| 交易與錯誤邊界 | 每個 public use case 保留自己的 transaction；跨 use case 共用僅限真正相同的 domain policy 或純轉換 |
| 測試方式 | 先補 characterization tests，再逐一搬移，不同時改變業務規則 |
| 實作狀態 | `Partially implemented`：首期保費查詢與銷帳已移至 `InitialPremiumServiceImpl`，原 `NewContractService` 僅保留相容門面；建立、查詢、批次、核保與撤回仍待逐項補 characterization tests 後拆分 |

### DP-005 首期保費比對規則重複

| 項目 | 結論 |
|---|---|
| 證據 | API `matchPremium` 以條件分支判定幣別不符、短收、溢收及相符；Batch 已有 `InitialPremiumMatcher` 表達相同結果類型 |
| 問題與變化點 | 同一規則在 API 與 Batch 各自演進可能產生差異 |
| 建議模式 | 先確認兩者正式契約完全相同，再抽取共用純 domain policy；只有 provider／商品造成第二種算法時才升級 Strategy |
| 測試方式 | 建立 API／Batch 共用 truth table；包含未收款、NULL、幣別及金額邊界 |
| 實作狀態 | `Partially implemented`：API 已以 `PremiumMatchOutcome` 集中四種比對結果並補 truth table；API／Batch 正式契約是否完全相同仍為 `Unknown`，尚未建立跨模組共用 policy |

### DP-006 狀態中文對照分散

| 項目 | 結論 |
|---|---|
| 證據 | 新契約 enum 已保存部分階段／契約狀態說明；本次新增 `PremiumDueStatus`、`PremiumMatchOutcome`，但其他 Service 仍有多組 status `switch` |
| 問題與變化點 | 固定封閉代碼新增或改名時需同步多處 |
| 建議模式 | 這不是 Strategy；應以所屬領域 enum 或後端權威 metadata 消除第二份 switch |
| 實作狀態 | `Partially implemented`：首期保費固定狀態已收斂，其他已確認為封閉集合的狀態仍待逐一移除重複對照 |

## 維持直接實作

| 候選 | 結論 | 原因 |
|---|---|---|
| 自然人／法人 Factory | 維持直接實作 | 目前是同一客戶交易中的欄位與驗證分支，沒有兩種具體 domain object 建立器 |
| PDF Strategy／Factory | 維持直接實作 | 目前只有一種核保照會 PDF 產生器 |
| 外部系統 Adapter | 暫不建立 | 尚未發現正式銀行、DMS、通知或身分驗證 provider 實作 |
| Batch Template Method | 暫不建立 | 只有一套批次骨架，尚無第二個 hook implementation |
| Domain Event／Observer | 暫不建立 | 尚未確認同一交易後有兩個以上獨立非同步反應及 outbox 要求 |
| Specification | 暫不建立 | 目前條件尚未出現需要動態 `and/or/not` 組合的正式需求 |

## 建議實作順序

1. 已完成：將批次檢核收斂成無 I/O Pipeline（DP-002）。
2. 已完成：將覆核七種 operation 拆成 handler contract（DP-001）。
3. 先取得正式新契約狀態轉移矩陣，建立 DP-003 測試證據。
4. 進行中：首期保費 use case 已拆分；其餘功能須先補 characterization tests，再逐個拆分 `NewContractServiceImpl`（DP-004）。
5. 進行中：API truth table 已集中；確認 API／Batch 首期保費契約後才可共用 policy（DP-005）。
6. 進行中：首期保費狀態已集中；其餘固定狀態中文來源仍待收斂（DP-006）。

## 本次驗證結果

- API 33 項測試通過。
- Batch 10 項測試通過。
- API 與 Batch MyBatis 三層架構檢查通過。
- 程式與文件撰寫檢查為 0 errors、0 warnings。
- 通用完成條件仍以 `skills/design-pattern-guide/SKILL.md` 為唯一來源。
