# Firebase Rules và Emulator

## Cài đặt

Cài Node.js LTS, sau đó mở PowerShell mới và chạy:

```powershell
npm install -g firebase-tools
firebase login
```

Nếu PowerShell chặn script, chạy:

```powershell
Set-ExecutionPolicy RemoteSigned -Scope CurrentUser
```

## Deploy Rules

Chỉ A deploy Rules và indexes:

```powershell
firebase deploy --only firestore:rules,firestore:indexes
```

Người khác sửa khối Rules thuộc feature mình qua Pull Request rồi báo A deploy.

## Chuẩn bị dữ liệu thử

- Tạo tài khoản ADMIN thật trong Firebase Authentication.
- Tạo document `users/UID` với `displayName`, `email`, `role` là `ADMIN`, `status` là `ACTIVE`, `apartmentId` và `avatarUrl` là null, `createdAt` là thời điểm hiện tại.
- Tạo vài căn hộ, trong đó có căn `A-101`.
- Tạo một cư dân ACTIVE được gán căn `A-101` và một cư dân PENDING.

## Kiểm thử bằng Rules Playground

Trong Firebase Console, mở Firestore → tab Rules → Rules playground. Với thao tác cần đăng nhập, chọn Authenticated và nhập UID phù hợp.

| Ca | Đăng nhập là | Thao tác | Kết quả mong đợi |
|---:|---|---|---|
| 1 | Chưa đăng nhập | get `users/bất kỳ` | Từ chối |
| 2 | Cư dân ACTIVE | get `users/UID` của chính mình | Cho phép |
| 3 | Cư dân ACTIVE | get `users/UID` người khác | Từ chối |
| 4 | Cư dân PENDING | get `users/UID` của chính mình | Cho phép (để role gate hoạt động) |
| 5 | Cư dân PENDING | get `apartments/A-101` | Từ chối |
| 6 | Cư dân ACTIVE | update `users/UID` của mình, chỉ đổi `displayName` | Cho phép |
| 7 | Cư dân ACTIVE | update `users/UID` của mình, đổi `role` thành ADMIN | Từ chối |
| 8 | Cư dân ACTIVE | update `users/UID` của mình, đổi `status` | Từ chối |
| 9 | Người dùng mới (chưa có hồ sơ) | create `users/UID` của mình với role ADMIN | Từ chối |
| 10 | Người dùng mới | create `users/UID` của mình với status ACTIVE | Từ chối |
| 11 | Admin | list users | Cho phép |
| 12 | Admin | update `users/UID` cư dân: status ACTIVE kèm apartmentId của căn có thật | Cho phép |
| 13 | Admin | update `users/UID` cư dân: status ACTIVE kèm apartmentId căn không tồn tại | Từ chối |
| 14 | Admin | update `users/UID` của chính admin | Từ chối |
| 15 | Admin | delete `users/bất kỳ` | Từ chối |
| 16 | Admin | create `apartments/A-102` hợp lệ (code A-102, floor 1, areaM2 65, maxResidents 4, active true) | Cho phép |
| 17 | Admin | create `apartments/A-103` với floor -1 | Từ chối |
| 18 | Cư dân ACTIVE (căn A-101) | get `apartments/A-101` | Cho phép |
| 19 | Cư dân ACTIVE (căn A-101) | get `apartments/A-102` | Từ chối |
| 20 | Cư dân ACTIVE | create hoặc update `apartments/bất kỳ` | Từ chối |
| 21 | Bất kỳ ai | đọc hoặc ghi invoices, tickets, announcements | Từ chối (chưa có luật) |

Ca tạo hồ sơ hợp lệ (RESIDENT, PENDING, `createdAt` bằng thời điểm server) khó mô phỏng trong Playground nên sẽ kiểm tra thật bằng app ở T13.

## Emulator (tùy chọn)

Khởi chạy Firestore Emulator:

```powershell
firebase emulators:start --only firestore
```

App chưa được cấu hình trỏ vào emulator, nên hiện chỉ dùng Rules Playground để kiểm thử.
