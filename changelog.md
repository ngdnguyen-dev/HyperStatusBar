# HyperStatusBar — Nhật ký thay đổi

## v2.5.0 (2026-12-27)
### Tối ưu hiệu năng, pin & độ mượt 120Hz
- **0ms Binder IPC trên Main UI Thread**: Gom toàn bộ I/O (`sysfs` nhiệt độ/dòng/W, `TelephonyManager`, `ConnectivityManager`) sang 1 luồng nền ưu tiên thấp duy nhất `HyperSB-IO`.
- **Wi-Fi & Sóng theo sự kiện (`NetworkCallback` / `TelephonyCallback`)**: Bỏ hoàn toàn poll Wi-Fi mỗi giây, lọc trùng dữ liệu sóng ngay ở luồng nền.
- **Tự tạm ngủ khi chơi game / xem video toàn màn hình (Immersive Fullscreen)**: Tự dừng vòng lặp cập nhật khi thanh trạng thái bị ẩn và đánh thức tức thì `0ms` ngay khi vuốt mép xem giờ hoặc thoát game.
- **0% pin chờ khi tắt màn & đánh thức lệch pha chống giật**: Dừng toàn bộ timer/animator khi `ACTION_SCREEN_OFF`, đánh thức lệch pha mượt 120Hz khi `ACTION_SCREEN_ON`.
- **Giảm rác bộ nhớ (GC) & vẽ thừa SurfaceFlinger**: Cache `SimpleDateFormat`, `Date`, `LinearGradient`, `PorterDuffColorFilter`, cache Reflection `Method`, chỉ `invalidate()` pin và gọi `setText()` khi nội dung thực sự thay đổi.

### Màn hình khoá & Control Center
- **Tuỳ chọn Màn hình khoá** ngay trang chủ WebUI: bật để dùng thanh 2 hàng tuỳ biến hoặc tắt để giữ thanh gốc mặc định.
- **Chống nháy thanh gốc khi vuốt Control Center** (4 chế độ): ẩn `ControlCenterFakeStatusIcons`, tắt icon sóng/pin trùng gốc và căn thẳng tâm `0.5px` với icon khoá xoay / `Data SIM 2` trên iOS Control Center plugin.
- **Hỗ trợ cập nhật trực tiếp ngay trong KernelSU Manager (`updateJson`)**.

---

## v2.3.0
- Hỗ trợ chỉnh chi tiết 100% khoảng cách, vị trí dọc/ngang, cỡ chữ, nhãn & màu riêng cho 5G/4G, Sóng kép iOS/MIUI, Pin gốc HyperOS (gương trực tiếp không nháy/nhảy), Nhiệt độ Pin/CPU (tách cục riêng), mA/W (tách cục riêng), Tốc độ mạng ▲/▼, Đồng hồ lật số & Thanh năng lượng pin.
- WebUI 100% tiếng Việt với khung xem trước 1:1 trực quan cố định và kéo thả 4 góc.
