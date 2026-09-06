# Insurance System SA Skills

> 不確定該從哪個流程開始時，先讀 [`WORKFLOWS.md`](WORKFLOWS.md)；建立新專案及搬移文件時讀 [`專案第一步.md`](專案第一步.md)。

這個 repository 維護一套供 GitHub Copilot／Codex 使用的保險系統 SA（System Analyst）規範與 Skills。預設使用繁體中文，技術基準為 Spring Boot 3、Java 17、Maven Wrapper、MyBatis、MySQL、Flyway、Docker Compose、Vue 3、TypeScript、Pinia 與 Vite。

## 目前專案健康狀態

- `create-api`：Spring Boot API，已接上 Spring Security 與 OAuth2 Resource Server。
- `create-batch`：Spring Batch 批次模組，含 underwriting validation pipeline。
- `create-web`：Vue 3 + Vite 前端，已具備單元測試與型別檢查。
- `.github/workflows/ci.yml` 會阻擋治理漂移、建置／測試失敗、高風險相依套件、掃描器錯誤及 secret 洩漏，並產生 Maven／npm CycloneDX SBOM；平台端 branch protection 是否已啟用仍須另外查核。

## 可搬移治理層

文件以 `<backend-module>`、`<batch-module>`、`<frontend-module>` 表示目標專案實際採用的後端、批次與前端模組；套用 Skill 時必須先從 repository 找到真實名稱，不得把佔位符建立成目錄。模組責任與開發 Gate 見 `docs/analysis/framework-standards/00-development-readiness.md`。

跨層契約、`ResponseBodyDto<T>`、OpenAPI、繁中 metadata、MyBatis／Flyway、Docker health check 及前端驗證方式，以 `skills/start-insurance-project/`、`skills/enforce-mybatis-three-layer/` 與 `skills/enforce-code-writing-standards/` 為建立及檢查入口；建立新專案時仍須依實際 repository 重新確認版本、模組與供應鏈安全性。

後端採 package-by-feature 三層架構，SQL 統一放在 `<backend-module>/src/main/resources/mapper/<feature>/*Mapper.xml`；Java Mapper 只保留 method contract。固定代碼、繁中說明與固定錯誤訊息集中於領域 enum，不得在各層重複硬編碼。

## 規範分工

| 文件 | 責任 |
|---|---|
| `AGENTS.md` | 全專案權威規範：語言、證據、技術契約、分析／實作邊界及 Skill 設計。 |
| `.github/copilot-instructions.md` | GitHub Copilot 每次工作必須立即遵守的精簡指令。 |
| `skills/start-insurance-project/SKILL.md` | 保險開案及能力路由，不重複各專項 Skill 的流程。 |
| `skills/enforce-mybatis-three-layer/SKILL.md` | MyBatis 功能分層、依賴方向、SQL 與交易邊界的強制規則及檢查。 |
| `skills/enforce-code-writing-standards/SKILL.md` | Java、MyBatis XML、Vue、TypeScript、SCSS、設計模式、測試及文件撰寫標準與掃描。 |
| `skills/design-pattern-guide/SKILL.md` | 依真實變化點選擇、套用與 review Java、Spring、MyBatis、Batch、Vue 及保險領域設計模式。 |
| `skills/<name>/SKILL.md` | 單一可重複執行的工作能力與輸出格式。 |
| `skills/start-insurance-project/references/` | 保險領域、技術棧、既有專案慣例與分析產物規格。 |

## 目錄結構

```text
.
├── AGENTS.md
├── README.md
├── compose.yaml
├── create-api/
├── create-batch/
├── create-web/
├── .agents/
│   └── skills/<name> -> ../../skills/<name>
├── .github/
│   ├── copilot-instructions.md
│   ├── dependabot.yml
│   └── workflows/ci.yml
├── docs/
│   └── analysis/
│       ├── framework-standards/
│       │   ├── 00-development-readiness.md
│       │   └── 01-exception-handling.md ～ 07-testing-strategy.md
│       └── <domain>/<feature>/
└── skills/
    ├── start-insurance-project/
    │   ├── SKILL.md
    │   ├── agents/openai.yaml
    │   └── references/
    │       ├── analysis-artifacts.md
    │       ├── insurance-domain.md
    │       ├── java-mybatis-vue-stack.md
    │       └── project-conventions.md
    ├── enforce-mybatis-three-layer/
    │   ├── SKILL.md
    │   ├── agents/openai.yaml
    │   ├── references/package-layout.md
    │   └── scripts/check_layers.py
    ├── enforce-code-writing-standards/
    │   ├── SKILL.md
    │   ├── agents/openai.yaml
    │   ├── references/writing-standards.md
    │   ├── references/skill-workflow-standards.md
    │   ├── scripts/check_writing_standards.py
    │   ├── scripts/check_workflow_consistency.py
    │   ├── scripts/check_skill_portability.py
    │   ├── scripts/test_check_workflow_consistency.py
    │   └── scripts/test_check_skill_portability.py
    ├── implement-full-stack-feature/
    ├── fix-full-stack-bug/
    ├── review-generated-code/
    ├── release-with-pr/
    ├── diagnose-deployment/
    ├── design-pattern-guide/
    │   ├── SKILL.md
    │   ├── agents/openai.yaml
    │   └── references/pattern-catalog.md
    ├── insurance-requirement-modeler/
    ├── insurance-interface-mapper/
    ├── insurance-reconciliation-analyzer/
    ├── legacy-code-explainer/
    ├── business-rule-extractor/
    ├── spec-generator/
    ├── impact-analysis/
    ├── test-case-generator/
    ├── java-code-analysis/
    ├── sql-analyzer/
    ├── java-refactor/
    ├── liberty-debugger/
    ├── svn-review/
    └── plan-project-creation/
```

每個 Skill 目錄至少包含 `SKILL.md` 與 `agents/openai.yaml`。

## 本 repository 實作層

前端程式依 feature 放置：

```text
create-web/src/
├── features/<feature>/
│   ├── api/
│   ├── types/
│   └── views/
└── shared/
    ├── api/
    └── types/
```

只有跨兩個以上 feature 且責任一致的程式才能進入 `shared/`。

表單欄位外框由 `FormField.vue` 共用；資料庫代碼下拉由 `CodeDefinitionSelect.vue` 共用，統一顯示「代碼｜中文」。目前客戶類型、國籍、居住國家、郵遞區號、職業、資金來源、投保目的與保單幣別皆使用相同元件。

