# PROJECT_RULES.md — Quy tắc chung đồ án Quản lý chung cư

Dành cho AI/Agent chạy trên máy (Visual Studio, VS Code) và cho cả nhóm A, B, C.
**Agent PHẢI đọc toàn bộ file này (trừ Phụ lục) trước MỖI lượt làm việc.** Nếu người dùng không nhắc, tự đọc.

---

## 0. Mở đầu mỗi lượt

Người dùng ra lệnh theo mẫu:

> Đọc PROJECT_RULES.md. Tôi là [A|B|C]. Làm việc [Txx]. [Ghi chú thêm nếu có]

Agent làm theo đúng thứ tự:

1. Đọc file này. Tra Txx ở **Phụ lục A** để biết người phụ trách, phạm vi file và các việc phải xong trước.
2. Nếu người dùng không nêu Txx, Txx không thuộc người đó, hoặc yêu cầu vượt mô tả của Txx: **DỪNG và hỏi đúng 1 câu ngắn.**
3. Kiểm tra phụ thuộc (mục 1.6). Thiếu thì dừng, báo, không làm tiếp.
4. In kế hoạch ngắn (tối đa 8 dòng): file sẽ tạo, file sẽ sửa, file dùng chung sẽ đụng (nếu có). Rồi mới làm.
5. Cuối lượt báo cáo theo mục 10.

---

## 1. NGUYÊN TẮC VÀNG: không làm dư, không gây conflict

1.1. **Một lượt = một Txx.** Không gộp việc, không "làm luôn việc kế tiếp cho tiện".

1.2. **Chỉ tạo hoặc sửa file nằm trong phạm vi của Txx** (Phụ lục A) và các file dùng chung theo đúng quy tắc mục 5. Cần đụng file ngoài phạm vi thì DỪNG và hỏi.

1.3. **Cấm tuyệt đối** (trừ khi Txx yêu cầu rõ):
- refactor, đổi tên lớp/hàm/biến/file/package, di chuyển file;
- format lại code, sắp xếp lại import, đổi indent, đổi dấu ngoặc, sửa comment hay chính tả ở dòng không liên quan;
- xóa code, comment, resource đang có mà Txx không nhắc;
- thêm tính năng, màn hình, tham số, cấu hình ngoài mô tả của Txx;
- tạo file thừa (README phụ, file demo, file test ngoài Txx, bản sao "tạm");
- nâng version Gradle, AGP, Kotlin/Java, thư viện;
- đổi schema Firestore, hằng số, model dùng chung (`core/model/`);
- sửa file thuộc người khác (xem mục 4 và 5).

1.4. **Diff nhỏ nhất đủ để hoàn thành Txx.** Không chạm vào dòng không cần.

1.5. **Không chắc thì hỏi, không đoán.** Không bịa tên class, tên trường, id view, endpoint. Cái gì chưa có thì dừng và báo.

1.6. **Kiểm tra phụ thuộc trước khi code.** "Đã có" nghĩa là file/class tương ứng tồn tại trong nhánh đang làm (sau khi người dùng đã `git pull --rebase origin develop`). Agent kiểm tra bằng cách tìm file/class trong thư mục. Thiếu phụ thuộc: dừng, báo "Thiếu T.. của [người], chưa merge", **không** tạo stub hay bản sao thay thế.

1.7. **Giữ nguyên chức năng đang chạy.** Không phá luồng đã có (đăng nhập, đăng ký, Firestore...). Sửa gì cũng phải đảm bảo phần đã có vẫn chạy.

1.8. **Git: Agent không tự thay đổi lịch sử.** Chỉ được dùng lệnh đọc (`git status`, `git diff`, `git log`, `git branch`). KHÔNG tự `commit`, `push`, `merge`, `rebase`, `reset`, `checkout`, `stash`, `clean` trừ khi người dùng yêu cầu rõ trong lượt đó. Gặp conflict: không tự giải quyết bằng cách xóa code của người khác; báo người dùng.

1.9. **Bí mật:** không ghi mật khẩu, API key, API secret, token vào code, tài liệu hay log. Cloudinary chỉ có cloud name và tên unsigned preset.

---

## 2. Dự án và công nghệ (đã chốt, không tự đổi)

