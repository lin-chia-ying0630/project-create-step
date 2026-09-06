# Improve Codebase Architecture

此焦點用於跨 module／feature、所有權、共用抽象、application contract 或依賴方向的決策。它是實作前的 Architecture Gate，不替代實作、重構或程式審查 Skill。

## 模組化定義

- **Module／feature**：擁有一組可辨識業務能力、資料與變更原因的邊界，不只是資料夾或技術層。
- **Application contract**：其他模組唯一可依賴的公開 use-case／query 介面及穩定資料契約；不得暴露內部 Service implementation、Mapper、Entity 或 HTTP DTO。
- **Domain**：固定封閉狀態、轉換規則與業務不變量的所有者，不依賴 Controller、Spring 或 persistence 細節。
- **Persistence**：SQL、Mapper 與資料庫模型的所有者，只服務所屬模組，不反向依賴 application 或 HTTP contract。
- **Common／shared**：至少兩個真實使用者具有相同責任且相同變更原因的技術契約；不得收納單一功能的業務規則或無法分類的程式。
- **權威來源**：schema、動態代碼、固定 enum、metadata、授權或狀態只能有一個正式所有者；其他模組經公開 contract 取得，不複製對照表。

## 先查證的事實

提出問題前先查出：

1. 實際 module root、build dependency、package、route、API client 與部署單位。
2. 目前 caller／callee、跨 feature import、Bean 注入、Mapper 使用與資料表存取。
3. 資料、代碼、狀態、metadata、transaction、audit 與授權目前由誰擁有。
4. 已存在的 application contract、共享元件、循環依賴與架構測試。
5. 工作區既有變更、相容性限制與可執行驗證入口。

將結果標示為 `Confirmed`、`Inferred`、`Unknown`；只有 `Confirmed` 能描述目前架構。

## 一次一題的決策順序

依賴未解時不要提前詢問後續細節：

1. **目標與排除範圍**：要改善哪個可觀察問題，本階段明確不處理什麼。
2. **模組所有權**：哪個 feature 對能力、資料與業務規則負最終責任。
3. **公開 contract**：其他模組實際需要哪些 command、query、event 或 DTO；不預先暴露內部模型。
4. **依賴圖**：允許的單向依賴與需要移除的反向／循環依賴。
5. **權威來源**：資料庫欄位、代碼、狀態、metadata 與權限各自唯一來源。
6. **一致性邊界**：transaction、concurrency、idempotency、audit 與失敗補償由哪個模組協調。
7. **共用門檻**：是否已有兩個以上相同責任的使用者；沒有就留在 feature。
8. **相容與遷移**：API、schema、資料、批次與前端 consumer 如何漸進切換及回復。
9. **自動化防線**：哪些 ArchUnit、layer check、contract test、migration test 或 build gate 能阻止回歸。

每題都提供推薦答案與最主要取捨，但決策由使用者確認。

## 模組化判定標準

- 邊界以業務能力與變更原因劃分，不以 Controller／Service／Mapper 技術層切成跨功能模組。
- 模組內依賴朝向 domain／application；跨模組只依賴目標模組公開的 application contract。
- Controller 不直接使用 Mapper；Mapper、Entity 與 SQL 不跨越所屬模組邊界。
- 禁止循環依賴、跨模組引用 implementation、以 shared/common 規避所有權，以及建立萬用 Service／util。
- 新 abstraction 必須對應已存在或已確認的第二種行為；只有單一實作時優先維持直接實作。
- 資料庫表可由一個模組寫入；其他模組需要資料時透過 query contract，不共享可寫 Mapper。
- 多表一致性由擁有 use case 的 application service 管理；交易成功稽核與正式寫入位於同一一致性邊界。
- 拆分模組不等於拆成微服務。沒有獨立部署、擴縮、故障隔離或團隊自治需求時，優先維持模組化單體。
- 不因範例假設 Java、MyBatis、Vue 或特定目錄；先以 repository 實際技術棧決定可執行檢查。

## Architecture Gate 輸出

共同理解完成時輸出：

| 項目 | 已確認決策 | Repository 證據 | 驗證方式 |
|---|---|---|---|
| 目標與排除範圍 |  |  |  |
| 模組所有權 |  |  |  |
| Application contract |  |  |  |
| 允許的依賴圖 |  |  |  |
| 權威來源 |  |  |  |
| 交易與稽核邊界 |  |  |  |
| 共用抽取 |  |  |  |
| 相容與遷移 |  |  |  |
| 自動化防線 |  |  |  |

仍有會改變 contract、所有權或資料遷移的重要未知事項時，Gate 狀態為「未通過」。只有使用者確認此摘要並授權實作後，後續 Skill 才能修改產品內容。
