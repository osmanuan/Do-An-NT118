# Android CI/CD và release APK

## CI

Workflow [`android-ci.yml`](../.github/workflows/android-ci.yml) chạy khi có push lên `main` hoặc pull request vào `main` có thay đổi trong `app/StudyY/`. Workflow chạy:

- `assembleDebug`
- `testDebugUnitTest`
- `lintDebug`

APK debug được lưu trong GitHub Actions artifact trong 14 ngày.

Runner GitHub hiện dùng Android SDK 36 cho CI/release; cấu hình mặc định của app vẫn giữ SDK 37 và có thể build local khi SDK 37 được cài.

## Release

Workflow [`android-release.yml`](../.github/workflows/android-release.yml) chạy khi push tag SemVer dạng `v1.2.3`. Workflow ký `release` APK và tạo GitHub Release có file `StudyY-1.2.3.apk`.

Tạo bốn repository secrets:

| Secret | Giá trị |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Nội dung keystore release đã mã hóa Base64 một dòng |
| `ANDROID_KEYSTORE_PASSWORD` | Mật khẩu keystore |
| `ANDROID_KEY_ALIAS` | Alias của key |
| `ANDROID_KEY_PASSWORD` | Mật khẩu của key |

Mã hóa keystore trên PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes('.\release.keystore')) | Set-Clipboard
```

Tạo release:

```bash
git tag v1.0.0
git push origin v1.0.0
```

`versionName` lấy từ tag bỏ tiền tố `v`; `versionCode` được tạo từ `major.minor.patch` theo công thức `major * 1_000_000 + minor * 1_000 + patch`.