「保單登打新增」採十頁條件式登打：受理與通路、契約關係人、投保內容、受益人、健康告知、聲明與簽署、首期保費授權、共同行銷同意、投資風險適合度及附件資料。通路下拉由 `new-contract / channel_code` 欄位代碼設定提供，後端於正式建立案件前再次驗證代碼仍有效；前端不得維護固定選項或中文對照。保險商品下拉由 `insurance_product_definition` 商品定義檔提供；選定商品後由後端決定主／附約、傳統型壽險／投資型、幣別及投保限制，前端不得另行指定商品類型。首期保費授權頁必須直接登打授權書檔名與受控檔案參照，並同步列入附件清單。共同行銷頁只在適用案件啟用且「不同意」不得阻擋投保；投資型案件未完成適合度、風險揭露及文件交付不得送件。

動態代碼由共用 `CodeDefinitionCatalog` 統一檢核。業務 Service 以一次 `requireActiveCodes(...)` 宣告本次操作使用的群組、欄位和值；不為每個代碼欄位重複建立 `if` 或專屬錯誤。群組與欄位完全沒有設定資料時回傳 `COD-5001`，訊息包含「未建立代碼對照表：對應代碼群組 `{group}`、代碼欄位 `{field}`」；對照表存在但代碼空白、不存在、停用或不在有效期間時回傳 `COD-4001`。

完整銀行帳號或信用卡號只送至 `/api/v1/new-contract/payment-instruments/validate` 做格式檢核與不可逆代碼化；正式要保資料與覆核內容僅保存 Token、遮罩值及驗證狀態，不保存完整號碼、CVV、PIN，也不得輸出至 log。附件資料只保存受控 DMS／物件儲存參照及完整性 metadata，檔案內容不直接存入業務 JSON。

前端導覽由 `create-web/src/router/index.ts` 集中管理，使用 Vue Router history mode。路由名稱、URL、頁面標題及側邊選單項目共用同一份定義；Nginx 以 `try_files ... /index.html` 支援直接開啟及重新整理深層網址。

要保系統提供 `/code-definitions` 的唯讀「Code Definitions 代碼定義」頁面，依代碼群組與欄位查詢資料庫目前生效的動態代碼及繁體中文說明；畫面不另行維護代碼對照。

`customer-kyc / occupation_code` 採用衛生福利部 TW Core IG 的「臺灣壽險公會傷害保險個人職業分類表」CodeSystem `2023-06-01`，保存 1,324 筆 8 碼代碼、繁體中文名稱、大分類、中分類、工作性質及來源版本。來源未提供英文名稱，因此英文欄位維持 `NULL`，不得自行翻譯；客戶職業選單以「代碼｜繁體中文」顯示。

國籍與居住國家採中華郵政國外郵政國名／地區名中英文對照，保存 169 筆二碼代碼；聯絡地址採中華郵政 368 筆前三碼郵遞區號；保單幣別目前依系統實際支援範圍提供 `TWD｜新臺幣` 與 `USD｜美元`。Code Definitions、客戶建立及保單登打畫面的動態代碼欄位皆以資料庫回傳的「代碼｜中文」下拉選單呈現，英文名稱獨立顯示或保存。

客戶類型主檔只保存一碼：`1｜自然人（PERSON）`、`2｜公司（ORGANIZATION）`，英文識別與中文說明由 `new_contract.code_definition` 管理。國家 `TW` 與幣別 `TWD` 等正式標準代碼不縮碼，但輸入畫面必須使用代碼定義下拉選單顯示中文。

全域視覺樣式集中於 `create-web/src/shared/styles/style.scss`，統一維護色彩、斷點、頁面寬度、查詢列比例、頁籤高度、選單、表單控制項與按鈕的長寬高及狀態訊息；feature-specific 樣式只保留業務專屬版面，不得覆寫共用控制項尺寸或重新定義第二份全域設計 token。登打分頁、客戶類型及覆核分類等卡片式選擇一律使用 `SectionTabNavigator.vue`。

前端 JSON 寫入統一使用 `shared/api/apiClient.ts` 的 `jsonRequest`，不得在 feature 重複設定 `Content-Type` 與 `JSON.stringify`；清單空狀態使用 `shared/utils/pagination.ts` 的 `createEmptyPageResult`，頁面成功／錯誤提示使用 `StatusMessage.vue`。錯誤提示由共用元件提供 `role="alert"`，不得在各頁重複維護可及性屬性。

按鈕依動作語意固定使用共用樣式：查詢、送出及排入作業使用青綠實心 `primary-button`；重新整理、查看、清除、取消及頁面導覽使用不填色的青綠外框 `secondary-button`；承保撤回固定使用藍色實心 `reversal-button`；刪除等不可逆危險動作才使用紅色 `danger-button`。feature scoped 樣式不得覆蓋這些語意顏色。

查詢按鈕文字固定為「查詢＋功能名詞」，例如「查詢保單、查詢客戶、查詢照會單」；不得使用「查詢影響、取得資料、載入案件」等非功能名詞 wording。「重新整理」只重新載入目前清單，不代替查詢動作。

前端採裝置無關的 Responsive Web Design：所有裝置使用同一份 route、Vue component、DOM、API 與業務功能，只依 viewport 可用空間自動重排。禁止 user-agent／裝置型號分支或手機專用頁。頁面至少支援 320px viewport，不得產生整頁水平捲動；空間不足時表單改為單欄，導覽、頁籤與寬表格只在自身容器內橫向捲動。交付前以 320×568、390×844 與桌面 viewport 驗證相同功能。

瀏覽器渲染入口由 `create-web/index.html` 統一設定繁中語系、UTF-8、device-width viewport、初始縮放、theme color 與 `viewport-fit=cover`。共用 layout 使用 dynamic viewport height 與 safe-area inset 適應瀏覽器可用區域，同時保留使用者縮放能力。

## 核心 SA 流程

核心流程分階段執行，不自動一路推論到底：

```text
legacy-code-explainer
        ↓
business-rule-extractor
        ↓
spec-generator
        ↓
impact-analysis
        ↓
test-case-generator
```

| Skill | 主要用途 | 預設產物 |
|---|---|---|
| `legacy-code-explainer` | 解讀舊 Java、COBOL、AS400、Batch、Copybook 與 record layout。 | `01-legacy-explanation.md` |
| `business-rule-extractor` | 萃取核保、保單、給付、費率、資格、狀態及 validation 規則。 | `02-business-rules.md` |
| `spec-generator` | 產生繁中流程、欄位、API、狀態、權限與資料異動規格。 | `03-specification.md` |
| `impact-analysis` | 分析 caller、DB、SQL、DTO、UI、JSP、Batch、Report、Interface、測試與部署影響。 | `04-impact-analysis.md` |
| `test-case-generator` | 建立 JUnit、integration、SIT、UAT 與規則追溯矩陣。 | `05-test-cases.md` |

