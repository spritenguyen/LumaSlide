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

## Bước 4: Tự động Build & Phát hành APK lên GitHub Releases

Từ lúc này, workflow chính `.github/workflows/android-release.yml` sẽ **tự động chạy** trong cả 3 trường hợp:
- **Tự động khi đẩy/đồng bộ code lên nhánh `main` (hoặc `master`):** Tự tạo bản Release mới dạng `v1.0.<số_lượt_build>` gắn nhãn **Latest** kèm file `.apk` và `.sha256` ngay tại mục **Releases**.
- **Khi đẩy tag phiên bản riêng (VD: `v2.0.0`):** Tự tạo Release đúng theo tên tag đó.
- **Chạy thủ công:** Mở tab **Actions → Build & Release Signed Android APK → Run workflow**.

Workflow tự động đảm bảo:
- Kiểm tra đủ 3 Secrets & mật khẩu/alias `upload` (dừng lỗi ngay nếu thiếu, không bao giờ xuất nhầm bản lệch chữ ký).
- Tự tăng `versionCode` theo số lượt chạy GitHub Actions để cài đè cập nhật mượt trên One UI 6.1.
- Xác minh chữ ký bằng `apksigner` và **kiểm chứng ngược bằng `gh release view`** đảm bảo tệp `.apk` thực sự nằm trong mục **Releases** (kèm link tải trực tiếp trong Job Summary).

> **Lưu ý quyền GitHub Actions:** Nếu kho chưa cho phép workflow tạo Release (lỗi 403), vào **Settings → Actions → General → Workflow permissions** và chọn **Read and write permissions**.
