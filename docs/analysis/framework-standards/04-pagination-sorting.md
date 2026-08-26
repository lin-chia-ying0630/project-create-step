# 分頁與排序規範

## 分頁契約

列表 API 統一使用：

| 參數 | 型態 | 預設 | 限制 |
|---|---|---|---|
| `page` | integer | 1 | 從 1 起 |
| `pageSize` | integer | 20 | 一般查詢上限 100 |

回傳 `PageResult<T>`，至少包含 `items`、`totalItems`、`page`、`pageSize`、`totalPages`。若既有共用型別尚未提供某欄位，先完成唯一契約遷移，不在不同功能各建一份。

## 排序

格式為 `sort=<field>,asc|desc`。每個 API 依實際 response canonical field 建立 allowlist 並在 OpenAPI 列出；不得將使用者輸入直接以 `${}` 或字串拼入 `ORDER BY`。預設排序由該 feature 規格決定，共用文件不預設業務欄位。

## 後端實作

- 先搜尋現有分頁工具與 `PageResult`，可共用時直接使用。
- 不在規範強制 repository 尚未使用的分頁套件或假想 DAO／Mapper class。
- 資料查詢與 count 查詢使用相同條件，並對常用條件及排序建立適當索引。
- page、pageSize 與 sort 在進入 Mapper 前完成範圍及白名單驗證。

## 前端整合

- 使用專案實際存在的共用分頁、排序表頭與查詢 Panel 元件。
- URL query 是否作為狀態來源由 route 規格決定；不得另建第二份互相漂移的可變狀態。
- 一筆資料維持一列；寬表格只在表格容器內水平捲動，不造成整頁溢出。

## 大量資料

需要 cursor pagination、匯出或放寬上限時，另行定義權限、穩定排序鍵、next cursor、逾時與資源限制；不得只提高 `pageSize`。

## Cursor 相容契約

- 既有列表若已公開 page 分頁，cursor 以選用參數擴充：省略 `cursor` 時維持既有 `page` 行為，明確傳入空字串才代表 cursor 第一頁。
- cursor 模式使用穩定且唯一的排序鍵，Mapper 以 keyset 條件查詢 `pageSize + 1` 筆判斷 `hasNext`，不得再使用 OFFSET。
- cursor token 必須綁定頁次、`pageSize`、排序方向與查詢條件摘要；不得在 token 放入客戶 ID 查詢字串、證件號碼或其他可還原的敏感條件。
- 後續請求的查詢條件、筆數或排序與 token 不一致時回傳 HTTP 400，不得靜默改用第一頁。
- 相容型 `PageResult<T>` 可增列 `nextCursor` 與 `hasNext`；既有 `items`、`totalItems`、`page`、`pageSize`、`totalPages` 不得移除。
- 只有現有主鍵或索引可支援所選 keyset 排序時，才可不新增 migration；擴充其他排序鍵前先以查詢計畫確認並建立所需複合索引。
