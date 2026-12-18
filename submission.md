# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 09
- **Họ và tên:** Vi Trung Quý
- **Lớp:** CNTT3
- **Link repository GitHub:** https://github.com/quydeptrai532/HN-KS24-CNTT3_AIDD_Hackathon01_DE_009
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** Java 17 (OpenJDK 17.0.18 LTS, dùng qua `JAVA_HOME` cho Gradle; máy có sẵn JDK 24.0.1), Node.js v22.18.0 (npm 10.9.3)

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp xuất kho khi không đủ tồn kho (mục 4.3):

```text
- Quy ước dự án (Project Conventions): docs/CONVENTIONS.md
- Đặc tả nghiệp vụ, trường hợp biên & phạm vi không làm: docs/SPECIFICATION.md (mục 1, 2)
- Kế hoạch triển khai theo từng bước & cách kiểm: docs/PLAN.md
- Quyết định quy tắc tự quyết (xuất kho khi không đủ tồn kho - mục 4.3): docs/SPECIFICATION.md, mục "3. Custom Business Rule Decision (Mục 4.3 – Xuất kho khi không đủ tồn kho)" — quyết định: KHÔNG xuất kho một phần, từ chối bằng HTTP 409 Conflict, giữ nguyên trạng thái APPROVED của yêu cầu và tồn kho hiện tại của vật tư.
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Tạo yêu cầu, lọc theo tháng, duyệt)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: tạo yêu cầu sai quy cách, lọc tháng `2026-12`, tháng sai, duyệt yêu cầu đã qua ngày cần, duyệt yêu cầu không tồn tại).

> Lưu ý môi trường chạy kiểm thử thực tế: Trên máy thực thi, MySQL `root@localhost` từ chối mật khẩu cung cấp (`ERROR 1045`), nên phần chạy thật API + giao diện React được thực thi trên Spring Boot thật nạp đầy đủ schema/dữ liệu từ `database/init.sql` vào H2 ở chế độ tương thích `MODE=MySQL` (`application-h2test.properties`, giữ nguyên cấu hình MySQL trong `application.properties` và `init.sql` cho môi trường chấm bài).

```shell
# 4.1a Tạo yêu cầu sai quy cách (vật tư #2 quy cách 10, nhập 25)
curl.exe -s -X POST http://localhost:8080/api/requests -H "Content-Type: application/json" -d '{"materialId":2,"departmentName":"Nhan su","neededDate":"2026-12-20","quantity":25}' -w "\nHTTP %{http_code}\n"

# 4.1b Tạo yêu cầu đúng quy cách (vật tư #2 quy cách 10, nhập 30)
curl.exe -s -X POST http://localhost:8080/api/requests -H "Content-Type: application/json" -d '{"materialId":2,"departmentName":"Nhan su","neededDate":"2026-12-20","quantity":30}' -w "\nHTTP %{http_code}\n"

# 4.1c Lọc theo tháng 2026-12 và trạng thái APPROVED
curl.exe -s "http://localhost:8080/api/requests?month=2026-12&status=APPROVED" -w "\nHTTP %{http_code}\n"

# 4.1d Lọc tháng sai (2026-13)
curl.exe -s "http://localhost:8080/api/requests?month=2026-13" -w "\nHTTP %{http_code}\n"

# 4.1e Duyệt yêu cầu #1 (neededDate = 2026-12-18 == TODAY)
curl.exe -s -X POST http://localhost:8080/api/requests/1/approve -w "\nHTTP %{http_code}\n"

# 4.1f Duyệt yêu cầu #3 (neededDate = 2026-12-17 < TODAY)
curl.exe -s -X POST http://localhost:8080/api/requests/3/approve -w "\nHTTP %{http_code}\n"

# 4.1g Duyệt yêu cầu #4 (đã APPROVED)
curl.exe -s -X POST http://localhost:8080/api/requests/4/approve -w "\nHTTP %{http_code}\n"

# 4.1h Duyệt yêu cầu #999 (không tồn tại)
curl.exe -s -X POST http://localhost:8080/api/requests/999/approve -w "\nHTTP %{http_code}\n"
```

```text
=== 4.1a Create invalid packSize (qty=25 for packSize=10) ===
{"error":"quantity must be a multiple of packSize (10)"}
HTTP 400