| Hạng mục | Quyết định |
|---|---|
| Ứng dụng | Quản lý chung cư, 2 vai trò: ADMIN, RESIDENT |
| Ngôn ngữ | **Java** (không Kotlin) |
| Package gốc | `com.example.quanlychungcu`, minSdk 26 |
| Giao diện | **XML + Material 3**, không Jetpack Compose |
| Điều hướng | Mỗi màn hình là một Activity; `startActivity(intent)`; dữ liệu qua `putExtra` |
| Kiến trúc | Activity → ViewModel (LiveData) → Repository → Firestore |
| Tiêm phụ thuộc | `AppContainer` + constructor. **Không Hilt, Koin** |
| Backend | Firebase (một project chung, gói Spark): Authentication email/password + Cloud Firestore. **Không Firebase Storage, không Cloud Functions** |
| Ảnh | Cloudinary REST (unsigned preset). Không SDK Cloudinary, không Glide |
| Thanh toán | Không cổng thanh toán; admin bấm "Xác nhận đã thu" |
| Thư viện được dùng | AndroidX/Material cần thiết (appcompat, activity, lifecycle ViewModel + LiveData, recyclerview, cardview, constraintlayout, coordinatorlayout, viewpager2), Firebase BoM + `firebase-auth` + `firebase-firestore`, JUnit cho unit test |
| Thư viện cấm | Mọi thư viện bên thứ ba khác (Glide, Picasso, Retrofit, OkHttp, Hilt, Koin, Room, Compose...) |

Cần thêm thư viện: **chỉ A sửa `libs.versions.toml` / `build.gradle`**. Agent không tự thêm; báo người dùng để hỏi A.

---

## 3. Quy tắc code Java

- `onCreate` chỉ gọi các hàm nhỏ: `initViews()`, `setupToolbar()`, `setupList()`, `observeViewModel()`, `loadData()`... Mỗi hàm một nhiệm vụ.
- Activity/Adapter chỉ hiển thị và nhận thao tác. **Không gọi Firestore trực tiếp trong Activity.** Firestore chỉ nằm trong Repository.
- ViewModel không giữ `Context` hay `View`. ViewModel nhận Repository qua constructor (dùng `ViewModelProvider.Factory`).
- Repository trả kết quả qua `DataCallback<T>` (`onSuccess(T)`, `onError(String)`). Trạng thái màn hình dùng `UiState<T>` (LOADING, SUCCESS, EMPTY, ERROR).
- Model là POJO: constructor rỗng, getter/setter, `implements Serializable`, **không thêm hàm logic** (hàm `isXxx()` hay `getXxx()` thừa sẽ bị Firestore ghi thành trường). `id` dùng `@DocumentId`; chỉ `createdAt` và `updatedAt` dùng `@ServerTimestamp Date`. Tạo mới bằng `set(model)`; **sửa document đã có phải dùng `update(Map)`** (kèm `FieldValue.serverTimestamp()` cho `updatedAt`), không `set(model)` để khỏi ghi đè `createdAt`.
- Mọi danh sách có `limit` (tối đa 50) và đủ 3 trạng thái: đang tải, rỗng, lỗi.
- Listener realtime (`addSnapshotListener`) phải gỡ ở `onCleared()` hoặc `onStop()`.
- Tiền luôn là `long` (VND). Cấm `float`/`double` cho tiền.
- Không `catch` rồi bỏ qua lỗi; luôn báo lỗi bằng thông báo tiếng Việt cho người dùng.
- Không dùng `Thread.sleep`, không chặn luồng chính. Việc nặng (nén ảnh, upload, tải ảnh) chạy trên `ExecutorService`, trả kết quả về luồng chính bằng `Handler(Looper.getMainLooper())`.
- Không ghi log dữ liệu nhạy cảm (email, token).
- Chữ hiển thị cho người dùng: **tiếng Việt**, nằm trong `strings_<feature>.xml`. Không ghi cứng chữ trong code hay layout.

---

## 4. Cấu trúc package và người sở hữu

