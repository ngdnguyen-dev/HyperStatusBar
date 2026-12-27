# ⚡ HyperStatusBar (KernelSU / Zygisk — Không cần LSPosed)

![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-red?style=flat-square)

Module **KernelSU + Zygisk** tuỳ biến toàn diện thanh trạng thái cho **HyperOS / MIUI** mà **không cần cài LSPosed**, đi kèm **WebUI 100% tiếng Việt** với khung xem trước 1:1 trực tiếp và hỗ trợ **cập nhật trực tiếp ngay trong KernelSU Manager**.

## Tính năng nổi bật
- **Không cần LSPosed**: Nạp thẳng DEX trong bộ nhớ (`InMemoryDexClassLoader`) chỉ duy nhất vào tiến trình `com.android.systemui` thông qua Zygisk API v4; tự đóng thư viện (`DLCLOSE`) ở mọi app khác.
- **Bố cục 2 hàng — 4 góc kéo thả trực quan**: Kéo thả tự do *Đồng hồ, Ngày tháng, Thông báo, Thời tiết, Biểu tượng trạng thái, Wi-Fi, Sóng kép, Tốc độ mạng, Pin, Nhiệt độ Pin/CPU, mA/W* và tuỳ chỉnh lề riêng từng hàng, vùng camera đục lỗ, tỉ lệ trái/phải.
- **Sóng kép iOS / MIUI + 5G/4G + dBm**: Hỗ trợ kiểu sóng kép iOS (4 cột + 4 chấm), MIUI 2 hàng, MIUI dày, bậc thang, chấm tròn; chỉnh riêng cỡ chữ, độ đậm, màu, khoảng cách & độ lệch dọc cho chữ `5G/4G+`.
- **Pin gốc HyperOS chuẩn 100% & Thanh năng lượng pin**: Giữ nguyên icon pin gốc (số % + tia sét sạc nhanh/turbo) không nhảy/nháy nhờ cơ chế gương trực tiếp (`StockBatteryMirrorView`), hoặc chuyển sang pin tuỳ biến + thanh năng lượng mép trên/dưới.
- **Nhiệt độ Pin/CPU & Dòng mA/Công suất W tách riêng**: Đọc trực tiếp từ `sysfs` trên luồng nền, cho phép đặt màu, nhãn (`Pin`, `CPU`), đơn vị (`°C`, `mA`, `A`, `W`) và vị trí độc lập.
- **Đồng hồ hiệu ứng lật số & Tốc độ mạng ▲/▼**: Hỗ trợ hiệu ứng đổi số (`move_down`, `move_up`, `fade`, `scale`), màu riêng tốc độ tải lên/xuống.
- **Màn hình khoá & Control Center**: Tuỳ chọn dùng thanh 2 hàng hay thanh gốc trên Màn hình khoá; chống nháy thanh gốc khi vuốt Trung tâm điều khiển (tương thích cả Control Center gốc lẫn iOS Control Center plugin).
- **Tối ưu tối đa pin & 120Hz**:
  - 0% đánh thức CPU khi tắt màn hình (`ACTION_SCREEN_OFF`) và đánh thức lệch pha chống giật khi mở sáng màn.
  - Tự tạm ngủ khi chơi game / xem video toàn màn hình (Immersive Mode).
  - 0ms Binder IPC trên Main UI Thread (luồng nền duy nhất `HyperSB-IO` + `NetworkCallback` / `TelephonyCallback`).
  - Hỗ trợ cập nhật trực tuyến qua `updateJson` ngay trong KernelSU Manager.

## Cài đặt & Cập nhật
1. Yêu cầu **KernelSU / KernelSU-Next** kèm **Zygisk** (ZygiskNext / ReZygisk / BreZygisk) — không cần LSPosed.
2. Tải bản `.zip` mới nhất tại mục [Releases](https://github.com/ngdnguyen-dev/HyperStatusBar/releases).
3. Flash qua **KernelSU Manager** → khởi động lại máy.
4. Mở **WebUI** của module trong KernelSU Manager để tuỳ biến trực tiếp (áp dụng tức thì không cần reboot).
5. Khi có phiên bản mới, nút **Cập nhật** sẽ hiện trực tiếp trong KernelSU Manager nhờ `updateJson`.

## Tự build từ mã nguồn
### Trên Windows (PowerShell)
Cần cài JDK 11+, Android SDK (`platforms/android-34`, `build-tools/36.0.0`, `ndk/27.0.12077973`, `cmake/3.22.1`) và `7z`:
```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1
```

### Tự động build & phát hành qua GitHub Actions
Đẩy tag phiên bản mới (ví dụ `v2.5.1`) sau khi cập nhật `module/module.prop` và `changelog.md`:
```bash
git tag v2.5.1
git push origin main --tags
```
Workflow [`.github/workflows/release.yml`](.github/workflows/release.yml) sẽ tự động biên dịch `.so` + `.dex`, đóng gói `.zip`, tạo GitHub Release và cập nhật `update.json` để KernelSU Manager nhận bản cập nhật ngay lập tức.

## Bản quyền & Giấy phép (License)
**Copyright © 2026 ngdnguyen-dev. All Rights Reserved.**

Dự án được phát hành theo **[Giấy phép độc quyền — Bảo lưu mọi quyền (Proprietary / All Rights Reserved)](./LICENSE)**:
- **Được phép**: Tải trực tiếp bản phát hành chính thức từ mục [Releases](https://github.com/ngdnguyen-dev/HyperStatusBar/releases) để sử dụng cá nhân, phi thương mại.
- **Nghiêm cấm** (khi chưa có sự đồng ý bằng văn bản từ tác giả): Sao chép mã nguồn/tài nguyên, chỉnh sửa, đổi tên (rebrand), tạo bản phái sinh, phân phối/đăng tải lại ở nơi khác, tích hợp vào ROM/module khác hoặc sử dụng cho mọi mục đích thương mại.

Xem chi tiết toàn văn điều khoản tại [LICENSE](./LICENSE).