產物依任務實際名稱保存：

```text
docs/analysis/<domain>/<feature>/
├── 01-legacy-explanation.md
├── 02-business-rules.md
├── 03-specification.md
├── 04-impact-analysis.md
└── 05-test-cases.md
```

`<domain>/<feature>` 由實際領域與功能決定，不使用固定範例名稱。不適用的階段可以省略，但必須記錄原因。

## 按需專項能力

| Skill | 使用情境 |
|---|---|
| `java-code-analysis` | 追 Java 執行路徑，定位 Null、ArrayIndex、錯誤分支、transaction 與 exception 根因。 |
| `sql-analyzer` | 分析 SQL、MyBatis mapping、欄位容量、DECIMAL、index、lock、affected rows 與 Flyway。 |
| `enforce-mybatis-three-layer` | 建立、重構或檢查 package-by-feature 的 Controller、Service、Mapper 目錄與依賴。 |
| `grill-me` | 以一次一題的方式檢驗計畫與架構決策；跨 feature 時自動使用 `improve-codebase-architecture` 焦點。 |
| `design-pattern-guide` | 新增抽象、擴充核保規則、整合外部系統、重構條件分支或 review 架構時，選擇最小可行模式並避免過度設計。 |
| `java-refactor` | 以 characterization test 保護行為後，小步拆解舊 Java 與複雜 if/else。 |
| `liberty-debugger` | 診斷 Liberty、WAR、JNDI、Servlet、classloading、TLS 與 datasource。 |
| `svn-review` | 唯讀比對 SVN revision、branch、mergeinfo、release scope 與跨層風險。 |

專項 Skill 只在需要時插入核心流程，不要求每次全部執行。

## 可執行交付流程

下列 orchestrator Skills 將既有單一能力組成可驗證流程；細部規則仍由被路由的專項 Skill 與 `AGENTS.md` 管理，避免重複維護。

跨 feature、新增共用 abstraction、移動代碼／狀態／metadata／授權所有權或改變依賴方向時，`implement-full-stack-feature` 必須在修改產品程式前先使用 `grill-me` 的 `improve-codebase-architecture` 焦點完成 Architecture Gate。訪談一次只確認一項決策，並以實際 repository 證據固定模組所有權、application contract、依賴圖、ArchUnit 規則及本階段排除項；單一 feature 內且不改契約的局部修復不觸發此 Gate。

流程與技術 Skill 只保存可跨功能重複使用的步驟及契約。`<feature>`、`<resource>`、`<Feature>` 等為待替換佔位符；專案中不存在的 Store、類別、API、資料表、錯誤碼或畫面不得因範例而建立。只有兩個以上實際功能具相同責任時才提取共用元件，無法共用的業務邏輯留在所屬 feature 或由正式需求定義。

| Skill | 使用情境 | 主要完成條件 |
|---|---|---|
| `implement-full-stack-feature` | 使用者明確要求新增或完成資料庫到 UI 的保險功能。 | 跨層契約一致，測試、架構掃描與建置有可重現證據。 |
| `fix-full-stack-bug` | 已要求修復跨資料庫、API、狀態或畫面的可重現缺陷。 | 根因有證據、最小修復完成，原案例與鄰近行為通過回歸。 |
| `review-generated-code` | 唯讀審查 AI 產生程式、diff、commit、branch 或 PR。 | findings 具檔案行號、觸發條件、後果與最小修正方向。 |
| `release-with-pr` | 明確要求 commit、push 或建立以 `main` 為目標的 PR。 | 範圍、驗證、branch、commit、push、PR 與 CI 狀態皆可追溯。 |
| `diagnose-deployment` | Docker、Northflank、Flyway、health、API 或部署後 UI 異常。 | Git、image、設定、DB、服務與瀏覽器證據指向第一個失敗邊界。 |

推薦依任務使用單一入口：功能開發使用 `implement-full-stack-feature`；缺陷先以 `fix-full-stack-bug` 證明根因；交付前以 `review-generated-code` 做唯讀檢查；只有收到發布授權後才使用 `release-with-pr`。部署異常獨立使用 `diagnose-deployment`，確認需修改程式後再路由到修復流程。

## 保險業務建模能力

| Skill | 使用情境 | 參考框架 |
|---|---|---|
| `insurance-requirement-modeler` | 沒有舊程式的新需求；建立角色、能力、流程、案件、決策、資料與驗收條件。 | ACORD、BPMN、CMMN、DMN、FIBO |
| `insurance-interface-mapper` | 固定長度檔、CSV、XML、JSON、MQ、API、主機、銀行及交易夥伴欄位 mapping。 | ACORD、ISO 20022、內部 canonical model |
| `insurance-reconciliation-analyzer` | 保單、收費、退款、理賠、佣金、銀行及日終批次的筆數金額對帳與重跑。 | Control totals、idempotency、replay／reversal controls |

框架使用原則：

- ACORD 用於保險能力、詞彙及交換訊息對照；未取得正式版本與授權時不宣稱相容。
- BPMN 用於固定流程；CMMN 用於順序會隨案件資料及人工判斷改變的核保、理賠與覆核；DMN 用於資格、費率、核保及給付決策。
- ISO 20022 只在收款、扣款、退款與給付金融訊息介接時使用。
- FIBO 用於詞彙及資料語意，不直接取代 MySQL schema。

## 開案與一般規劃

| Skill | 使用情境 |
|---|---|
| `start-insurance-project` | 啟動或重新設計 Java/MyBatis/Vue/Docker 保險專案，建立領域語言、跨層契約與能力路由。 |
| `plan-project-creation` | 規劃非保險或尚未決定技術棧的一般新專案。 |

不另建立 `legacy-to-spec`、`insurance-code-analyzer` 或 `change-impact-analyzer` 等重複組合 Skill；由開案 Skill 串接單一責任能力。

## 證據規則

- `Confirmed`：程式、SQL、設定、runtime evidence 或正式來源直接證明。
- `Inferred`：流程高度暗示但證據不完整。
- `Unknown`：缺少被呼叫程式、Copybook、資料表、設定或業務決策。