```
com.example.quanlychungcu
├─ app/            ChungCuApp, AppContainer, SessionManager      (A)
├─ core/
│  ├─ model/       model theo schema v1 (User, Apartment, ...)   (A)  HỢP ĐỒNG CHUNG
│  ├─ common/      DataCallback, UiState, IntentKeys, Routes     (A)
│  ├─ ui/          InsetsHelper, dialog, view dùng chung         (C)
│  ├─ image/       AppConfig, ImageUploader, ImageCompressor,
│  │               ImageLoader, ImagePickerHelper,
│  │               ImageAttachmentView                           (B)
│  └─ util/        MoneyFormatter, DateFormatter                 (B)
└─ feature/
   ├─ auth/          login, register, splash, role gate          (A)
   ├─ home/          AdminHome, ResidentHome                     (A)
   ├─ apartment/     căn hộ, duyệt cư dân, căn của tôi           (A)
   ├─ profile/       hồ sơ, avatar                               (A)
   ├─ announcement/  data + admin CRUD (C), cư dân xem (A)       (C, A)
   ├─ invoice/       hóa đơn, xác nhận thu, dashboard            (B)
   └─ ticket/        phản ánh                                    (C)
```

Mỗi feature có `data/` (Repository), `ui/` (Activity, Adapter, ViewModel), `model/` (nếu model chỉ dùng riêng).

- **Không sửa file trong khu vực của người khác.** Cần đổi (ví dụ cần thêm trường vào model) thì dừng, báo người dùng để báo chủ khu vực.
- Dùng lớp của người khác qua đúng API của họ, không sao chép sang bản riêng.
- Model trong `core/model/` là hợp đồng chung: không tự thêm, đổi, xóa trường.

### Điều hướng

- Chuyển màn hình bằng `startActivity(intent)`; khóa `putExtra` khai báo trong `IntentKeys`; model truyền đi phải `Serializable`.
- Từ Home sang màn hình của feature khác dùng `Routes.open(context, key)` (tên lớp dạng chuỗi) để không lỗi biên dịch khi màn hình của người kia chưa merge.
- `Routes` đã khai báo sẵn key và tên lớp đầy đủ của các màn hình menu (A làm ở T03). Chủ feature phải đặt Activity **đúng tên và đúng package** đã khai báo. Bắt buộc đổi thì chỉ sửa đúng dòng của màn hình mình và báo cả nhóm. Màn hình chưa tồn tại thì `Routes.open` hiện thông báo "Chức năng chưa sẵn sàng" thay vì crash.
- Đăng xuất: xóa session, gỡ listener, mở lại màn hình đăng nhập với `FLAG_ACTIVITY_CLEAR_TASK`.

---

## 5. File dùng chung (cổng kiểm soát)

| File/khối | Quy tắc |
|---|---|
| `build.gradle`, `app/build.gradle`, `libs.versions.toml`, `settings.gradle` | **Chỉ A sửa.** Người khác cần gì thì báo. |
| `app/google-services.json` | Được commit. Không sửa, không thay. |
| `AndroidManifest.xml` | Chỉ **thêm** khối `<activity>` của màn hình mình. Không sửa, không xóa, không đổi thứ tự khối khác. |
| `core/common/Routes.java` | Đã khai báo sẵn ở T03. Chỉ sửa đúng dòng của màn hình mình khi bắt buộc đổi tên hoặc package. |
| `app/AppContainer.java` | A tạo khung ở T03. Mỗi feature chỉ thêm field và getter Repository của mình trong khối `// ===== BEGIN <feature> =====` ... `// ===== END <feature> =====`, không sửa khối khác. |
| `core/common/IntentKeys.java` | Mỗi feature chỉ thêm hằng số của mình trong khối BEGIN/END riêng. |
| `firestore.rules` | Mỗi người chỉ sửa khối của feature mình, nằm giữa `// ===== BEGIN <feature> =====` và `// ===== END <feature> =====`. Mặc định luôn **từ chối**. **Chỉ A deploy.** |
| `firestore.indexes.json` | Chỉ thêm index của query mình, không đụng index khác. |
| `res/values/strings_<feature>.xml` | Mỗi feature một file strings riêng. Không đưa chuỗi của mình vào file của người khác. |
| `res/values/colors.xml`, `themes.xml`, `styles.xml`, `dimens.xml` | **C quản lý.** Người khác cần style/màu mới thì báo C. |
| `res/values-night/` | C. |
| `core/model/*` | A. Hợp đồng chung. |

