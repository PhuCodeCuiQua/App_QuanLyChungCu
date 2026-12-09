# Chương: Dữ liệu, ảnh và hóa đơn

## 1. Tổng quan kiến trúc dữ liệu

Ứng dụng dùng Firebase Authentication để xác thực và Cloud Firestore để lưu hồ sơ, căn hộ, thông báo, hóa đơn và phản ánh. Các màn hình không truy cập Firestore trực tiếp: Activity hiển thị và nhận thao tác, ViewModel quản lý trạng thái, Repository thực hiện truy vấn/ghi dữ liệu và trả kết quả qua `DataCallback<T>`.

Mỗi tài khoản có hồ sơ trong `users/{uid}`. Cư dân chỉ được truy cập dữ liệu căn hộ đã gán cho mình; admin ACTIVE được quản lý dữ liệu toàn hệ thống. Các quyền được thực thi ở Firestore Security Rules, không dựa riêng vào việc ẩn nút trên giao diện.

## 2. Mô hình dữ liệu chính

| Collection | Document ID | Trường chính | Mục đích |
|---|---|---|---|
| `users` | Firebase Auth UID | `displayName`, `email`, `role`, `status`, `apartmentId`, `avatarUrl`, `createdAt` | Hồ sơ và vai trò người dùng |
| `apartments` | Mã căn, ví dụ `A-101` | `code`, `floor`, `areaM2`, `maxResidents`, `active` | Danh mục căn hộ |
| `announcements` | ID tự sinh | `title`, `body`, `imageUrls`, `createdBy`, `createdAt`, `updatedAt` | Bảng tin |
| `invoices` | `<apartmentId>_<YYYY-MM>` | Các khoản phí, `totalVnd`, `dueAt`, trạng thái và dấu thời gian thanh toán | Hóa đơn theo căn và kỳ |
| `tickets` | ID giữ lại khi thử tạo | `apartmentId`, `createdBy`, nội dung, `category`, `imageUrls`, `status`, `resolution`, timestamps | Phản ánh cư dân |

Tiền lưu dưới dạng số nguyên `long` VND. Timestamps được ghi theo thời gian server khi phù hợp. Hạn thanh toán không được chuyển thành trạng thái lưu riêng: hóa đơn UNPAID quá `dueAt` được hiển thị là quá hạn khi đọc.

### 2.1 Hóa đơn

Một hóa đơn có các trường `apartmentId`, `period`, `electricityVnd`, `waterVnd`, `serviceVnd`, `parkingVnd`, `totalVnd`, `dueAt`, `status`, `createdBy`, `createdAt`, `paidAt`, `paidBy`, `updatedAt`.

Mỗi khoản phí nằm trong khoảng 0–100.000.000 VND; `totalVnd` phải bằng tổng bốn khoản và lớn hơn 0. ID dạng `A-101_2026-10` bảo đảm mỗi căn chỉ có một hóa đơn cho cùng kỳ. Việc tạo kiểm tra ID trong transaction; khi đã tồn tại, Repository trả lỗi kỳ đã có hóa đơn.

Trạng thái khởi tạo là `UNPAID`, `paidAt` và `paidBy` là null. Xác nhận thu dùng transaction và chỉ cho phép chuyển `UNPAID` sang `PAID` một lần. Lệnh cập nhật chỉ thay `status`, `paidAt`, `paidBy`, `updatedAt`; không cập nhật lại các khoản phí, căn hộ hay kỳ.

### 2.2 Truy vấn và chỉ mục

- Cư dân: `apartmentId == căn của cư dân`, sắp xếp `period` giảm dần, tối đa 20 hóa đơn.
- Admin theo kỳ: `period == kỳ chọn`, sắp xếp `apartmentId` tăng dần, tối đa 50 hóa đơn.
- Hai composite index tương ứng được khai báo trong `firestore.indexes.json`.

Dashboard admin tổng hợp tiền phải thu, đã thu và còn nợ từ hóa đơn trong 12 kỳ gần nhất; số phản ánh đang xử lý lấy theo trạng thái `IN_PROGRESS`. Đây là số liệu tổng hợp khi tải dashboard, không phải dữ liệu tổng lưu thêm trong Firestore.