只有 `Confirmed` 可直接描述目前實作行為。正式需求代表預期行為；程式與 SQL 代表目前行為；真實 schema 代表資料契約；測試代表既有驗證意圖。來源矛盾時建立 gap，不自行選一邊覆蓋。

## 分析與實作

分析、規格、影響評估及測試設計預設唯讀。只有使用者明確要求實作後，才進入：

```text
impact-analysis
        ↓
實作計畫
        ↓
java-refactor／功能修改
        ↓
test-case-generator
        ↓
完整驗證
```

## 專案固定契約

- 所有業務應用 API 成功、錯誤、刪除及未分類例外都使用 `ResponseBodyDto<T>`；health、OpenAPI、串流與外部協定只有明確 allowlist 才可例外。
- Database、Entity、Create/Update Request、Query Response、OpenAPI、frontend type 與 UI metadata 維持唯一契約。
- 固定封閉狀態使用正式代碼 enum；資料庫動態代碼維持 `String` 並由後端回傳繁中說明。
- 固定 enum 同時保存 `code` 與繁中 `description`，並提供嚴格 `fromCode`；前端、SQL 與各層不得再維護第二份對照。
- 保全／契約變更的 `p` 顯示為「受理中」；其他保險領域不得未確認就沿用。
- 動態詳細畫面使用後端繁中 metadata，採一格一欄的 label + value 顯示。
- 金額使用 MySQL `DECIMAL`／Java `BigDecimal`；前端不使用浮點數重算正式金額。
- Flyway migration 只向前演進；已發布 migration 與 checksum 不可修改。
- Docker、API、資料庫與 Vue UI 必須做端到端驗證，不以單一 build 成功代替。

## 使用 GitHub Copilot

GitHub Copilot 會使用 `.github/copilot-instructions.md`。可在 Copilot Chat 回答的 References 清單確認是否載入。

建議提示：

```text
請先讀取 AGENTS.md、README.md、.github/copilot-instructions.md，依任務載入對應 SKILL.md。所有分析使用繁體中文，先產出證據文件，不要修改產品程式。
```

開案提示：

```text
使用 $start-insurance-project，以 Java、MyBatis、Docker、Vue 3、TypeScript 規劃保險專案，先建立第一條可驗證的垂直流程。
```

## 新增或更新 Skill

1. 依 `AGENTS.md` 確認能力邊界，避免與既有 Skill 重複。
2. 使用 skill-creator 的 `init_skill.py` 建立標準骨架。
3. 完成 `SKILL.md`、`agents/openai.yaml` 與必要 resources。
4. 同步更新本 README 的目錄與能力清單。
5. 驗證每個 Skill：

```bash
python3 "${CODEX_HOME}/skills/.system/skill-creator/scripts/quick_validate.py" skills/<skill-name>
```

若執行環境缺少 `PyYAML`，先回報環境限制；不得宣稱官方驗證器已通過。

本機首次執行可使用 repository 固定的治理驗證環境：

```bash
python3 -m venv .venv-governance
.venv-governance/bin/pip install -r requirements-governance.txt
.venv-governance/bin/python "${CODEX_HOME}/skills/.system/skill-creator/scripts/quick_validate.py" skills/<skill-name>
```

修改 Workflow、README 或 Skills 後，另執行一致性檢查，避免路由、目錄、frontmatter、`agents/openai.yaml`、文件連結或禁止條款漂移：

```bash
python3 skills/enforce-code-writing-standards/scripts/check_workflow_consistency.py .
python3 skills/enforce-code-writing-standards/scripts/check_skill_portability.py .
python3 -m unittest discover -s skills/enforce-code-writing-standards/scripts -p 'test_*.py'
python3 scripts/check_supply_chain.py .
python3 -m unittest discover -s scripts -p 'test_*.py'
```

## 本 repository 三模組建置與啟動

目前 root `pom.xml` 聚合 `create-api` 與 `create-batch`，前端為具 `package-lock.json` 的 `create-web`。真實驗證命令如下；可搬移 Skill 中的 `<backend-module>` 等佔位符只描述目標專案，不是本 repository 的執行路徑。

```bash
cd create-api && ./mvnw verify
cd create-batch && ./mvnw verify
cd create-web && npm ci && npm run test:ci && npm run build
cd create-web && npm audit --audit-level=high
docker compose up --build mysql api web
```

批次按工作需求執行，不隨常駐服務自動啟動：

```bash
docker compose --profile batch run --rm batch --spring.batch.job.name=<已實作的Job名稱>
```

第一條業務規格已建立為「批次承保作業」：`create-api` 的 Flyway 建立 `new_contract` 要保、核保、照會、規則結果、稽核與 outbox，並以 `main.policy_contract` 作正式保單寫入邊界；`create-batch` 執行基本檢核，有問題建立照會，全部通過才承保。完整規格見 `docs/analysis/new-contract/underwriting/00-requirements.md`。

目前已完成本機開發用的自然人客戶調整（建立與修改）、保單登打、首期保險費收款與銷帳、批次承保作業排程與紀錄查詢、核保照會單查詢與 PDF，以及未生效保單承保撤回 API／畫面。客戶身分證、聯絡方式與地址採 AES-GCM 加密，身分證另存不可逆雜湊供查重；修改送審在加密覆核 payload 保存 `before`／`after` 快照，核准後更新原始正式資料，不為每次欄位異動另建重複歷程資料。

本機啟動前複製 `.env.example` 為 `.env`，將 `PII_ENCRYPTION_KEY` 換成至少 24 字元的隨機密鑰；`.env` 已排除版本控制。測試入口為 `http://localhost:5173`，API 為 `http://localhost:8082`，MySQL 為 `127.0.0.1:3308`。

### 網站資料庫 migration

網站目前以 Flyway V17 為升級起點，V18～V37 保留原始內容與 checksum；不得直接修改這些已曾發布的 migration。V38 會清除 V30 建立的 `LOCAL_TEST_DATA / TEST-NC-*` 本機測試案件，V39 則保留目前 `main` 分支後端仍在使用的 `request_status`、`execution_status`、`PERSON` 與 `ORGANIZATION` 契約。

執行 Flyway 前，migration 帳號必須已可存取 `new_contract`、`main` 與 `customer` schema。若 `main` 尚未建立，V2 會回報 `ERROR 1049 Unknown database 'main'`；若 migration 帳號不能執行既有權限設定，V8 會回報 `ERROR 1410 You are not allowed to create a user with GRANT`。託管平台應由管理者先建立 schema 與授權，不得使用一般應用程式帳號臨時執行管理員 SQL。

