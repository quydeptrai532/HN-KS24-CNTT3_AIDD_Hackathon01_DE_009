# Implementation Plan (`stockroom-supply`)

## Step 1: Project Conventions, Specification, and Plan
- **Deliverables**: `docs/CONVENTIONS.md`, `docs/SPECIFICATION.md`, `docs/PLAN.md`.
- **Verification**: Review all business rules, edge cases, out-of-scope boundaries, and the custom insufficient-stock rule against Exam 09.

## Step 2: Feature 4.1 — Create Request `packSize` Fix, Month+Status Filter, and Approve
- **Backend**:
  - Enforce `quantity % material.getPackSize() == 0` in `IssueRequestService.createRequest` (`400`).
  - Add `month` (`YYYY-MM`) validation and `YearMonth` (both year and month) filtering in `IssueRequestService.listRequests` + `IssueRequestController.listRequests`.
  - Add `POST /api/requests/{id}/approve` in controller and `approveRequest` in service (`404`, `409` on non-`PENDING` or `neededDate < TODAY`, no stock check/deduction).
- **Frontend**:
  - Add month filter input (`<input type="month">`) alongside status filter in `App.jsx` and `fetchRequests({ status, month })` in `requestsApi.js`.
  - Add `Duyệt` button on `PENDING` requests calling `POST /api/requests/{id}/approve`.
- **Verification**:
  - Unit tests (`.\gradlew.bat test`) covering `packSize` rejection/acceptance, `month` + `status` filtering across years (`2025-12`, `2026-12`, `2027-01`), invalid `month=2026-13`, and `approve` rules (`neededDate == TODAY`, `neededDate < TODAY`, non-`PENDING`, `404`).
  - Live `curl.exe` + UI verification against MySQL.

## Step 3: Feature 4.2 — Quantity Increase with Tiered Fee and MySQL History
- **Backend & MySQL**:
  - Create `QuantityIncreaseLog` JPA entity (`quantity_increase_logs`), `QuantityIncreaseLogRepository`, and `IncreaseQuantityRequest` DTO.
  - Implement `GET /api/requests/{id}` and `@Transactional POST /api/requests/{id}/increase` with strict validation (`404`, `409` status, `400` `newQuantity`/`packSize`/`>60`, `409` past date, `409` `modifyCount >= 3`, `409` exceeding stock), exact tiered fee calculation (`100%` / `90%` / `80%`), and MySQL log insertion.
- **Frontend**:
  - Add `Tăng SL` action for `PENDING`/`APPROVED` requests and `Lịch sử` panel/modal showing persisted increase history (`GET /api/requests/{id}`).
- **Verification**:
  - Unit tests + live `curl.exe` covering 1–20 units, 21–40 units, 41–60 units, `== stockQuantity`, `> stockQuantity`, 4th increase blocked, `ISSUED`/`REJECTED` blocked, invalid `newQuantity`, and reload persistence.

## Step 4: Feature 4.3 — Stock Issue, Fees, Custom Rule, and Monthly Report
- **Backend**:
  - Create `IssueStockRequest` DTO and `MonthlyReportController` (`GET /api/reports/monthly?month=YYYY-MM`).
  - Implement `@Transactional issueRequest(id, deliveryType)` enforcing `APPROVED` status (`409`), valid `deliveryType` (`PICKUP`/`DOOR`, default `PICKUP`, else `400`), custom insufficient-stock rejection (`409`), handling fee (`2%` floored to 1,000, min 10,000), delivery fee (`DOOR`: 30,000 if `< 1,500,000`, `0` if `>= 1,500,000`; `PICKUP`: `0`), stock deduction, and `issuedDate = TODAY`.
  - Implement `getMonthlyReport(month)` returning all 3 categories (`OFFICE`, `CLEANING`, `IT`) and monthly totals (`400` on missing/invalid `month`).
- **Frontend**:
  - Add `Xuất kho` modal/inline selector (`PICKUP`/`DOOR`) on `APPROVED` requests, displaying fees/total after issue.
  - Add `Báo cáo xuất kho theo tháng` card with month selector, 3-category table, and monthly totals.
- **Verification**:
  - Unit tests + live `curl.exe` + browser E2E test after fresh `init.sql` reset, plus `npm run build`.

## Step 5: Code Review of `sample-agent.diff`, Submission Evidence, and Git Push
- Inspect `sample-agent.diff` and document all 3 bugs with consequences, sample-data examples, and fixes in `submission.md`.
- Run fresh end-to-end checks on `init.sql`, record genuine outputs in `submission.md`, verify `git status` and `git diff --stat`, and push all commits to GitHub.
