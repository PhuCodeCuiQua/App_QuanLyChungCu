# Dữ liệu seed và tài khoản demo - T34

Tài liệu này mô tả dữ liệu mẫu để trình diễn app. Nó không chứa mật khẩu hay token.

## Danh sách demo

| Vai trò | Email | Căn hộ | UID sau khi tạo tài khoản |
|---|---|---|---|
| ADMIN | admin.demo@example.com | Không có | ADMIN_DEMO_UID |
| RESIDENT | resident01@example.com | A-101 | RESIDENT_01_UID |
| RESIDENT | resident02@example.com | A-102 | RESIDENT_02_UID |
| RESIDENT | resident03@example.com | A-201 | RESIDENT_03_UID |
| RESIDENT | resident04@example.com | A-301 | RESIDENT_04_UID |
| RESIDENT | resident05@example.com | A-401 | RESIDENT_05_UID |
| RESIDENT | resident06@example.com | A-303 | RESIDENT_06_UID |

## Chuẩn bị tài khoản

1. Tạo mỗi tài khoản trong Firebase Authentication bằng email ở bảng trên.
2. Firebase Console sẽ tạo UID thật. Ghi UID đó vào profile tương ứng trong phần bên dưới.
3. Đặt mật khẩu demo trực tiếp trong Firebase Console. Không ghi mật khẩu vào repo.
4. Tạo Firestore document `users/{uid}` cho từng tài khoản:
   - Admin: `role=ADMIN`, `status=ACTIVE`, `apartmentId=null`, `avatarUrl=null`.
   - Cư dân: `role=RESIDENT`, `status=ACTIVE`, `apartmentId` theo bảng, `avatarUrl=null`.
   - Điền `displayName`, `email`, `createdAt` bằng thời điểm server.

Sau khi tạo tài khoản cư dân bằng app, admin cũng có thể duyệt và gán căn theo luồng T17 thay vì tạo tay.

## Import dữ liệu

File `docs/seed/seed-data.json` chứa:

- 10 căn hộ: A-101 đến A-401.
- 6 tài khoản demo: 1 admin và 5 cư dân. Dữ liệu cần thay `uidKey` bằng UID Firebase thật.
- 3 bảng tin mẫu.
- 4 phản ánh mẫu với trạng thái OPEN, IN_PROGRESS, RESOLVED.
- 30 hóa đơn cần sinh bằng quy tắc bên dưới.

### Hóa đơn 3 kỳ

Dùng ba kỳ: `2026-10`, `2026-11`, `2026-12` cho 10 căn trong danh sách.
ID mỗi hóa đơn là `<apartmentId>_<period>`.

Ví dụ:

- `A-101_2026-10`
- `A-101_2026-11`
- `A-101_2026-12`

Mẫu cho mỗi hóa đơn:

```json
{
  "apartmentId": "A-101",
  "period": "2026-10",
  "electricityVnd": 500000,
  "waterVnd": 150000,
  "serviceVnd": 250000,
  "parkingVnd": 100000,
  "totalVnd": 1000000,
  "dueAt": "TIMESTAMP_THU_CONG",
  "status": "UNPAID",
  "createdBy": "UID_ADMIN_THAT",
  "createdAt": "SERVER_TIMESTAMP",
  "paidAt": null,
  "paidBy": null,
  "updatedAt": "SERVER_TIMESTAMP"
}
```

Quy tắc sinh dữ liệu:

- Mỗi khoản nằm trong 0 đến 100.000.000 VND.
- `totalVnd` bằng tổng 4 khoản và lớn hơn 0.
- Đối với kỳ `2026-10`, đánh dấu một nửa hóa đơn `PAID` để dashboard có cả đã thu và còn nợ.
- Đối với kỳ `2026-11`, đánh dấu một số hóa đơn `PAID` và giữ số còn lại `UNPAID`.
- Đối với kỳ `2026-12`, để tất cả hóa đơn `UNPAID` để demo nghiệp vụ tạo mới và trùng kỳ.
- Không dùng `set(model)` để cập nhật hóa đơn sau phát hành; đóng vai admin thì dùng luồng app hoặc update chỉ các trường trạng thái.

## Kiểm tra sau seed

- Admin đăng nhập thấy 10 căn hộ.
- 5 cư dân ACTIVE được gán đúng căn.
- Dashboard hiển thị số liệu khác 0 trong 3 kỳ.
- Bảng tin có ít nhất 3 nội dung.
- Phản ánh có đủ ba trạng thái: OPEN, IN_PROGRESS, RESOLVED.
- Không seed tài khoản PENDING hoặc LOCKED trừ khi cần test role gate riêng.