部署前先備份資料庫並確認 V17 歷程全部成功；部署後執行：

```sql
SELECT installed_rank, version, description, success
  FROM new_contract.flyway_schema_history
 ORDER BY installed_rank DESC
 LIMIT 5;

SELECT COUNT(*) AS local_test_case_count
  FROM new_contract.insurance_application
 WHERE source_system = 'LOCAL_TEST_DATA'
   AND application_no LIKE 'TEST-NC-%';
```

驗收結果必須為最新版本 V39 且 `success = 1`、`local_test_case_count = 0`，並確認 `/actuator/health` 回傳 `UP`。若歷程存在失敗版本，先查明最底層 `SQL State`、`Error Code` 與失敗 statement；不得直接以 Flyway repair 掩蓋部分完成的 MySQL DDL。
### Northflank MySQL 連線

`create-api` 可直接連線 Northflank MySQL Addon，且不需要把資料庫密碼寫入 image、Git 或部署命令。先在 Northflank 建立 MySQL Addon，再以 Secret Group 連結該 Addon，並把 Addon 輸出的 secret 設為下列 alias 後套用至 Spring Boot Service：

| Spring Boot 環境變數 | Northflank Addon secret | 必填 | 用途 |
|---|---|---:|---|
| `MYSQL_JDBC_URI` | JDBC URI | 是 | MySQL JDBC 連線字串；優先於本機 `DB_URL`。 |
| `MYSQL_USERNAME` | Username | 是 | 應用程式與預設 Flyway 帳號。 |
| `MYSQL_PASSWORD` | Password | 是 | 應用程式與預設 Flyway 密碼。 |
| `PII_ENCRYPTION_KEY` | 自訂 Secret | 是 | 至少 24 字元的個資加密密鑰，不得使用本機範例值。 |
| `DB_MIGRATION_USER` | 自訂或 Addon 帳號 | 否 | 只有需要分離 DDL 權限時設定。 |
| `DB_MIGRATION_PASSWORD` | 自訂或 Addon 密碼 | 否 | 與獨立 migration 帳號成對設定。 |
| `DB_POOL_MAX_SIZE` | 自訂值 | 否 | Hikari 最大連線數，預設 `8`，須低於 Addon 方案連線上限。 |

Northflank Service 的容器連接埠維持 `8080`；若平台注入 `PORT`，Spring Boot 也會自動採用。部署完成後以 `/actuator/health` 驗證應用程式及資料庫健康狀態。應用程式優先順序為 `MYSQL_JDBC_URI`、`DB_URL`、本機預設 URL，因此既有 Docker Compose 不需修改。

正式環境只應連線 Addon 的內部 endpoint。只有從本機或外部工具維護資料庫時才使用公開 endpoint，並依 Northflank 要求啟用 TLS；不得把公開連線資訊保存於 repository。

本機畫面包含：

| 功能 | API | 說明 |
|---|---|---|
| SQL 欄位資料字典 | `GET /api/v1/metadata/sql-fields` | 回傳所有 SQL 實體的 `tableName`、`columnName`、API 欄位名及繁體中文名稱；與 `code-definition` 動態代碼 API 分離，前端不得另建欄位對照表。 |
| 自然人客戶調整 | `GET /api/v1/customers/{customerId}/edit`、`PUT /api/v1/customers/{customerId}` | 授權解密既有資料供回填；修改送審保存加密前後快照，核准後以版本鎖更新主檔、聯絡、地址與 KYC。 |
| 客戶資料建立 | `POST /api/v1/customers` | 單一交易寫入客戶、證件、聯絡、地址、KYC、同意及稽核，不另寫姓名歷程。 |
| 客戶完整查詢與刪除 | `GET /api/v1/customers/{customerId}`、`DELETE /api/v1/customers/{customerId}` | 完整查詢會留下敏感存取稽核；刪除送覆核並於核准後將主檔邏輯停用為 `INACTIVE`，不物理刪除客戶與稽核資料。 |
| 保單登打 | `POST /api/v1/new-contract/applications` | 建立要保案件與首期應繳。 |
| 首期保險費收款與銷帳 | `GET .../initial-premium`、`POST .../remittance-slips` | 查詢應收後由「新增送金單」登錄繳費憑證及實收金額並送覆核；核准後才建立送金單、比對應收與實收並決定是否完成銷帳。舊路徑 `POST .../initial-premium-payments/reconcile` 與 `POST .../remittance-slips/match` 暫保留相容。 |
| 核保照會單 | `GET .../underwriting-inquiries/{query}`、`GET .../{query}/pdf` | 依照會單號或要保書號碼顯示核保未通過項目，並產生繁體中文 PDF。測試資料為 `DEMO-INQ-001`。 |
| 批次承保作業 | `POST .../underwriting-batch/requests`、`GET .../executions` | 排入每日 21:00 批次並查詢執行紀錄。 |
| 核保審查作業 | `GET .../underwriting-reviews`、`GET .../{query}`、`POST .../decisions` | 先列出要保作業受理檔中 `NS` 照會結束／待核保審查案件；點選後以彈跳視窗檢視資料並將核保結果送覆核。 |
| 承保撤回 | `GET .../preview`、`POST .../policy-reversals` | 僅允許未生效案件，使用版本及確認 token 防止誤刪。 |

上述仍是開發基線，不包含正式商品費率、外部身分驗證、AML／PEP 名單服務、IAM 權限、HSM/KMS 密鑰管理與完整批次物化，因此不可直接上線。

## SSO 授權邊界

`create-api` 的固定成功訊息統一由共用 `ApiSuccessCode` enum 管理，每個訊息都有唯一 `{模組}-{四位數字}` 編號與繁中 `message`。Controller 只能呼叫 `ResponseBodyDto.success(ApiSuccessCode, data)`，不得直接放成功訊息字串；成功回應同時提供 `successCode` 與既有 `message`，錯誤回應仍使用 `errorCode`／`errorMessage`。

公開測試站設定 `AUTH_MODE=demo` 時會提供不含個資的固定 `demo-user` 測試身分，讓所有 Controller 仍維持同一份 JWT principal 契約。應用程式在未設定時安全預設為 `AUTH_MODE=sso`，未知模式會拒絕啟動，不再自動降級成 Demo；Demo 模式只供展示／開發環境使用，不代表公司 SSO 已完成。