Đặt tên resource có tiền tố feature để không trùng: layout `activity_<feature>_<màn hình>.xml`, `item_<feature>_<tên>.xml`; drawable `ic_<tên>`, `bg_<tên>`.

---

## 6. Dữ liệu Firestore (hợp đồng chung, không tự đổi)

Tiền là `Long` VND. Thời gian do server ghi.

**Hằng số:** Role `ADMIN`, `RESIDENT` · Tài khoản `PENDING`, `ACTIVE`, `LOCKED` · Hóa đơn `UNPAID`, `PAID` (quá hạn tính khi `UNPAID` và quá `dueAt`, không lưu) · Phản ánh `OPEN`, `IN_PROGRESS`, `RESOLVED` · Danh mục `ELECTRIC`, `WATER`, `ELEVATOR`, `SECURITY`, `CLEANING`, `OTHER`.
Các hằng số này là lớp trong `core/model/` (`Role`, `UserStatus`, `InvoiceStatus`, `TicketStatus`, `TicketCategory`, `FirestoreCollections`, `Limits`). Dùng chúng, không ghi chuỗi thô trong code.

| Collection (ID) | Trường |
|---|---|
| `users` (uid) | displayName, email, role, status, apartmentId (null), avatarUrl (null), createdAt |
| `apartments` (mã căn, vd `A-101`) | code, floor (Int), areaM2 (Double), maxResidents (Int), active (Boolean) |
| `announcements` (tự sinh) | title, body, imageUrls (List, tối đa 3), createdBy, createdAt, updatedAt |
| `invoices` (`apartmentId_YYYY-MM`) | apartmentId, period, electricityVnd, waterVnd, serviceVnd, parkingVnd (mỗi khoản 0 đến 100.000.000), totalVnd (đúng bằng tổng 4 khoản, > 0), dueAt, status, createdBy, createdAt, paidAt (null), paidBy (null), updatedAt |
| `tickets` (tự sinh, giữ ID khi thử lại) | apartmentId, createdBy, title, description, category, imageUrls (tối đa 3), status, resolution (null khi chưa xử lý, bắt buộc có khi `RESOLVED`), createdAt, updatedAt |

**Quy tắc nghiệp vụ:**
- Đăng ký luôn tạo `users/uid` với role `RESIDENT`, status `PENDING`, apartmentId và avatarUrl là null. Cư dân chỉ sửa `displayName`, `avatarUrl`; chỉ admin sửa `status`, `apartmentId`.
- Admin tạo bằng Console: tạo trong Authentication rồi tạo tay `users/UID` role `ADMIN`, status `ACTIVE`.
- Căn hộ không xóa cứng (dùng `active=false`).
- Hóa đơn: tạo bằng **transaction** (ID đã có thì báo "Kỳ này đã có hóa đơn"); sau phát hành không sửa tiền, căn, kỳ; chỉ chuyển `UNPAID` → `PAID` một lần, bằng transaction.
- Phản ánh: cư dân tạo `OPEN`, không sửa sau khi gửi; admin chỉ đổi `status` (đúng thứ tự `OPEN` → `IN_PROGRESS` → `RESOLVED`), `resolution`, `updatedAt`.
- Không xóa cứng hóa đơn, phản ánh.
- Quyền thật do **Firestore Rules** quyết định. Ẩn nút trên giao diện không thay thế Rules.
- `PENDING`/`LOCKED` không vào được app; chỉ được tự đọc hồ sơ để role gate hoạt động.

**Query chính** (phải khớp quyền truy cập):

| Màn hình | Query |
|---|---|
| Hóa đơn cư dân | `invoices` where apartmentId == căn của mình, orderBy period giảm dần, limit 20 |
| Hóa đơn admin theo kỳ | where period == kỳ chọn, orderBy apartmentId, limit 50 |
| Phản ánh của tôi | `tickets` where createdBy == uid, orderBy createdAt giảm dần, limit tối đa 50 |
| Admin lọc phản ánh | where status == trạng thái chọn, orderBy createdAt giảm dần, limit tối đa 50 |
| Bảng tin | `announcements` orderBy createdAt giảm dần, limit 20 |

---

## 7. Ảnh (Cloudinary, không thư viện)