## 3. Vòng đời ảnh

Ảnh không được lưu trong Firebase Storage. Luồng dùng Android Photo Picker và Cloudinary unsigned upload:

1. Người dùng chọn tối đa ba ảnh bằng `ImagePickerHelper`.
2. `ImageCompressor` đọc ảnh trên luồng nền, giảm cạnh dài tối đa 1280 px và mã hóa JPEG chất lượng 80.
3. `ImageUploader` gửi multipart REST request đến Cloudinary với `file` và `upload_preset`.
4. Ứng dụng chỉ nhận và lưu `secure_url` vào Firestore; không lưu nội dung bitmap trong document.
5. Nếu upload lỗi hoặc chưa xong, thao tác tạo document không được tiếp tục.

Cloud name và tên unsigned preset nằm trong `AppConfig`; API secret không nằm trong ứng dụng hay repository. Ảnh dùng các thư mục `chungcu/avatars`, `chungcu/announcements`, `chungcu/tickets` và `chungcu/building`. Do dùng unsigned upload, ứng dụng không thể xóa ảnh Cloudinary trực tiếp; xóa một document Firestore không đồng nghĩa ảnh đã bị xóa.

## 4. Quyền truy cập và tính toàn vẹn

- Người dùng mới luôn là RESIDENT/PENDING; việc gán căn và kích hoạt do admin thực hiện.
- Chỉ admin ACTIVE được tạo hóa đơn.
- Cư dân ACTIVE chỉ đọc hóa đơn có `apartmentId` bằng căn được gán trong hồ sơ.
- Chỉ admin ACTIVE được đọc toàn bộ hóa đơn.
- Sau phát hành, chỉ cho phép UNPAID → PAID; không cho sửa giá trị tiền/căn/kỳ và không cho xóa hóa đơn.
- Chỉ cư dân ACTIVE được tạo phản ánh cho căn của mình; admin xử lý theo thứ tự OPEN → IN_PROGRESS → RESOLVED.
- Catch-all rule mặc định từ chối các truy cập không được khai báo.

Rules hiện có trong repository phải được A tích hợp/deploy theo quy trình nhóm. Không xem việc build ứng dụng là bằng chứng Rules đã deploy hoặc quyền đã được kiểm thử trên môi trường Firebase.

## 5. Dữ liệu demo và cách kiểm chứng

Dữ liệu seed được mô tả trong `docs/seed/seed-data.json` và hướng dẫn tại `docs/seed/README.md`: 10 căn hộ, 1 admin, 6 cư dân, 30 hóa đơn trải trên ba kỳ, ba thông báo và bốn phản ánh. UID trong file seed là khóa thay thế; cần điền UID thật sau khi tạo tài khoản trong Firebase Authentication. Mật khẩu demo được đặt trực tiếp trong Firebase Console và không lưu trong repository.

Các kiểm tra unit đã có cho phép tính tổng tiền, giới hạn từng khoản, định dạng tiền VND và các điều kiện cốt lõi trong khối Rules hóa đơn. Chúng không thay thế kiểm thử end-to-end trên Firebase Rules Emulator/Console. Tại thời điểm viết chương này, chưa có bằng chứng về một lượt kiểm thử demo hoàn chỉnh trên thiết bị thật; trạng thái đó cần được nhóm ghi nhận sau khi chạy thực tế.

## 6. Giới hạn và lưu ý

- Giao dịch tạo/trả hóa đơn bảo đảm chống tạo trùng ở server; kiểm tra giao diện không thay thế transaction hoặc Rules.
- Dashboard chỉ tính trên phạm vi 12 kỳ gần nhất; số phản ánh đang xử lý là số lượng kết quả query hiện tại, giới hạn theo Repository.
- Bản seed là dữ liệu mẫu phục vụ demo, không đại diện cho mức phí hoặc dữ liệu cư dân thật.
- Không đưa mật khẩu, API secret, token, UID cá nhân thật hoặc dữ liệu nhạy cảm vào báo cáo/seed đã commit.
