# Functional Specification (`stockroom-supply` – Exam 09)

## 1. Scope & Out-of-Scope
### In-Scope
- **4.1**: Fix `packSize` divisibility validation on `POST /api/requests`; add `month` (`YYYY-MM`) filtering combined with `status` on `GET /api/requests`; add `POST /api/requests/{id}/approve` and corresponding UI controls.
- **4.2**: Add `POST /api/requests/{id}/increase` with tiered fee calculation, max 3 modifications, max 60 added units per step, MySQL persistence (`quantity_increase_logs`), `GET /api/requests/{id}` detail/history endpoint, and UI controls/history viewer.
- **4.3**: Add `POST /api/requests/{id}/issue` with handling fee, delivery fee, stock deduction, custom insufficient-stock rule, `GET /api/reports/monthly?month=YYYY-MM` category report, and UI controls/report panel.

### Out-of-Scope (Phạm vi không làm)
- Rejecting requests (`REJECTED` action endpoint or UI button).
- Creating, editing, or deleting materials; editing department/date or deleting requests.
- User authentication, authorization, or role-based access control.
- Pagination, column sorting, or CSV/Excel/PDF report export.
- Changing `STOCKROOM_TODAY` or modifying `database/init.sql` seed data.

---

## 2. Detailed Endpoints & Edge Cases

### 2.1 Create Request (`POST /api/requests`) — Fix
- **Validation**:
  - `departmentName` non-blank -> else `400`.
  - `materialId` required -> `400`; material must exist -> else `404`.
  - `neededDate` valid `YYYY-MM-DD` and `>= TODAY` -> else `400`.
  - `quantity` non-null integer `>= 1` -> else `400`.
  - **New check**: `quantity % material.packSize == 0` -> else `400`.
  - `quantity <= material.stockQuantity` -> else `409`.
- **Edge cases**:
  - `quantity == material.stockQuantity` (and divisible by `packSize`) -> `201 Created`.
  - `neededDate == TODAY` (`2026-12-18`) -> `201 Created`.

### 2.2 List & Filter Requests (`GET /api/requests`)
- **Query parameters**:
  - `status` (optional): blank/omitted = all; invalid enum value -> `400`.
  - `month` (optional): blank/omitted = all; must match `^\d{4}-\d{2}$` and parse as `YearMonth` (e.g., `2026-13`, `2026-00`, `2026-1` -> `400`).
- **Behavior**:
  - Filter by `YearMonth.from(neededDate).equals(targetMonth)` (matches **both year and month**).
  - Combines with `status` via logical AND.
  - Results ordered ascending by `id`.
- **Edge cases**:
  - `month=2026-12&status=APPROVED` excludes `2025-12` and `2027-01` entries.

### 2.3 Approve Request (`POST /api/requests/{id}/approve`)
- **Validation**:
  - Request exists -> else `404`.
  - `status == PENDING` -> else `409` (`APPROVED`, `ISSUED`, `REJECTED` all fail with `409`).
  - `neededDate >= TODAY` -> else `409` (`neededDate < TODAY` fails with `409`; `neededDate == TODAY` succeeds).
- **Behavior**:
  - Does NOT check or deduct `material.stockQuantity`.
  - Sets `status = APPROVED`, saves, returns `200 OK` `{ "request": ... }`.

### 2.4 Increase Quantity (`POST /api/requests/{id}/increase`) & History (`GET /api/requests/{id}`)
- **Database Table `quantity_increase_logs`**:
  - `id` (`BIGINT AUTO_INCREMENT PK`)
  - `request_id` (`BIGINT NOT NULL`)
  - `old_quantity` (`INT NOT NULL`)
  - `new_quantity` (`INT NOT NULL`)
  - `added_quantity` (`INT NOT NULL`)
  - `fee` (`INT NOT NULL`)
  - `created_at` (`DATE NOT NULL`)
- **Validation order for `POST /api/requests/{id}/increase`** (body `{ "newQuantity": int }`):
  1. Request exists -> else `404`.
  2. `status == PENDING || status == APPROVED` -> else `409` (`ISSUED` or `REJECTED` -> `409`).
  3. `newQuantity != null`, `newQuantity > currentQuantity`, `(newQuantity - currentQuantity) <= 60`, `newQuantity % material.packSize == 0` -> else `400`.
  4. `neededDate >= TODAY` -> else `409` (`neededDate == TODAY` is allowed).
  5. `modifyCount < 3` -> else `409` (4th increase -> `409`).
  6. `newQuantity <= material.stockQuantity` -> else `409` (equal to `stockQuantity` is allowed; pending/approved requests of other orders do not reduce `stockQuantity`; request stays unchanged on `409`).
- **Tiered Fee Formula** (per single increase, based on `request.unitPrice`, rounded to nearest VND):
  - Added units `1..20`: `100% * unitPrice`
  - Added units `21..40`: `90% * unitPrice`
  - Added units `41..60`: `80% * unitPrice`
  - Computed with exact decimal arithmetic (`BigDecimal`, `RoundingMode.HALF_UP`).