- Luồng: chọn ảnh (photo picker AndroidX, không cần xin quyền) → `ImageCompressor` (cạnh dài tối đa 1280px, JPEG chất lượng 80, chạy nền) → `ImageUploader` POST multipart tới `https://api.cloudinary.com/v1_1/<cloud_name>/image/upload` với `file` và `upload_preset` → nhận `secure_url` → Firestore **chỉ lưu URL**.
- Hiển thị bằng `ImageLoader` tự viết (chạy nền, `LruCache`, giảm kích thước khi decode, thêm tham số biến đổi vào URL). Không dùng Glide.
- Cloud name và tên preset nằm trong `core/image/AppConfig.java`. **Không bao giờ có API key/secret** trong repo.
- Thư mục Cloudinary: `chungcu/avatars` (1 ảnh), `chungcu/announcements` (≤ 3), `chungcu/tickets` (≤ 3), `chungcu/building` (≤ 3, Could).
- Tối đa 3 ảnh mỗi mục. Ảnh thứ 4 phải bị chặn ở giao diện.
- Upload chưa xong hoặc lỗi → **không lưu document**; báo lỗi tiếng Việt và cho thử lại.
- Unsigned upload không xóa được ảnh từ app. Không được tuyên bố đã xóa ảnh khi chỉ xóa document.
- Mọi màn hình dùng ảnh phải gọi `ImagePickerHelper`, `ImageUploader`, `ImageLoader` đã có, không viết bản riêng.

---

## 8. Giao diện và resource

- Không ghi cứng màu hex hay `textSize` trong layout. Dùng theme, styles, dimens.
- Mọi chữ hiển thị là tiếng Việt, đặt trong strings.
- Vùng chạm tối thiểu **48dp**.
- Xử lý insets (thanh trạng thái, thanh cử chỉ) ở **mọi** màn hình bằng `InsetsHelper`.
- Danh sách có trạng thái đang tải, rỗng, lỗi (dùng layout dùng chung của C).
- Tên view id: tiền tố loại + PascalCase (`tvTicketTitle`, `btnSubmit`, `rvInvoices`, `ivAvatar`, `etEmail`). Không đổi id view đang được dùng.
- Activity đặt tên `<Feature><Màn hình>Activity` (vd `TicketCreateActivity`).
- Không thêm hiệu ứng, animation, màu, style mới ngoài mô tả của Txx.

---

## 9. Git (cho người và để Agent nhắc đúng)

- Nhánh: `main` (ổn định, gắn tag), `develop` (tích hợp), `feature/<a|b|c>-<Txx>-<slug>` (mỗi việc một nhánh, ví dụ `feature/c-T28-ticket-create`).
- Mọi code vào `develop` qua Pull Request. Review chéo: A được B review, B được C review, C được A review. Merge bằng **Squash and merge**.
- Commit message: `<type>(<scope>): <mô tả> [Txx]`, type thuộc `feat`, `fix`, `refactor`, `docs`, `test`, `chore`. Ví dụ: `feat(ticket): tạo phản ánh kèm ảnh [T28]`.
- Trước khi làm Txx: mọi việc ở cột "Cần xong trước" đã merge vào `develop`; tạo nhánh từ `develop` mới nhất.
- Trước khi mở PR: `git pull --rebase origin develop`, build sạch, tự đọc lại `git diff` để chắc không có thay đổi ngoài phạm vi.
- Không commit: `local.properties`, `build/`, `.idea/` cá nhân, keystore, bất kỳ secret nào. `google-services.json` được commit (repo công khai nên Rules phải deny mặc định).
- Tag: `v0.1` (D7), `v0.2` (D14), `v0.9` (D21, feature freeze), `rc` (D26, code freeze), `v1.0` (D27–D28).
- Cuối lượt Agent **đề xuất** commit message và tên nhánh, nhưng không tự chạy lệnh.

---

## 10. Báo cáo cuối lượt (bắt buộc, đúng định dạng này)

1. **Txx** đã làm và kết quả (1–2 câu).
2. **File đã tạo** (mỗi file một dòng).
3. **File đã sửa** (mỗi file một dòng).
4. **File dùng chung đã đụng** (AndroidManifest, Routes, rules, strings...): mỗi dòng ghi thêm gì.
5. **Build:** nếu chạy được `.\gradlew.bat assembleDebug` (Windows) thì chạy và ghi kết quả thật. Không chạy được thì nói rõ; **không khẳng định đã build thành công nếu chưa chạy.**
6. **Điểm tôi cần tự kiểm tra trên máy ảo/máy thật.**
7. **Việc không làm vì ngoài phạm vi, hoặc cần hỏi.**
8. **Đề xuất** tên nhánh và commit message.