=== 4.1b Create valid packSize (qty=30 for packSize=10) ===
{"request":{"id":23,"material":{"id":2,"name":"But bi Thien Long","category":"OFFICE","unit":"cay","packSize":10,"unitPrice":4000,"stockQuantity":300},"departmentName":"Nhan su","neededDate":"2026-12-20","quantity":30,"unitPrice":4000,"baseAmount":120000,"status":"PENDING","modifyCount":0,"addedAmount":0,"deliveryType":null,"handlingFee":0,"deliveryFee":0,"totalAmount":0,"issuedDate":null}}
HTTP 201

=== 4.1c Filter month=2026-12&status=APPROVED ===
{"requests":[{"id":4,"material":{"id":7,"name":"Chuot khong day",...},"departmentName":"Phong IT","neededDate":"2026-12-21","quantity":10,"status":"APPROVED",...},{"id":5,"material":{"id":5,"name":"Giay ve sinh cuon",...},"departmentName":"Hanh chinh","neededDate":"2026-12-23","quantity":100,"status":"APPROVED",...},{"id":8,"material":{"id":6,"name":"Gang tay cao su",...},"departmentName":"Marketing","neededDate":"2026-12-24","quantity":40,"status":"APPROVED",...}]}
HTTP 200 (trả đúng 3 yêu cầu #4, #5, #8; không lẫn #9 ở 2027-01 hay #20/#21 ở 2025-12)

=== 4.1d Filter invalid month=2026-13 ===
{"error":"month is not a valid month"}
HTTP 400

=== 4.1e Approve #1 (neededDate=TODAY) ===
{"request":{"id":1,...,"neededDate":"2026-12-18","quantity":20,"status":"APPROVED",...}}
HTTP 200

=== 4.1f Approve #3 (past neededDate) ===
{"error":"The needed date has passed"}
HTTP 409

=== 4.1g Approve #4 (already APPROVED) ===
{"error":"Only PENDING requests can be approved"}
HTTP 409

=== 4.1h Approve #999 (not found) ===
{"error":"Request not found"}
HTTP 404

- Giao diện React (http://localhost:5173): chọn vật tư #2 nhập 25 báo banner đỏ `quantity must be a multiple of packSize (10)`; nhập 30 tạo thành công yêu cầu #23; lọc tháng `2026-12` + trạng thái `Đã duyệt` hiển thị đúng 3 dòng `#4, #5, #8`; bấm nút `Duyệt` ở `#1` chuyển sang `Đã duyệt`.
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Tăng số lượng và lịch sử)

Ghi các ca: thêm 1–20 đơn vị, thêm từ 21 đơn vị, tăng vượt tồn kho, tăng bằng đúng tồn kho, tăng lần thứ 4, số lượng mới sai, yêu cầu đã qua ngày cần, xem lịch sử.

```shell
# 4.2a Tăng 1–20 đơn vị: #12 (đơn giá 250.000, SL 3 -> 8, thêm 5)
curl.exe -s -X POST http://localhost:8080/api/requests/12/increase -H "Content-Type: application/json" -d '{"newQuantity":8}' -w "\nHTTP %{http_code}\n"

# 4.2b Tăng >= 21 đơn vị: #5 (đơn giá 6.000, SL 100 -> 150, thêm 50)
curl.exe -s -X POST http://localhost:8080/api/requests/5/increase -H "Content-Type: application/json" -d '{"newQuantity":150}' -w "\nHTTP %{http_code}\n"

# 4.2c & 4.2d Tăng vượt tồn kho (#6: tồn 12, tăng lên 13) rồi bằng đúng tồn kho (lên 12)
curl.exe -s -X POST http://localhost:8080/api/requests/6/increase -H "Content-Type: application/json" -d '{"newQuantity":13}' -w "\nHTTP %{http_code}\n"
curl.exe -s -X POST http://localhost:8080/api/requests/6/increase -H "Content-Type: application/json" -d '{"newQuantity":12}' -w "\nHTTP %{http_code}\n"

# 4.2e Tăng lần thứ 4 (#7 có modifyCount=3)
curl.exe -s -X POST http://localhost:8080/api/requests/7/increase -H "Content-Type: application/json" -d '{"newQuantity":70}' -w "\nHTTP %{http_code}\n"

# 4.2f & 4.2g Số lượng mới sai quy cách (#10 -> 45) và thêm quá 60 (#10 -> 110)
curl.exe -s -X POST http://localhost:8080/api/requests/10/increase -H "Content-Type: application/json" -d '{"newQuantity":45}' -w "\nHTTP %{http_code}\n"
curl.exe -s -X POST http://localhost:8080/api/requests/10/increase -H "Content-Type: application/json" -d '{"newQuantity":110}' -w "\nHTTP %{http_code}\n"

# 4.2h, 4.2i, 4.2j Yêu cầu quá ngày cần (#3), đã ISSUED (#13), không tồn tại (#999)
curl.exe -s -X POST http://localhost:8080/api/requests/3/increase -H "Content-Type: application/json" -d '{"newQuantity":12}' -w "\nHTTP %{http_code}\n"
curl.exe -s -X POST http://localhost:8080/api/requests/13/increase -H "Content-Type: application/json" -d '{"newQuantity":45}' -w "\nHTTP %{http_code}\n"
curl.exe -s -X POST http://localhost:8080/api/requests/999/increase -H "Content-Type: application/json" -d '{"newQuantity":10}' -w "\nHTTP %{http_code}\n"

# 4.2k Xem lịch sử tăng của #5
curl.exe -s http://localhost:8080/api/requests/5 -w "\nHTTP %{http_code}\n"
```

```text
=== 4.2a Increase #12 (+5 units, 1-20 tier) ===
{"request":{"id":12,...,"quantity":8,"status":"PENDING","modifyCount":2,"addedAmount":1500000,...},"fee":1250000,"history":[{"id":1,"requestId":12,"oldQuantity":3,"newQuantity":8,"addedQuantity":5,"fee":1250000,"createdAt":"2026-12-18"}]}
HTTP 200

=== 4.2b Increase #5 (+50 units, multi-tier) ===
{"request":{"id":5,...,"quantity":150,"status":"APPROVED","modifyCount":1,"addedAmount":276000,...},"fee":276000,"history":[{"id":2,"requestId":5,"oldQuantity":100,"newQuantity":150,"addedQuantity":50,"fee":276000,"createdAt":"2026-12-18"}]}
HTTP 200

=== 4.2c Increase #6 over stock (13 > 12) ===
{"error":"Not enough stock for the new quantity"}
HTTP 409 (số lượng của #6 giữ nguyên = 6)

=== 4.2d Increase #6 equal stock (12 == 12) ===
{"request":{"id":6,...,"quantity":12,"status":"PENDING","modifyCount":1,"addedAmount":6900000,...},"fee":6900000,"history":[{"id":3,"requestId":6,"oldQuantity":6,"newQuantity":12,"addedQuantity":6,"fee":6900000,"createdAt":"2026-12-18"}]}
HTTP 200

=== 4.2e Increase #7 4th time (modifyCount=3) ===
{"error":"Maximum increase limit (3) reached"}
HTTP 409

=== 4.2f Increase #10 invalid packSize (45) ===
{"error":"newQuantity must be a multiple of packSize (10)"}
HTTP 400

=== 4.2g Increase #10 over 60 added (110) ===
{"error":"One increase adds at most 60 units"}
HTTP 400

=== 4.2h Increase #3 past neededDate ===
{"error":"The needed date has passed"}
HTTP 409

=== 4.2i Increase #13 ISSUED status ===
{"error":"Only PENDING or APPROVED requests can be increased"}
HTTP 409

=== 4.2j Increase #999 not found ===
{"error":"Request not found"}
HTTP 404

=== 4.2k Get #5 history ===
{"request":{"id":5,...,"quantity":150,"modifyCount":1,"addedAmount":276000,...},"history":[{"id":2,"requestId":5,"oldQuantity":100,"newQuantity":150,"addedQuantity":50,"fee":276000,"createdAt":"2026-12-18"}]}
HTTP 200

- Giao diện React: tăng `#5` lên `150` hiển thị banner `Đã tăng yêu cầu #5 lên 150 (phí lần này: 276.000 VND)`, bấm `Lịch sử` hiện dòng `1 | 100 | 150 | 50 | 276.000 VND | 2026-12-18`; sau khi reload trình duyệt (`page.reload()`), mở lại `Lịch sử` của `#5` dữ liệu vẫn còn nguyên.
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Xuất kho và báo cáo)