本機 Compose 預設同樣使用 `AUTH_MODE=sso`，登入者只取自統一入口 JWT `sub`。本機 Mock SSO 預設簽發 `sub=developer`，V50 只向前建立同名授權主檔並指派 `ADMIN`、`REVIEWER`、`MAKER`；V51 另建立 `sso-admin`、`sso-maker`、`sso-reviewer`，各自只授予對應單一角色，供入口切換身分驗證。若正式 IdP 使用其他 `sub`，必須先以授權管理流程建立同值使用者，不得由前端改名或自動取得 Demo 權限。

本機 `docker/mysql/init/00-create-schemas.sql` 會預建 `new_contract`、`main`、`customer`，並授予 migration 帳號建立 schema 物件及執行 V8/V9 權限細分所需的 `GRANT OPTION`；此高權限只適用隔離的 Docker 資料庫，正式環境應使用獨立 migration 帳號與受控部署流程。

Northflank 的 `a-linlin/create-api` 是 `https://p01--create-web--kkj9gmg9xdcp.code.run/` 對應的公開測試 API，必須明確保留 `AUTH_MODE=demo`。變更 Northflank combined service 時，`runtimeEnvironment` 會整組取代，更新前必須先保留既有資料庫連線與加密密鑰設定，不得只送單一環境變數。部署後依序確認 `/api/auth/me` 回傳 `200` 與 `demo-user`、`/api/v1/reviews` 回傳 `200`，並以瀏覽器直接開啟 `/reviews`，確認沒有登入重新導向循環。前端路由守衛只有在 `/api/auth/me` 明確回傳 401 或 403 時導向統一入口；部署重啟期間的 502／503 或瀏覽器網路失敗必須保留目前 route，交由頁面顯示服務暫時無法使用，不得導回同源首頁形成重新導向迴圈。

正式環境必須設定 `AUTH_MODE=sso`，此時 `create-api` 的 `/api/**` 只接受 `SSO_ACCESS_TOKEN` HttpOnly Cookie 中的 RS256 JWT。後端會透過 `SSO_JWK_SET_URI` 驗證簽章，並檢查 `SSO_ISSUER`、有效期限及 `aud=NEW_CONTRACT`；未通過一律回傳 `401`。前端啟動及換頁會呼叫 `/api/auth/me`，未登入時依 `VITE_PORTAL_URL` 返回統一入口；正式環境未設定、設定格式無效，或誤設為同一公開主機的 `:5174` 時，皆維持同源 HTTPS。本機以 HTTP 從新契約開發埠 `5173`（備用 `5176`）啟動且未設定 `VITE_PORTAL_URL` 時，會保留目前 hostname 並自動導向 `5174`，例如 `localhost:5173` 導向 `localhost:5174`、區網 IP 亦維持同一 IP，避免未登入時重新載入自己形成閃爍；仍可用 `VITE_PORTAL_URL` 明確覆寫。本機 Compose 已設定 `host.docker.internal` 讀取入口 JWKS。

V45 建立 `app_user`、`app_role`、`screen_permission`、使用者角色及角色畫面關聯檔。`/authorization` 主頁只顯示使用者授權清單，新增使用者、角色指派與角色畫面權限共用彈跳視窗；只有 `ADMIN` 可呼叫管理 API。只有具有有效 `REVIEWER` 角色的人員可呼叫覆核清單、明細、核准及退回 API，不能只靠前端隱藏按鈕。`/reviewers` 與 `/api/v1/authorization/reviewers` 提供覆核人員查詢、新增、修改及刪除；新增時從既有使用者選取並掛上 `REVIEWER`，不建立重複主檔，刪除只解除 `REVIEWER` 角色並保留帳號及其他角色。查詢 SQL 及新增、修改、刪除 Service 都以目前 JWT `sub` 排除本人；Maker 與 Checker 相同時，覆核決策仍由 Service 再次拒絕。使用者、角色、覆核人員及畫面權限異動會與正式授權寫入同一交易的 `authorization_audit_event`。

全站頂端列使用既有 `/api/v1/authorization/me` 共用快取顯示目前使用者帳號與繁中角色名稱；角色名稱由 `authorization.application.SystemRole` 固定 enum 回傳，前端不建立第二份角色翻譯表。其他 feature 只能透過 `AuthorizationGuard` 執行角色檢查，不能引用授權模組的 domain、service 或 persistence。相同回應中的 `roleCodes` 與 `routeNames` 繼續作為權限判斷契約，顯示文字不得取代後端授權檢核。

## 要保作業 Maker-Checker 覆核

所有會修改正式資料的操作先建立 `business_review_case`，核准前不呼叫原業務 Service。覆核工作台 `/reviews` 統一處理客戶建立、客戶修改、客戶刪除、保單登打、保單號碼編發、承保撤回、批次承保、核保決定及首期保費資料。點選任何案件都開啟同一個 `ReviewSnapshotDialog.vue`：有 `before／after` 時逐欄比較，只有一側時另一側顯示 `—`，既有平面 payload 視為異動後快照；不得依 `operationType` 再建立專用視窗。欄位中文只使用覆核明細 API 回傳、由 MySQL schema `COMMENT` 產生的 `fieldLabels`，前端不保存欄名對照。

所有後端跨模組依賴統一經由目標 feature 的 `application` package：`customer`／`newcontract` 只引用 `review.application` 的最小覆核契約，`review` 只引用 `authorization.application` 與 `metadata.application`，`inquiry` 只引用 `newcontract.application` 與 `codedefinition.application`。具體核准 handler 留在擁有業務 DTO 與 Service 的模組；`codedefinition` 已提升為頂層 feature，但既有 API path 與 `new_contract.code_definition` table 暫不變。`FeatureModuleBoundaryTest` 以 ArchUnit 鎖定所有 feature 只能引用對方 application contract、application contract 不依賴 framework、`common` 不反向依賴 feature，且頂層 feature 不得形成循環依賴。

批次承保作業畫面以「要保書號碼或正式保單號碼＋執行日」送覆核；核准後寫入 `underwriting_batch_request.requested_business_date`，排程請求狀態先記為 `W`（等待）。排程器每日 21:00（Asia/Taipei）啟動，只原子領取要保案件狀態為 `PW`、排程請求狀態為 `W`，且 `requested_business_date = 當日臺北日期` 的案件；領件後排程狀態改為 `P`（處理中）。案件必須已有要保人與被保險人、基本金額及日期有效、已於案件建立時固定正式保單號碼，且首期保險費已銷帳；全部通過時狀態改為 `S`（完成）並寫入正式保單主檔，任一條件未通過則改為 `R`（照會／退件）。過去的執行日不得新增，以免留下不會再被排程領取的資料。