---

## 11. Checklist trước khi kết thúc lượt

- [ ] Chỉ làm đúng một Txx, không thêm tính năng.
- [ ] Mọi file đã đụng đều nằm trong Phụ lục A hoặc là file dùng chung đúng quy tắc mục 5.
- [ ] Không refactor, không format lại, không đổi tên, không xóa code không liên quan.
- [ ] Không thêm thư viện, không sửa Gradle (trừ A).
- [ ] Không có màu hex, `textSize`, chữ tiếng Anh ghi cứng trong layout; mọi chữ nằm trong strings.
- [ ] Vùng chạm ≥ 48dp, có xử lý insets.
- [ ] Không gọi Firestore trong Activity; không có API key/secret/token.
- [ ] Ảnh đi qua `ImageUploader`/`ImageLoader`, tối đa 3, lỗi thì không lưu document.
- [ ] Đã gỡ listener realtime.
- [ ] Đã báo cáo đúng định dạng mục 10, trung thực về việc build/kiểm thử.

---

## Phụ lục A. Bảng việc, phạm vi file và phụ thuộc

Ký hiệu: M = Must, S = Should, C = Could. "Phạm vi" là nơi được phép tạo/sửa. Đường dẫn tính từ `com.example.quanlychungcu` (code) và `res/` (resource). Với việc nằm ngoài code (docs, slide), phạm vi là thư mục `docs/`.

| ID | Người | Ưu | Phạm vi | Cần xong trước |
|---|---|---|---|---|
| T01 | A | M | gốc repo, gradle, `.gitignore`, `README.md` | — |
| T02 | A | M | `app/google-services.json`, cấu hình Firebase trong gradle | T01 |
| T03 | A | M | `app/`, `core/common/`, `res/values/strings_common.xml` (1 chuỗi), và 2 thay đổi trong `AndroidManifest.xml` (thuộc tính `android:name` của application, quyền INTERNET) | T01, T02 |
| T04 | A | M | `core/model/` | T01 |
| T05 | C | M | `res/values/` (colors, themes, styles, dimens), `core/ui/InsetsHelper` | T01 |
| T06 | C | M | `core/ui/`, layout dùng chung `res/layout/view_*.xml` | T05 |
| T07 | B | M | `core/image/AppConfig` | T01 |
| T08 | B | M | `core/image/ImageCompressor`, `ImageUploader` | T03, T07 |
| T09 | B | M | `core/image/ImageLoader` | T03 |
| T10 | B | M | `core/image/ImagePickerHelper`, `ImageAttachmentView`, màn hình debug trong `core/image/debug/` | T06, T08 |
| T11 | A | M | `firestore.rules` (khối users, apartments), `firestore.indexes.json`, `docs/emulator.md` | T04 |
| T12 | A | M | `feature/auth/` (đăng nhập) | T03, T05, T06 |
| T13 | A | M | `feature/auth/` (đăng ký) | T04, T11, T12 |
| T14 | A | M | `feature/auth/` (splash, role gate) | T12 |
| T15 | A | M | `feature/home/` | T14 |
| T16 | A | M | `feature/apartment/` (danh sách, chi tiết, thêm, sửa) | T04, T11, T14 |
| T17 | A | M | `feature/apartment/` (duyệt cư dân) | T13, T14, T16 |
| T18 | A | M | `feature/profile/` | T10, T14 |
| T19 | A | M | `feature/apartment/` (căn hộ của tôi) | T15, T16 |
| T20 | C | M | `feature/announcement/data/`, khối rules announcements | T04, T11 |
| T21 | C | M | `feature/announcement/ui/` (admin CRUD kèm ảnh) | T10, T12, T20 |
| T22 | A | M | `feature/announcement/ui/` (cư dân xem) | T09, T14, T20 |
| T23 | B | M | `feature/invoice/data/`, khối rules invoices, index hóa đơn | T04, T11 |
| T24 | B | M | `feature/invoice/ui/` (admin) | T12, T16, T23 |
| T25 | B | M | `feature/invoice/ui/` (cư dân) | T12, T23 |
| T26 | B | M | test của invoice và `core/util/` | T23, T24 |
| T27 | C | M | `feature/ticket/data/`, khối rules tickets, index phản ánh | T04, T11 |
| T28 | C | M | `feature/ticket/ui/` (tạo phản ánh) | T10, T12, T27 |
| T29 | C | M | `feature/ticket/ui/` (cư dân xem) | T09, T12, T27 |
| T30 | C | M | `feature/ticket/ui/` (admin) | T09, T27, T29 |
| T31 | C | M | `feature/ticket/` (hàm kiểm tra chuyển trạng thái, test) | T27, T30 |
| T32 | B | S | `feature/invoice/ui/` (dashboard; chỉ đọc dữ liệu phản ánh qua Repository của C) | T24, T30 |
| T33 | A | M | `firestore.rules` (tích hợp, deploy) | T11, T20, T23, T27 |
| T34 | B | M | `docs/seed/` (dữ liệu mẫu, tài khoản demo; không đổi code app) | T17, T21, T24, T28 |
| T35 | C | M | `docs/test/` (kết quả kiểm thử) | T33, T34 |
| T36 | A | M | build, `README.md`, gỡ màn hình debug, gắn tag | T43, T44, T45 |
| T37 | C | M | `docs/demo-script.md`; slide và video ngoài repo | T35, T45 (quay video sau T36) |
| T38 | B | M | `docs/report/` (chương dữ liệu, ảnh, hóa đơn) | T24, T34 |
| T39 | A | M | `docs/report/` (chương phân tích, thiết kế, phân quyền) | T33, T43 |
| T40 | C | S | `res/values-night/`, phần night của theme | T05, T06 |
| T41 | A | S | `feature/auth/` (quên mật khẩu) | T12 |
| T42 | B | S | `feature/invoice/` (lọc theo kỳ, phân trang) | T24, T25 |
| T43 | A | M | chỉ file trong khu vực của A, chỉ sửa lỗi đã được ghi nhận | T33 |
| T44 | B | M | chỉ file trong khu vực của B, chỉ sửa lỗi đã được ghi nhận | T33, T34 |
| T45 | C | M | chỉ file trong khu vực của C, chỉ sửa lỗi đã được ghi nhận | T35 |
| T46 | B | C | `feature/home/` chỉ qua 1 layout con để A include; cần A đồng ý trước | T10, T15 |
| T47 | C | M | `docs/report/` (khung báo cáo, chương kiểm thử, giao diện) | T30, T31 |