Ghi các ca: phí quản lý làm tròn xuống, phí quản lý tối thiểu, giao tận nơi có phí và được miễn phí, tồn kho giảm sau khi xuất, cách giao sai, xuất yêu cầu chưa duyệt, xuất khi không đủ tồn kho (theo quyết định của bạn), báo cáo một tháng, báo cáo sai tham số.

```shell
# 4.3a & 4.3b Duyệt #2 (tạm tính 200.000) rồi xuất DOOR -> kiểm tra phí QL tối thiểu 10.000 + phí giao 30.000
curl.exe -s -X POST http://localhost:8080/api/requests/2/approve -w "\nHTTP %{http_code}\n"
curl.exe -s -X POST http://localhost:8080/api/requests/2/issue -H "Content-Type: application/json" -d '{"deliveryType":"DOOR"}' -w "\nHTTP %{http_code}\n"

# 4.3c Xuất #5 PICKUP (tạm tính 876.000 -> phí QL 2% = 17.520 làm tròn xuống 17.000, phí giao 0)
curl.exe -s -X POST http://localhost:8080/api/requests/5/issue -H "Content-Type: application/json" -d '{"deliveryType":"PICKUP"}' -w "\nHTTP %{http_code}\n"

# 4.3d Xuất #4 DOOR (tạm tính 2.500.000 >= 1.500.000 -> phí QL 50.000, miễn phí giao 0)
curl.exe -s -X POST http://localhost:8080/api/requests/4/issue -H "Content-Type: application/json" -d '{"deliveryType":"DOOR"}' -w "\nHTTP %{http_code}\n"

# 4.3e Kiểm tra tồn kho vật tư sau khi xuất
curl.exe -s http://localhost:8080/api/materials -w "\nHTTP %{http_code}\n"

# 4.3f, 4.3g, 4.3h Cách giao sai (#9), chưa duyệt (#10 PENDING), không đủ tồn kho (#8 cần 40, kho còn 30)
curl.exe -s -X POST http://localhost:8080/api/requests/9/issue -H "Content-Type: application/json" -d '{"deliveryType":"EXPRESS"}' -w "\nHTTP %{http_code}\n"
curl.exe -s -X POST http://localhost:8080/api/requests/10/issue -H "Content-Type: application/json" -d '{"deliveryType":"PICKUP"}' -w "\nHTTP %{http_code}\n"
curl.exe -s -X POST http://localhost:8080/api/requests/8/issue -H "Content-Type: application/json" -d '{"deliveryType":"PICKUP"}' -w "\nHTTP %{http_code}\n"

# 4.3i & 4.3j Sau khi ISSUED (#5), không thể duyệt hay tăng số lượng
curl.exe -s -X POST http://localhost:8080/api/requests/5/approve -w "\nHTTP %{http_code}\n"
curl.exe -s -X POST http://localhost:8080/api/requests/5/increase -H "Content-Type: application/json" -d '{"newQuantity":160}' -w "\nHTTP %{http_code}\n"

# 4.3k, 4.3l, 4.3m Báo cáo tháng 2026-12, tháng sai 2026-13, thiếu tham số month
curl.exe -s "http://localhost:8080/api/reports/monthly?month=2026-12" -w "\nHTTP %{http_code}\n"
curl.exe -s "http://localhost:8080/api/reports/monthly?month=2026-13" -w "\nHTTP %{http_code}\n"
curl.exe -s "http://localhost:8080/api/reports/monthly" -w "\nHTTP %{http_code}\n"
```