要保作業契約狀態包含：受理時資料庫值為 `NULL`，承保並生效後為 `01`（有效），人工核保負向決行為 `13`（拒保）、`14`（延期）或 `15`（取消），保單送達後十天猶豫期內的變更為 `26`（猶豫期變更）。`NS` 固定表示要保作業受理檔的「照會結束／待核保審查」，核保審查清單只列出受理檔與核保案件皆為 `NS` 的資料；`DC` 拒絕承保映射為階段 `RS`／契約狀態 `13`，`PO` 延期承保映射為 `DS`／`14`，`CN` 取消申請映射為 `CS`／`15`。`26` 屬要保作業狀態，但不是核保結果，因此不列入核保審查結果選單。

要保流程階段的 API 與前端型別統一使用 `newContractStageCode`、`newContractStageNameEn`、`newContractStageDescriptionZhTw`。資料庫代碼定義統一放在 `new-contract / new_contract_stage_code`；核保、照會、公會索引與保單製發階段皆歸入這一個代碼欄位，每個階段提供兩碼代碼、完整英文名稱及繁體中文說明，舊的四組階段分類停用且不再出現在代碼定義查詢。批次只領取 `PW` 待發單案件，完成後將案件更新為 `PS` 保單製發完成，需退回處理時更新為 `PR`，因此 V23 的 `batch_stage_code` 第二套階段分類亦停用；`process_status_code` 仍獨立描述批次請求／執行本身的技術作業狀態。既有 v1 的 `applicationStatus`、`applicationStatusDescription`、`newContractStage`、`newContractStageDescription`、`currentStageCode`、`currentStageDescription`、`stageCode` 與 `stageDescription` 僅作棄用期相容輸出，新程式不得再引用。

要保流程階段不是獨立業務 Entity，不依階段建立 13 個資料模型；`insurance_application`、`underwriting_case`、`underwriting_inquiry`、`initial_premium_due` 等具有獨立資料表與生命週期的業務檔案，才各自建立 persistence Entity／Row Model。API Response DTO 與前端型別不得直接使用資料庫 Entity。

核保審查結果並非只有不承保。畫面依後端正式對照分成兩組：`SA` 標準承保、`RA` 加費承保、`EA` 除外承保、`CA` 條件承保與 `PA` 部分承保會往下進入承保流程，核保階段為 `AS`、契約狀態為 `01`；`PO` 延期、`DC` 拒保與 `CN` 取消不會進入承保流程。畫面不自行保存代碼表，而是由 `/underwriting-reviews/outcomes` 取得完整選項及繁中說明。

`business_review_case.review_status` 使用單碼：`P` 待覆核／處理中、`A` 覆核核准、`R` 覆核退回。只有 `A`、`R` 必須具備覆核人與覆核時間；`P` 不得先填覆核資訊。

所有正式業務表 DDL、查詢 API、業務清單與明細固定包含新增人員／時間、最後修改人員／時間、覆核人員／時間；欄位為 `created_by／created_at／updated_by／updated_at／reviewer_id／reviewed_at`，尚未覆核時後兩欄為 `NULL` 且畫面顯示「尚未覆核」。

審核及業務查詢清單的操作欄固定置於第一欄；其後前三個資料欄位使用共用可排序表頭，預設第一個資料欄位升冪。每筆資料固定顯示為一列且欄位不換行，欄位超過可用寬度時只在表格容器顯示水平捲軸。共用分頁元件預設每頁 10 筆，可選 10／20／50／100 筆；切換頁碼、筆數或排序都由後端重新查詢，不得對分頁後的前端資料再次排序。此契約套用於覆核工作台、核保審查、保單資料查詢、客戶建立、承保撤回、核保照會單及代碼定義查詢。覆核工作台可用完整覆核編號、客戶 ID、要保書號碼、正式保單號碼或業務鍵查詢待覆核案件；客戶 ID 透過要保作業關係人檔關聯，不解密或掃描覆核 payload。切換覆核功能分類時，分類條件同時套用於後端 count 與分頁 SQL，不以目前頁面的資料做前端過濾。

具有查詢條件與結果清單的頁面統一使用 `QueryListPanels.vue`：查詢 Panel 與清單 Panel 固定為同層的兩個區塊，兩區都不得放在 Panel 外或互相包覆。

查詢 Panel 內統一使用 `QueryConditionForm.vue` 控制「查詢條件」標題、說明、欄位列寬度與間距；只有一個文字查詢條件時使用其封裝元件 `SingleQueryForm.vue`。單一選填條件不顯示序號或必填符號，留白時查詢完整清單。

所有資料查詢清單預設每頁 10 筆，使用共用 `PageNavigator.vue` 提供 10、20、50、100 筆選項；頁碼與每頁筆數必須送至後端，SQL 以 `LIMIT`／`OFFSET` 只回傳當頁資料，前端不得對完整資料集或後端已分頁資料再次切片。代碼下拉選單為維持既有 typed API 相容性可使用完整有效選項端點，但 `/code-definitions` 查詢頁固定使用分頁端點，不得一次載入全部職業代碼。

客戶摘要與覆核清單另提供選用的 cursor 模式：省略 `cursor` 時保留上述 page 契約，傳入空字串時從 cursor 第一頁開始，後續以回應的 `nextCursor` 查詢。cursor 模式分別固定使用唯一的 `customerId` 與 `reviewId` 排序，回應增列 `nextCursor`、`hasNext`，並將查詢條件摘要綁入 token；既有 page API client 與畫面不需改用 cursor，也不得在 token 保存可還原的個資查詢值。

客戶職業欄位使用共用 `CodeDefinitionAutocomplete.vue`；使用者輸入至少兩個字元後才搜尋，前端延遲 250ms 並取消舊請求，後端每次最多回傳前 20 筆符合的職業代碼。進入客戶建立頁時不得再預載全部 1,324 筆職業資料，且使用者必須從搜尋結果選取有效代碼。

一般資料建立與查詢使用不同 route；自然人客戶依業務要求使用 `/customers/new`「客戶資料調整」整合既有客戶查詢、帶入修改與新客戶建立，`/customers` 仍保留純摘要查詢入口。修改模式鎖定證件類型與證件號碼，所有變更送覆核後才更新正式資料。

客戶新增、完整查詢、修改與刪除共用同一個客戶資料彈跳視窗：新增模式每次以空白內容開啟、查詢及刪除模式全欄唯讀、修改模式只開放可異動欄位。視窗以 `v-for` 依控制項 metadata 產生欄位，所有欄位繁中名稱由 `/api/v1/metadata/sql-fields` 提供，前端不保存第二份欄名對照。刪除為 Maker-Checker 邏輯停用，核准前正式狀態不變。

