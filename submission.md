# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 09
- **Họ và tên:**
- **Lớp:**
- **Link repository GitHub:**
- **Hệ điều hành:** (Windows / macOS)
- **Phiên bản Java, Node.js:**

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp xuất kho khi không đủ tồn kho (mục 4.3):

```text
(Ghi tại đây)
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Tạo yêu cầu, lọc theo tháng, duyệt)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: tạo yêu cầu sai quy cách, lọc tháng `2026-12`, tháng sai, duyệt yêu cầu đã qua ngày cần, duyệt yêu cầu không tồn tại).

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Tăng số lượng và lịch sử)

Ghi các ca: thêm 1–20 đơn vị, thêm từ 21 đơn vị, tăng vượt tồn kho, tăng bằng đúng tồn kho, tăng lần thứ 4, số lượng mới sai, yêu cầu đã qua ngày cần, xem lịch sử.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Xuất kho và báo cáo)

Ghi các ca: phí quản lý làm tròn xuống, phí quản lý tối thiểu, giao tận nơi có phí và được miễn phí, tồn kho giảm sau khi xuất, cách giao sai, xuất yêu cầu chưa duyệt, xuất khi không đủ tồn kho (theo quyết định của bạn), báo cáo một tháng, báo cáo sai tham số.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | | | |
| 2 | | | |
| 3 | | | |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
(Dán kết quả tại đây)
```