- **Persistence & Response**:
  - Updates `quantity = newQuantity`, `modifyCount += 1`, `addedAmount += fee`. Keeps `status` unchanged.
  - Inserts log row with `createdAt = TODAY`.
  - Returns `200 OK` `{ "request": ..., "fee": fee, "history": [...] }`.
- **History Lookup (`GET /api/requests/{id}`)**:
  - Returns `200 OK` `{ "request": ..., "history": [...] }` ordered by log `id` ascending (`404` if not found).

### 2.5 Issue Stock (`POST /api/requests/{id}/issue`)
- **Payload**: optional JSON `{ "deliveryType": "PICKUP" | "DOOR" }`. Missing body or null/blank `deliveryType` defaults to `PICKUP`. Any other value -> `400`.
- **Validation**:
  1. Request exists -> else `404`.
  2. `status == APPROVED` -> else `409`.
  3. `deliveryType` valid (`PICKUP` or `DOOR`) -> else `400`.
  4. Sufficient stock check (see Custom Rule in Section 3 below): `request.quantity <= material.stockQuantity` -> else `409`.
- **Calculation**:
  - `subtotal = baseAmount + addedAmount`
  - `handlingFee = Math.max(10_000, ((subtotal * 2 / 100) / 1000) * 1000)` (2% floored to 1,000 VND, minimum 10,000 VND).
  - `deliveryFee = (deliveryType == DOOR && subtotal < 1_500_000) ? 30_000 : 0`.
  - `totalAmount = subtotal + handlingFee + deliveryFee`.
- **Persistence & Response**:
  - Deducts `material.stockQuantity -= request.quantity`.
  - Sets `deliveryType`, `handlingFee`, `deliveryFee`, `totalAmount`, `status = ISSUED`, `issuedDate = TODAY`.
  - Returns `200 OK` `{ "request": ... }`.
  - Subsequent `approve` or `increase` on an `ISSUED` request returns `409`.

### 2.6 Monthly Issue Report (`GET /api/reports/monthly?month=YYYY-MM`)
- **Validation**: `month` is required and must be valid `YYYY-MM` -> else `400`.
- **Calculation**:
  - Include only `ISSUED` requests where `issuedDate != null` and `YearMonth.from(issuedDate).equals(targetMonth)` (both year and month).
  - Always return 3 category rows in order `OFFICE`, `CLEANING`, `IT` (`requestCount`, `totalQuantity`, `totalAmount`, defaulting to `0` when a category has no issued requests).
  - Return month totals: `totalRequests`, `totalAmount`.

---

## 3. Custom Business Rule Decision (Mục 4.3 – Xuất kho khi không đủ tồn kho)
- **Câu hỏi nghiệp vụ**: Khi xuất kho một yêu cầu đã `APPROVED`, nếu số lượng yêu cầu lớn hơn tồn kho hiện tại của vật tư (`request.quantity > material.stockQuantity`, ví dụ do một yêu cầu khác đã xuất kho trước đó), hệ thống có cho phép xuất kho một phần không? Nếu có thì phần còn thiếu và các khoản phí được xử lý thế nào?
- **Quyết định**: **Không cho phép xuất kho một phần (từ chối xuất kho toàn bộ yêu cầu)** — trả về mã `409 Conflict` với thông báo lỗi rõ ràng, giữ nguyên trạng thái `APPROVED` của yêu cầu và giữ nguyên `stockQuantity` của vật tư.
- **Lý do**:
  1. Quy ước nền của hệ thống quy định vật tư chỉ xuất theo nguyên gói, tồn kho không bao giờ âm, và mỗi yêu cầu chỉ có một lần chuyển trạng thái `APPROVED -> ISSUED` với một `issued_date`, `base_amount`, `handling_fee`, `delivery_fee`, `total_amount` duy nhất.
  2. Nếu xuất một phần sẽ phát sinh phần tồn đọng không có trạng thái biểu diễn (`PARTIAL` không nằm trong 4 trạng thái quy định), đồng thời làm sai lệch `baseAmount` đã chốt lúc tạo và cách tính ngưỡng miễn phí giao hàng (`1.500.000`).
  3. Từ chối bằng `409` bảo toàn tính toàn vẹn dữ liệu: kho có thể nhập thêm hàng rồi xuất đủ sau, hoặc giữ nguyên để kiểm soát tồn kho minh bạch.
- **Ca kiểm chứng**:
  - Dữ liệu mẫu `init.sql`: Yêu cầu `#8` (vật tư `#6` *Gang tay cao su*, `quantity = 40`, `status = APPROVED`), trong khi tồn kho hiện tại của vật tư `#6` là `30`.
  - Gọi `POST /api/requests/8/issue` (với `PICKUP` hoặc `DOOR`) → nhận HTTP `409 Conflict` (`{"error": "..."}`), yêu cầu `#8` vẫn là `APPROVED`, tồn kho vật tư `#6` vẫn là `30`.
