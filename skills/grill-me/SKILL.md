---
name: grill-me
description: Run a one-question-at-a-time interview to stress-test a plan, design, or architecture decision before implementation. Use when the user invokes grill-me, requests an interactive decision gate, or a proposed implementation changes feature ownership, shared abstractions, or cross-module dependencies; do not use for ordinary single-feature implementation or review.
---

# Grill Me

以一次一題的決策訪談找出未解依賴、衝突與風險，直到使用者確認已達成共同理解。

## 執行方式

1. 先從 repository、schema、設定、測試與工具查證事實，不詢問可直接取得的資訊。
2. 建立決策樹，先處理會限制其他選項的前置決策。
3. 每次只提出一個需要使用者決定的問題；同時提供建議答案、主要理由與取捨。
4. 等待使用者回答後再進入下一題，不把沉默或模糊回覆視為同意。
5. 維護精簡決策紀錄，區分已確認決策、排除方案、風險、未知事項與本階段排除範圍。
6. 事實證據改變時重新開啟受影響決策，不以舊結論覆蓋新證據。
7. 使用者確認共同理解且另行授權實作前，只能分析與整理決策，不修改產品程式、資料庫或部署。

架構、模組邊界、所有權、共用抽象或依賴方向的訪談，完整讀取並套用 [references/improve-codebase-architecture.md](references/improve-codebase-architecture.md)。

## 決策紀錄

每次回答後維護下列最小狀態，不要求使用者重複已確認內容：

```markdown
## 決策狀態

- Confirmed：...
- Rejected：...
- Risks：...
- Unknown：...
- Out of scope：...
- Next decision：...
```

## 停止條件

- 尚有會改變結果的重要 `Unknown`：繼續一次一題訪談。
- 缺少只能由外部權責人提供的決策：標示阻擋，不代替權責人決定。
- 使用者確認共同理解：輸出可交給規格、規劃或實作 Skill 的決策摘要。
- 使用者未授權實作：到決策摘要為止，不直接修改產品內容。