```text
=== 4.3b Issue #2 DOOR (subtotal 200k -> min handling 10k, delivery 30k) ===
{"request":{"id":2,"material":{"id":2,"name":"But bi Thien Long",...,"stockQuantity":250},"quantity":50,"baseAmount":200000,"status":"ISSUED","deliveryType":"DOOR","handlingFee":10000,"deliveryFee":30000,"totalAmount":240000,"issuedDate":"2026-12-18"}}
HTTP 200

=== 4.3c Issue #5 PICKUP (subtotal 876k -> floored handling 17k, delivery 0) ===
{"request":{"id":5,"material":{"id":5,"name":"Giay ve sinh cuon",...,"stockQuantity":250},"quantity":150,"baseAmount":600000,"status":"ISSUED","modifyCount":1,"addedAmount":276000,"deliveryType":"PICKUP","handlingFee":17000,"deliveryFee":0,"totalAmount":893000,"issuedDate":"2026-12-18"}}
HTTP 200

=== 4.3d Issue #4 DOOR (subtotal 2.5M >= 1.5M -> handling 50k, free delivery 0) ===
{"request":{"id":4,"material":{"id":7,"name":"Chuot khong day",...,"stockQuantity":15},"quantity":10,"baseAmount":2500000,"status":"ISSUED","deliveryType":"DOOR","handlingFee":50000,"deliveryFee":0,"totalAmount":2550000,"issuedDate":"2026-12-18"}}
HTTP 200

=== 4.3e Materials stock after issues ===
Vật tư #2 (But bi Thien Long): 300 -> 250; Vật tư #5 (Giay ve sinh cuon): 400 -> 250; Vật tư #7 (Chuot khong day): 25 -> 15; Vật tư #6 (Gang tay cao su): giữ nguyên 30.
HTTP 200

=== 4.3f Issue #9 invalid deliveryType ===
{"error":"deliveryType must be PICKUP or DOOR"}
HTTP 400

=== 4.3g Issue #10 PENDING status ===
{"error":"Only APPROVED requests can be issued"}
HTTP 409

=== 4.3h Issue #8 insufficient stock (custom rule 409) ===
{"error":"Not enough stock to issue this request (requested 40, available 30)"}
HTTP 409

=== 4.3i Post-ISSUED approve #5 blocked ===
{"error":"Only PENDING requests can be approved"}
HTTP 409

=== 4.3j Post-ISSUED increase #5 blocked ===
{"error":"Only PENDING or APPROVED requests can be increased"}
HTTP 409

=== 4.3k Monthly report 2026-12 ===
{"categories":[{"totalAmount":3427000,"category":"OFFICE","totalQuantity":150,"requestCount":3},{"totalAmount":2492000,"category":"CLEANING","totalQuantity":370,"requestCount":3},{"totalAmount":5946000,"category":"IT","totalQuantity":16,"requestCount":3}],"totalAmount":11865000,"month":"2026-12","totalRequests":9}
HTTP 200

=== 4.3l Monthly report invalid 2026-13 ===
{"error":"month is not a valid month"}
HTTP 400

=== 4.3m Monthly report missing month ===
{"error":"month must be a valid YYYY-MM month"}
HTTP 400

- Giao diện React: xuất `#8` báo lỗi đỏ `Not enough stock to issue this request (requested 40, available 30)` và `#8` giữ nguyên `Đã duyệt`; xuất `#5` theo `DOOR` hiển thị banner `Đã xuất kho yêu cầu #5 (DOOR) – Phí QL: 17.000 VND, Phí giao: 30.000 VND, Tổng: 923.000 VND`, tồn kho vật tư #5 giảm từ `400 cuon` xuống `250 cuon`, bảng báo cáo tháng `2026-12` tự động cập nhật `Tổng tháng 2026-12: 7 yêu cầu · Tổng tiền: 9.105.000 VND`, không có lỗi đỏ trên Console.
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `backend/src/main/java/com/stockroom/service/IssueRequestService.java` (dòng 231–233 trong diff): `.filter(r -> r.getNeededDate().getMonthValue() == targetMonth.getMonthValue())` | Chỉ kiểm tra số tháng (`getMonthValue()`) mà bỏ qua năm (`getYear()`). Khi lọc `GET /api/requests?month=2026-12` trên dữ liệu mẫu `init.sql`, kết quả trả nhầm cả yêu cầu `#20` (`needed_date = 2025-12-10`) và `#21` (`needed_date = 2025-12-19`) của năm 2025 vì đều có tháng 12. | So sánh đúng cả năm lẫn tháng bằng `YearMonth`: `.filter(r -> YearMonth.from(r.getNeededDate()).equals(targetMonth))`. |
| 2 | `backend/src/main/java/com/stockroom/service/IssueRequestService.java` (dòng 285 trong diff): `IssueRequest request = issueRequestRepository.findById(requestId).get();` | Gọi `.get()` trực tiếp trên `Optional` khi chưa kiểm tra tồn tại. Với yêu cầu không tồn tại trong `init.sql` (VD: `POST /api/requests/999/increase` với `{"newQuantity": 10}`), `Optional.get()` ném `NoSuchElementException`; vì `GlobalExceptionHandler` không bắt ngoại lệ này, API trả HTTP `500 Internal Server Error` thay vì `404 Not Found` dạng `{"error": "..."}`. | Dùng `IssueRequest request = findRequest(requestId);` (hoặc `.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Request not found"))`) để trả về `404`. |
| 3 | `backend/src/main/java/com/stockroom/service/IssueRequestService.java` (dòng 306 trong diff): `if (request.getModifyCount() > MAX_INCREASE_COUNT)` (`MAX_INCREASE_COUNT = 3`) | Dùng phép so sánh `>` thay vì `>=`, nên khi yêu cầu đã tăng đủ 3 lần (`modifyCount == 3`), lần tăng thứ 4 vẫn lọt qua kiểm tra (`3 > 3` là `false`). Với yêu cầu `#7` trong `init.sql` (`modify_count = 3`, `quantity = 60`, vật tư `#5` quy cách `10`, tồn kho `400`), gọi `POST /api/requests/7/increase` với `{"newQuantity": 70}` vẫn thành công (`modify_count` thành `4`) thay vì bị chặn với mã `409 Conflict`. | Đổi điều kiện thành `if (request.getModifyCount() >= MAX_INCREASE_COUNT)` để chặn ngay từ lần tăng thứ 4 bằng `409 Conflict`. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
$ git log --oneline
2b047cc test: add Spring Boot H2 integration suite using init.sql
36cdbf8 feat(4.3): add stock issue, fees, custom rule, and monthly report
61c7ec7 feat(4.2): add quantity increase with tiered fees and MySQL history
d29e9e8 feat(4.1): fix packSize validation, add month filter and approve
8db5c7b docs: add project conventions, specification, and implementation plan
b06cf88 chore: initial starter-kit
(tiếp theo là commit hoàn thiện submission.md)

