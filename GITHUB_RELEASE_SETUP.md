# Hướng dẫn thiết lập 3 GitHub Secrets ký cố định & xuất Release APK

Workflow `.github/workflows/android-release.yml` chạy ở chế độ **ký cố định nghiêm ngặt**: bắt buộc có đủ 3 GitHub Secrets bên dưới để đảm bảo mọi bản APK phát hành về sau đều có chung 1 chữ ký số và **cài đè cập nhật trực tiếp** lên bản cũ trên điện thoại Android / One UI 6.1.

---

## Bước 1: Tạo tệp Keystore cố định (chỉ làm 1 lần duy nhất)

Chạy lệnh sau trên máy cá nhân (đã cài JDK / Android Studio). **Bắt buộc giữ nguyên `-alias upload`** để khớp cấu hình ký của dự án:

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

> **Quan trọng:** Hãy sao lưu tệp `my-upload-key.jks` cùng mật khẩu ra ổ cứng ngoài hoặc trình quản lý mật khẩu. Nếu mất tệp này và tạo khóa mới, bạn sẽ phải gỡ bản cũ trước khi cài bản mới. Tuyệt đối **không** đẩy tệp `.jks` lên Git (đã được chặn sẵn trong `.gitignore`).

---

## Bước 2: Mã hóa Keystore sang chuỗi Base64

- **Linux / macOS:**
  ```bash
  base64 -i my-upload-key.jks | tr -d '\n'
  ```
- **Windows PowerShell:**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Clipboard
  ```
  *(Lệnh Windows tự copy chuỗi Base64 vào clipboard để dán thẳng lên GitHub).*

---

## Bước 3: Khai báo đủ 3 Secrets trên GitHub

Mở kho GitHub của bạn → **Settings → Secrets and variables → Actions → New repository secret**, tạo đúng 3 mục:

| Tên Secret | Giá trị |
| :--- | :--- |
| `KEYSTORE_BASE64` | Chuỗi Base64 lấy ở Bước 2 |
| `STORE_PASSWORD` | Mật khẩu kho khóa (*keystore password*) đặt ở Bước 1 |
| `KEY_PASSWORD` | Mật khẩu khóa (*key password*, thường trùng `STORE_PASSWORD`) |

---

## Bước 4: Phát hành & Kiểm tra chữ ký cố định

- **Cách A (Đẩy tag phiên bản):**
  ```bash
  git tag v1.0.0
  git push origin v1.0.0
  ```
- **Cách B (Chạy thủ công):** Vào tab **Actions → Build & Release Signed Android APK → Run workflow**.

### Điều workflow tự đảm bảo ở mỗi bản phát hành:
1. Thiếu bất kỳ Secret nào trong 3 khóa, sai mật khẩu, hoặc sai alias `upload` → **dừng lỗi ngay**, không bao giờ xuất nhầm bản lệch chữ ký.
2. Tự lấy `versionName` từ tag (`v1.1.0` → `1.1.0`) và tự tăng `versionCode` theo số lượt chạy GitHub Actions (`GITHUB_RUN_NUMBER`) để cài đè cập nhật mượt.
3. Tự chạy `apksigner verify --print-certs` sau build và in **Cert SHA-256** lên trang **GitHub Releases** — chỉ cần thấy dòng **Cert SHA-256** giống hệt bản trước là chắc chắn cài đè cập nhật 100% thành công.