保單登打與覆核工作台的多區段導航統一使用 `SectionTabNavigator.vue`，採「頁次＋功能名稱」卡片頁籤；窄畫面由頁籤導航本身水平捲動。覆核功能的英文 operation type 與繁中顯示名稱以後端 `ReviewOperationType` 為唯一資料字典來源，`/api/v1/reviews/operation-types` 提供前端對照；`ReviewOperationTabs.vue` 只以 `v-for` 呈現 API 資料，覆核工作台不得再建立第二份對照陣列。

承保撤回清單只列契約狀態 `01`（有效）的正式保單。送出後先建立 Maker-Checker 覆核案件；核准時保留正式保單主檔及其關聯資料，只將 `underwriting_case.contract_status_code` 由 `01` 更新為 `NULL`，並記錄覆核人、覆核時間與 append-only 撤回稽核，不再刪除正式保單或重設要保／核保階段。

V30 建立 `TEST-NC-0001`～`TEST-NC-0100` 與對應的 `TEST-UW-0001`～`TEST-UW-0100` 虛構案件，平均分布於 `AP／PW／NP／NW／NR／UW／US／NS／AS／RS／DS／CS／PS`，每個階段至少 7 筆，僅供本機及整合測試。

資料庫 migration 以英文 table／column 識別字維持跨系統契約，並以繁中 `COMMENT` 定義業務名稱。V21 補齊首期保費、送金單、銷帳與批次承保欄位；V43 再補齊目前 SQL 實體仍缺少的表名與欄位繁中 metadata。既有 migration 不回改 checksum，後續名稱調整一律以新的 forward-only migration 更新；前端顯示名稱改由 `/api/v1/metadata/sql-fields` 取得，不與 `code-definition` 混用。

`metadata` 模組執行時透過 MyBatis 查詢 MySQL `information_schema.columns`，直接以已完成 Flyway 的 schema `COMMENT` 作為繁中欄位名稱，並在第一次使用後建立不可變快取；repository 不保存衍生的 Java enum。無法由 `snake_case` 推算的 API payload 欄位只在 `create-api/src/main/resources/metadata/sql-field-aliases.json` 保存 `API field → schema.table.column` 結構映射，不得保存中文文案，別名仍使用其 SQL 欄位 `COMMENT`。正規化資料表若以同一儲存欄位承載多種邏輯欄位，使用不重複儲存資料的 virtual generated column 分別定義 SQL 欄位與繁中 `COMMENT`；不得將欄位名稱放入只供下拉選單使用的 `code_definition`。前端不得建立第二份對照；migration 後重新啟動 API 即會建立新快取。

本機 schema 更新後或提交前執行：

```bash
SQL_METADATA_MYSQL_HOST=127.0.0.1 \
SQL_METADATA_MYSQL_PORT=3306 \
SQL_METADATA_MYSQL_USER=<database-user> \
SQL_METADATA_MYSQL_PASSWORD=<database-password> \
python3 scripts/check_sql_field_metadata.py --mysql
python3 -m unittest scripts/test_check_sql_field_metadata.py
```

缺少繁中 `COMMENT`、仍含 `TODO／TBD／待補`、重複 SQL 欄位、找不到 override 欄位或 enum 未同步時，檢查必須失敗。CI 使用一次性 MySQL 跑完全部 Flyway 後檢查，不會連線或修改開發與正式資料庫。

| 邊界 | 責任 |
|---|---|
| Controller | 從已驗證 JWT 取得送審人，只呼叫 `ReviewService.submit`。 |
| `ReviewService` | 加密 payload、建立待審唯一鎖、強制 Maker 與 Checker 不同人，核准時在同一交易套用異動與稽核。 |
| 原業務 Service | 只負責核准後的客戶、要保作業、收費、批次或撤回正式異動。 |
| Interceptor／Filter | 適合補 requestId、登入身分與 HTTP context，不負責覆核決策。 |
| AOP | 可集中無敏感內容的 use-case 稽核樣板，不攔截 DTO 全文，也不取代顯式覆核 workflow。 |

待審防重使用 `pending_business_lock(function_code, unique_key)`；核准、退回時與案件狀態一起釋放。含個資或健康告知的 payload 使用 `PII_ENCRYPTION_KEY` 以 AES-GCM 加密，清單 API 不回傳 payload，只有明細 API 會解密供覆核人檢視。

## 招攬人員登錄字號

要保書登打的 `insuranceAgentCode` 採人身保險業務員登錄字號格式：選填，提供時須為 10 碼半形數字；API 接受 `null` 或空字串表示未填。前端使用文字欄位保留前導零，提供數字鍵盤及格式提示；後端 Request 驗證拒絕不合格式的值（HTTP 400）。資料庫仍保留原有容量，不改寫歷史資料。

格式來源：[壽險公會人身保險業務員變更登錄證字號作業辦法](https://www.lia-roc.org.tw/list_article?article_content=64)。此限制不代表登錄資格查核，也不推定產險、特殊編號的年度或次別範圍；既有不合格式的 API 輸入將不再接受。回歸測試：`InsuranceAgentCodeValidationTest`。

正式建立要保案件時，Service 會再次套用 DTO 的登錄字號格式檢核，涵蓋覆核核准與內部呼叫；不合格式時回傳 `REQ-4001`（HTTP 400），且不進行資料查詢或寫入。既有不合格式的待審案件亦會被拒絕，不自動改寫原值。

## MyBatis SQL Log 與敏感資料遮蔽

`create-api` 禁用 MyBatis 原生 `StdOutImpl` 與 Parameters log，避免繞過遮蔽直接輸出參數。需要診斷 SQL 時，由 `MaskedSqlLogInterceptor` 統一輸出 statement ID、保留 `?` 佔位符的單行 SQL，以及依欄位名稱處理後的參數；預設 logger 為 `debug`，可用 `MASKED_SQL_LOG_LEVEL=info` 關閉明細。

一般業務鍵沿用 POS 的前後段遮蔽方式；Email、電話與地址使用專用遮蔽。身分證號、加密內容、hash、付款 Token、覆核 payload、前後快照、健康告知明細、文件參照、出生日期、保費及保險金額等高敏感欄位完整輸出為 `[REDACTED]`。攔截器若無法解析參數，只記錄錯誤類型並繼續執行資料庫操作，不輸出例外訊息或原始物件。
