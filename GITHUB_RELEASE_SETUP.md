# Hướng dẫn tạo 3 GitHub Secrets ngay trên GitHub & xuất Release APK cố định

Bạn **không cần cài JDK hay chạy lệnh trên máy cá nhân**. Toàn bộ bước tạo khóa ký cố định được thực hiện 1 lần duy nhất ngay trên trình duyệt GitHub rồi xóa workflow tạo khóa đi.

---

## Bước 1: Chạy workflow tạo khóa 1 lần ngay trên GitHub

1. *(Khuyến nghị bảo mật)* Đảm bảo kho GitHub đang ở chế độ **Private** trước khi tạo khóa.
2. Vào tab **Actions** → chọn **Generate Signing Keystore (Run Once & Delete)** → bấm **Run workflow**.
3. Đợi ~20 giây chạy xong, mở lượt chạy đó và tải Artifact **`lumaslide-keystore-secrets-DELETE-AFTER-USE`** ở cuối trang.

> Workflow tự động tạo khóa chuẩn `-alias upload`, tự sinh mật khẩu mạnh 24 ký tự, kiểm thử giải mã ngược thành công và không bao giờ in giá trị bí mật ra log.

---

## Bước 2: Nhập đủ 3 Secrets trên GitHub

Giải nén gói Artifact vừa tải và dán nội dung của 3 tệp `.txt` vào **Settings → Secrets and variables → Actions → New repository secret**:

| Tên Secret | Lấy nội dung từ tệp |
| :--- | :--- |
| `KEYSTORE_BASE64` | `KEYSTORE_BASE64.txt` |
| `STORE_PASSWORD` | `STORE_PASSWORD.txt` |
| `KEY_PASSWORD` | `KEY_PASSWORD.txt` |

*(Nên lưu giữ riêng tệp `my-upload-key.jks` + mật khẩu ở nơi sao lưu cá nhân an toàn; tuyệt đối không commit tệp `.jks` lên Git).*

---

## Bước 3: Xóa sạch lượt chạy & xóa workflow tạo khóa

Sau khi đã lưu đủ 3 Secrets:
1. Vào lại lượt chạy **Generate Signing Keystore (Run Once & Delete)** → bấm menu `...` góc phải → **Delete workflow run** (hủy Artifact chứa khóa ngay lập tức).
2. Mở tệp `.github/workflows/generate-keystore-once.yml` trên GitHub → bấm biểu tượng thùng rác **Delete file** → **Commit changes**.

---

## Bước 4: Build & Phát hành APK cập nhật cố định chữ ký

Từ lúc này, mỗi khi bạn cần xuất bản hoặc cập nhật ứng dụng:
- **Cách A (Tạo tag phiên bản):** Tạo tag `v1.0.0`, `v1.1.0`, … trên GitHub (hoặc `git tag v1.0.0 && git push origin v1.0.0`).
- **Cách B (Chạy thủ công):** Mở tab **Actions → Build & Release Signed Android APK → Run workflow**.

Workflow chính `.github/workflows/android-release.yml` sẽ tự động:
- Kiểm tra đủ 3 Secrets & mật khẩu/alias `upload` (dừng lỗi ngay nếu thiếu, không bao giờ xuất nhầm bản lệch chữ ký).
- Tự lấy `versionName` từ tag và tăng `versionCode` theo số lượt chạy GitHub Actions để cài đè cập nhật mượt trên One UI 6.1.
- Xác minh chữ ký sau build bằng `apksigner` và in **Cert SHA-256** cố định cùng tệp `.apk` và `.sha256` lên mục **GitHub Releases**.