$ git diff --stat b06cf88 2b047cc
 docs/CONVENTIONS.md                                |  34 +++
 docs/PLAN.md                                       |  41 +++
 docs/SPECIFICATION.md                              | 116 ++++++++
 stockroom-supply/backend/build.gradle              |   1 +
 .../controller/IssueRequestController.java         |  34 ++-
 .../com/stockroom/controller/ReportController.java |  23 ++
 .../com/stockroom/dto/IncreaseQuantityRequest.java |  13 +
 .../java/com/stockroom/dto/IssueStockRequest.java  |  13 +
 .../com/stockroom/model/QuantityIncreaseLog.java   |  51 ++++
 .../repository/QuantityIncreaseLogRepository.java  |   9 +
 .../com/stockroom/service/IssueRequestService.java | 238 +++++++++++++++-
 .../com/stockroom/StockRoomIntegrationTest.java    | 247 ++++++++++++++++
 .../stockroom/service/IssueRequestServiceTest.java | 317 +++++++++++++++++++++
 .../test/resources/application-h2test.properties   |   9 +
 stockroom-supply/frontend/src/App.jsx              | 251 +++++++++++++++-
 stockroom-supply/frontend/src/api/requestsApi.js   |  41 ++-
 stockroom-supply/frontend/src/styles.css           |   3 +
 17 files changed, 1432 insertions(+), 9 deletions(-)

$ .\gradlew.bat test --no-daemon
BUILD SUCCESSFUL in 28s (IssueRequestServiceTest: 11 passed, StockRoomIntegrationTest: 4 passed, 0 failed, 0 skipped)

$ npm run build
vite v5.4.21 building for production...
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-CgXGU1EY.css    1.14 kB │ gzip:  0.54 kB
dist/assets/index-b-byc_GI.js   153.53 kB │ gzip: 49.00 kB
✓ built in 1.33s

$ git status
(sạch sau khi commit submission.md; .env, backend/build/, backend/.gradle/, frontend/node_modules/, frontend/dist/ được .gitignore bỏ qua, không đưa lên GitHub)

Nhận xét phạm vi sửa: Không có tệp nào bị sửa ngoài phạm vi yêu cầu; `sample-agent.diff`, `database/init.sql`, `application.properties`, và `.env.example` được giữ nguyên, chỉ bổ sung `testRuntimeOnly 'com.h2database:h2'` trong `build.gradle` phục vụ chạy bộ test tích hợp mà không làm thay đổi cấu hình MySQL khi chạy thật.
```
