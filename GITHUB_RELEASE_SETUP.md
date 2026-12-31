# Hướng dẫn Build & Xuất APK tự động trên GitHub Releases

Dự án đã được cấu hình sẵn workflow **Build & Release Android APK** tại `.github/workflows/android-release.yml`.

## 1. Chạy ngay (không cần tạo Keystore — xuất Debug APK)
1. Đẩy dự án lên GitHub.
2. Thực hiện một trong hai cách sau:
   - **Cách A (Tạo tag phiên bản):**
     ```bash
     git tag v1.0.0
     git push origin v1.0.0
     ```
   - **Cách B (Chạy thủ công trên web GitHub):** Mở tab **Actions** → chọn **Build & Release Android APK** → bấm **Run workflow** (có thể nhập tên tag như `v1.0.0` hoặc để trống).
3. Sau khi build hoàn tất, vào mục **Releases** của kho GitHub để tải tệp `LumaSlide-<tag>-debug.apk` và tệp kiểm tra `.sha256`.

---

## 2. Chuyển sang xuất Release APK có chữ ký riêng (Khuyến nghị khi phát hành)
Workflow tự động nhận diện bộ 3 **GitHub Secrets** sau. Khi đã khai báo đủ cả 3, workflow sẽ tự động build **Release APK** thay vì Debug APK.

### Bước A: Tạo tệp Keystore trên máy cá nhân (chỉ làm 1 lần)
> Lưu ý: Giữ nguyên `-alias upload` để khớp cấu hình `signingConfigs.release` của dự án.

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

### Bước B: Chuyển tệp Keystore sang chuỗi Base64
- **Linux / macOS:**
  ```bash
  base64 -i my-upload-key.jks | tr -d '\n'
  ```
- **Windows PowerShell:**
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks"))
  ```

### Bước C: Khai báo 3 Secrets trên GitHub
Vào **Settings → Secrets and variables → Actions → New repository secret** và thêm:
1. `KEYSTORE_BASE64`: Chuỗi Base64 thu được ở Bước B.
2. `STORE_PASSWORD`: Mật khẩu kho khóa đã đặt ở Bước A.
3. `KEY_PASSWORD`: Mật khẩu khóa ký (thường giống `STORE_PASSWORD`).

> Tuyệt đối **không** commit tệp `my-upload-key.jks` lên Git (đã được chặn tự động trong `.gitignore`).