Quy tắc đọc bảng:
- Việc Must không phụ thuộc việc Should/Could. Việc bị cắt được ghi "Đã cắt" (không phải "Xong") và coi như đã thỏa phụ thuộc.
- Việc sửa lỗi T43, T44, T45: chỉ sửa đúng lỗi người dùng nêu, không tối ưu hay dọn dẹp thêm.
- Thứ tự cắt khi trễ: T46 → T40 → T32 → T42 → T41. Không cắt Rules, kiểm thử, sửa lỗi.

---

## Phụ lục B. Mẫu lệnh cho Agent

**Bắt đầu một việc**

> Đọc PROJECT_RULES.md. Tôi là C. Làm việc T28 (cư dân tạo phản ánh). Chỉ làm T28, kiểm tra T10, T12, T27 đã có trong nhánh hiện tại, thiếu thì dừng và báo. Cuối lượt báo cáo đúng mục 10.

**Sửa lỗi nhỏ**

> Đọc PROJECT_RULES.md. Tôi là B. Làm việc T44. Chỉ sửa lỗi này: [mô tả lỗi, màn hình, thông báo lỗi]. Không sửa gì ngoài lỗi này.

**Rà soát trước khi mở PR**

> Đọc PROJECT_RULES.md. Tôi là A, vừa làm T16. Chỉ đọc `git diff` và đối chiếu mục 1 và mục 11. Liệt kê chỗ nào ngoài phạm vi T16 hoặc vi phạm quy tắc. Không sửa gì.

**Khi Agent định làm quá phạm vi**

> Dừng. Quay lại phạm vi T[xx] trong Phụ lục A. Hoàn tác các thay đổi ngoài phạm vi và chỉ giữ phần thuộc T[xx].