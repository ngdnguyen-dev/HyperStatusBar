# HyperStatusBar — Nhật ký thay đổi

## v3.5.2 (2027-01-01)
### Sửa triệt để xung đột vòng lặp vẽ lại 60–120 FPS với `ios_plugin_mod` (iOS Control Center) & tối ưu cực mạnh CPU/GPU chống nóng máy!
- **Xử lý tận gốc xung đột `OnPreDrawListener` với `ios_plugin_mod` (`MiuiSystemUIPlugin`)**:
  - Qua đo trực tiếp `simpleperf`, `ios_plugin_mod` gắn các `OnPreDrawListener` lên chung `ViewTreeObserver` của `NotificationShade` nhưng không kiểm tra trạng thái ẩn/hiện hay tắt màn hình — khiến nó quét `Resources.getIdentifier()` (`ResStringPool`) + `Settings.System.getInt()` ở tần số 120Hz liên tục (đốt ~45–52% CPU ngay cả khi đứng yên trên màn hình chính hoặc tắt màn/AOD, và lên tới 120% CPU / 375 FPS khi mở Trung tâm điều khiển!).
  - Bổ sung **bộ điều phối tương thích thông minh (`IosPluginGatedPreDrawListener`)**: tự động đóng băng `OnPreDrawListener` của `ios_plugin_mod` khi Trung tâm điều khiển đang đóng hoặc màn hình tắt/Dozing (0% CPU), vẫn chạy mượt **60 FPS** ngay tức thì khi vuốt mở/đóng, và hạ về nhịp nhẹ **2.5Hz (400ms)** khi mở đứng yên — cắt đứt hoàn toàn vòng lặp tự vẽ lại mà giữ nguyên 100% giao diện iOS Control Center!
  - Nâng cấp `updateSmartCcBarState()` thêm vùng chết `1.5px`, không ghi đè lên view đã bị `ios_plugin_mod` ẩn bằng `transitionAlpha`, tự tạm dừng hiệu ứng nền khi Trung tâm điều khiển che phủ thanh trạng thái (`syncControlCenterOcclusion()`), loại bỏ triệt để ping-pong toạ độ Y.
- **Tối ưu sâu CPU / GPU `RenderThread` & Chống nóng máy toàn diện**:
  - **`RollingClockView`**: viết lại hoàn toàn động cơ Gradient toàn chuỗi bằng **shader `LinearGradient` căn toạ độ trực tiếp trên từng ô số (`0 saveLayer FBO`, `0 cấp phát Bitmap`)**, cố định độ rộng số bảng (`tnum`, không gây `performLayout()` mỗi giây khi chạy giây), và thay `ViewPropertyAnimator` 120Hz bằng bộ nhịp **30 FPS** mượt nhẹ (giảm 4× số khung hình vẽ lại thanh trạng thái).
  - **`WeatherAnimView`**: chuyển hệ thống hạt mưa từ 162 lệnh `drawLine()` (`SkCanvas::onDrawPoints` / `AAHairlineOp`) sang **sprite hạt mưa vuốt mờ tạo sẵn 1 lần trên luồng nền** để Skia Ganesh tự gom thành **1 lệnh GPU `TextureOp` duy nhất**, cache `density`, bỏ `invalidate()` cửa sổ `StatusBar` ẩn khi ở màn hình khoá, và tự nhận diện host ngoài `AndroidComposeView` khi khả dụng.
  - **`StockBatteryMirrorView`**: đệm trực tiếp biểu tượng pin HyperOS gốc ra Bitmap nhỏ (`~24KB`) và chỉ vẽ lại khi % pin hoặc trạng thái sạc thực sự đổi.
  - **`StatusBarController` & `BatteryBarView`**: cache trạng thái `PowerManager.isInteractive()` theo sự kiện (loại bỏ 100% Binder IPC lặp trong `onPreDraw()` vốn tốn 3–6% CPU), giới hạn nhịp hiệu ứng sạc ở **30 FPS** và gương màn khoá ở **20 FPS**, đóng băng tuyệt đối cả khi máy ở chế độ AOD / Dozing.

---

## v3.5.1 (2026-12-30)
### Bổ sung kiểu Thanh dọc thẳng chuẩn cạnh icon Bluetooth (mặc định) & giữ song song kiểu Viên pin đứng!
- **Thêm 2 kiểu thanh dọc thẳng mảnh chuẩn HyperOS / iOS (`strip` & `strip_pct`)** trong `BtBatteryView`:
  - Thanh dọc bo tròn mảnh (`2.75dp × 12.2dp`) áp sát gọn ngay cạnh biểu tượng Bluetooth `ᛒ` với rãnh mờ nền và phần mức pin dâng từ dưới lên sắc nét.
  - Tự động đặt làm kiểu mặc định (`strip`), đồng thời giữ nguyên kiểu **Biểu tượng viên pin đứng có núm (`bar` / `bar_pct`)**, **Chỉ số % (`pct`)**, và **Vạch pin gốc HyperOS (`stock`)** để chọn thoải mái trong *Biểu tượng trạng thái* (xem trước 1:1 trực quan).

---

## v3.5.0 (2026-12-30)
### Hiển thị Vạch pin thiết bị Bluetooth sắc nét ngay trên Thanh trạng thái!
- **Mở khoá & nâng cấp Vạch pin thiết bị Bluetooth (`BtBatteryView` + `StatusBarController`)**:
  - Đọc đồng thời từ cả 2 nguồn: **Android Bluetooth API (`ACTION_BATTERY_LEVEL_CHANGED` / `BluetoothDevice.getBatteryLevel()`, chính xác từng 1%)** và **slot `bluetooth_handsfree_battery` của HyperOS** (giải quyết tình trạng HyperOS mặc định ẩn vạch pin tai nghe ở thanh trạng thái chính và chỉ hiện khi kéo Trung tâm điều khiển!).
  - Chạy hoàn toàn theo sự kiện (event-driven trên nền, **0% polling thừa**).
- **4 kiểu hiển thị + Màu pin động ngay trong mục *Biểu tượng trạng thái*** (tuỳ chỉnh độc lập cho cả 3 hồ sơ `2 dòng`, `3 dòng`, `Máy ngang` + xem trước 1:1):
  - **Vạch pin đứng sắc nét (`bar`)** — chuẩn quang học `13dp` đồng đều cạnh icon Bluetooth `ᛒ`.
  - **Vạch pin đứng + Số % (`bar_pct`)** — VD: `🔋 60%`.
  - **Chỉ hiện số phần trăm gọn (`pct`)** — VD: `60%`.
  - **Vạch pin gốc của HyperOS (`stock`)**.
  - **Tự đổi màu theo mức pin Bluetooth (`btBatteryDynamicColor`)**: xanh ngọc `> 40%`, cam `≤ 40%`, đỏ cảnh báo `≤ 20%`, hoặc chọn màu riêng tuỳ ý!

---

## v3.4.1 (2026-12-30)
### Sửa triệt để lỗi chữ 5G/4G bị kẹt SIM cũ khi đổi SIM Data + Tự ẩn khi có Wi-Fi / Tắt Data & Căn chỉnh Trái/Phải chuẩn xác!
- **Sửa tận gốc lỗi đổi Data sang SIM 4G vẫn hiện chữ `5G` của SIM cũ** (`SignalMonitor`):
  - Viết lại hoàn toàn `SignalMonitor` với **`TelephonyCallback` độc lập cho từng SIM (`subId`)** thay vì đăng ký cố định trên 1 SIM lúc khởi động SystemUI — loại bỏ hoàn toàn tình trạng rò rỉ trạng thái `OVERRIDE_NETWORK_TYPE_NR_NSA` từ SIM cũ sang SIM mới!
  - Tự động nhận diện ngay lập tức (< 100ms) khi đổi SIM dữ liệu mặc định (`ActiveDataSubscriptionIdListener`, `ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED`, `ContentObserver` theo dõi `multi_sim_data_call`, `mobile_data`, `preferred_network_mode`).
  - Kiểm tra thêm `getAllowedNetworkTypesBitmask()` trên từng SIM để không bao giờ hiển thị nhầm `5G` nếu SIM đó đang bị khoá ở chế độ ưu tiên 4G/LTE.
- **Bổ sung đầy đủ tuỳ chọn chữ 5G / 4G trong mục *Sóng kép, 5G & Wi-Fi*** (hỗ trợ độc lập cả 3 hồ sơ `2 dòng`, `3 dòng`, `Máy ngang`):
  - **Vị trí chữ 5G / 4G (`signal.typePosition`)**: chọn **Bên trái cột sóng (`5G ▂▄▆█`)** hoặc **Bên phải cột sóng (`▂▄▆█ 5G`)** với phép đo chiều rộng chuẩn từng pixel.
  - **Tự ẩn chữ 5G / 4G khi đang kết nối Wi-Fi (`signal.hideNetTypeOnWifi`)**: đồng bộ tức thì theo biểu tượng Wi-Fi trên thanh trạng thái (kèm nút *Giả lập Wi-Fi* ngay trên khung Xem trước 1:1).
  - **Tự ẩn chữ 5G / 4G khi tắt Dữ liệu di động (`signal.hideNetTypeWhenDataOff`)**: ẩn gọn đúng chuẩn HyperOS gốc khi tắt nút Data.
  - **Nguồn chữ 5G / 4G theo SIM (`signal.typeSimSource`)**: mặc định *Theo SIM đang bật Data*, hoặc cho phép cố định theo *SIM 1* / *SIM 2*.
  - **Kiểu tên mạng 4G (`signal.typeLteLabel`)**: chọn `4G / 4G+` (chuẩn HyperOS) hoặc `LTE / LTE+` (kiểu iOS).

---

## v3.4.0 (2026-12-29)
### Đồng hồ Gradient 2 màu liền mạch chuẩn iOS / HyperOS (mượt ngay cả lúc lật số)!
- **Nâng cấp `RollingClockView` hỗ trợ Gradient toàn chuỗi (`clock.gradient`, `clock.color2`, `clock.gradientAngle`)**:
  - Tổng hợp trực tiếp 1 dải `LinearGradient` toàn chiều rộng đồng hồ qua `dispatchDraw` (`saveLayer` + `PorterDuff.Mode.SRC_IN`) kèm lớp bóng chữ tách biệt, giúp cả chuỗi `HH:MM:SS` chuyển sắc liền mạch không vết nối trên mọi phiên bản Android (kể cả Android 17 / HyperOS 4) — mượt ngay khi từng chữ số đang trượt/lật/phóng nảy mỗi giây!
  - Hỗ trợ **4 hướng chuyển sắc**: *Ngang (Trái → Phải)*, *Chéo 45° (Chuẩn iOS / HyperOS)*, *Dọc (Trên → Dưới)*, và *Cực quang 3 nhịp (Aurora)*.
  - Tự động tích hợp với **Tự cân bằng tương phản trên nền sáng (`smartContrast`)** và **Bóng chữ mềm (`textShadow`)**.
  - Lưu độc lập cho cả **3 hồ sơ** (`2 dòng`, `3 dòng`, `Máy ngang`) + xem trước 1:1 trực quan + **6 nút chọn mẫu Gradient 1 chạm** ngay trong mục *Đồng hồ*!

---

## v3.3.2 (2026-12-29)
### Sửa triệt để lỗi lệch hàng ngẫu nhiên khi chuyển 2↔3 dòng & lỗi cả thanh bị giật/dịch khi đứng yên!
- **Sửa tận gốc lỗi lệch dọc ngẫu nhiên (`lúc ít lúc nhiều`) khi chuyển 2↔3 dòng**:
  - Trước đây khi Đảo linh động đang mở và thay đổi độ rộng (`boundsChanged`), animation FLIP bị ngắt giữa chừng khiến `getTranslationY()` bị chốt luôn ở toạ độ đang bay làm vị trí đích vĩnh viễn!
  - Nay tính trực tiếp toạ độ đích chuẩn xác từ cấu hình (`getConfiguredSlotOffsetY()`), đặt lại sạch trong `cancelAllSlotAnimations()`, chốt cứng `.withEndAction(...)` và không bao giờ cắt ngang FLIP khi Đảo đổi độ rộng — **0.0px sai lệch ở mọi lần chuyển**!
- **Sửa triệt để lỗi cả thanh trạng thái đột ngột dịch/khựng nhẹ khi đang đứng yên**:
  - Bỏ chạy lại FLIP toàn thanh mỗi khi Đảo nhích độ rộng (chỉ cập nhật nhẹ tường giới hạn khi chênh `≥ 24px`, hạ tần suất kiểm tra Đảo lúc ổn định từ 120Hz xuống 5Hz).
  - Không xoá trắng chữ ký icon ở các nhịp `postSync` (0 layout thừa nếu icon không đổi).
  - Bổ sung bộ khoá padding & chống dịch chống lưu ảnh (`translationX/Y = 0`) trực tiếp trên `OnPreDrawListener` của `status_bar_icons` giúp loại bỏ hoàn toàn hiện tượng cả thanh giật 1 nhịp rồi bật lại!
- **Nâng cấp `AnchoredRowLayout`**: cập nhật tâm thu phóng `pivotX/Y` đồng bộ ngay trong `onSizeChanged()` thay vì trễ 1 khung hình sau `layout()`, giúp cụm bên phải ở chế độ 3 dòng không bao giờ bị nhảy ngang khi tốc độ mạng / mA đổi độ dài.

---

## v3.3.1 (2026-12-29)
### Tinh chỉnh chế độ Màn hình ngang (Landscape) chuẩn thực tế & hỗ trợ 2 hàng ngay tại Trang chính
- **Bỏ chấm camera giả trên thanh xem trước Màn hình ngang** và tắt mặc định `landscape.cutoutAvoid` (vì trên máy đục lỗ giữa, khi xoay ngang cụm camera nằm giữa cạnh trái/phải chứ không nằm trên thanh trạng thái phía trên, giúp thanh ngang tràn đều đẹp 2 mép).
- **Mặc định hỗ trợ sẵn 2 hàng khi xoay ngang (`landscape.dualRow = true`)**, đồng thời công tắc **Thanh trạng thái 2 hàng** & **Tự thu gọn 1 hàng** ngay tại Trang chính (cùng nút **`📱 NGANG • 2 HÀNG ⇄`** trên bảng kéo thả) tự động đổi trực tiếp 1 hàng ↔ 2 hàng riêng cho chế độ Máy ngang!

---

## v3.3.0 (2026-12-29)
### Sửa triệt để ẩn icon thông báo khi hiện Đảo, Hiệu ứng lướt mượt FLIP (2↔1 / 2↔3) & Hồ sơ Máy ngang độc lập!
- **Sửa triệt để lỗi icon thông báo thỉnh thoảng bị ẩn khi hiện Dynamic Island**:
  - Chuyển toàn bộ hiển thị icon thông báo sang bộ gương độc lập **`filteredNotifIconsBox`** (tương tự `filteredStatusIconsBox`), để nguyên `notification_icon_area` gốc không bị xáo trộn layout.
  - Miễn nhiễm 100% trước hiệu ứng Folme `alpha=0 / scale=0`, `NotificationContainerIslandMonitor` (`visibleState=HIDDEN`), `HeadsUpAppearanceController` làm mờ và lỗi cắt hẹp khi chuyển 3 dòng — icon thông báo luôn hiện đủ màu, sắc nét kể cả lúc Đảo linh động xuất hiện hay đổi trạng thái!
  - Tắt *"Chống hệ thống tự ẩn icon khi hiện Đảo"* vẫn tự ẩn đúng chuẩn HyperOS gốc.
- **Hiệu ứng chuyển cảnh vật lý FLIP mượt mà cho `2 ↔ 1`, `2 → 3` và `3 → 2`**:
  - Chụp chính xác toạ độ thực & tỉ lệ hiển thị của từng widget trước và sau khi chuyển đổi, rồi cho từng cụm (Đồng hồ, Ngày, Thông báo, Sóng, Wi-Fi, Pin, Nhiệt độ, Tốc độ mạng...) **lướt mượt đúng quỹ đạo bằng đường cong spring cubic-bezier (`PathInterpolator`)** kèm độ trễ từng hàng mềm mại (`0ms` nháy khung hình).
  - Áp dụng cho cả thu gọn `2 ↔ 1 hàng` khi có/hết thông báo, mở/đóng Đảo `2 ↔ 3 hàng`, co giãn độ rộng Đảo nhỏ ↔ Đảo lớn và thu gọn hàng trống ngay trong chế độ 3 dòng!
  - Thêm thanh trượt **`Thời lượng hiệu ứng chuyển cảnh (180–540ms)`** (`dualRow.animDuration`, mặc định `320ms`).
- **Chế độ Màn hình ngang (Landscape) tuỳ chỉnh riêng 100% độc lập**:
  - Thêm tab **`📱 Ngang`** ngay trên thanh chuyển đổi hồ sơ cố định (`⊞ 2 dòng` ↔ `🏝 3 dòng` ↔ `📱 Ngang`) cùng khung **Xem trước 1:1 chế độ ngang** (có mô phỏng nốt ruồi cạnh trái).
  - Tuỳ chỉnh riêng hoàn toàn: **bố cục kéo thả 1 hàng / 2 hàng**, **màu sắc, cỡ chữ, kiểu icon từng widget** (`landscape.profile`), chiều cao thanh, thu phóng %, lề từng hàng, tự thu gọn khi trống, **tự đọc `DisplayCutout` né cụm camera cạnh trái/phải khi xoay 90° ↔ 270°**, hoặc chọn quay về thanh HyperOS gốc khi xoay ngang.
  - Hỗ trợ nút **`▶ Thử máy`** (`PREVIEW_LANDSCAPE`) để xem trực tiếp giao diện máy ngang trên thanh trạng thái thật mà không cần xoay máy, kèm **`📋 Dọc→Ngang`** và 3 bộ bố cục ngang dựng sẵn.

---

## v3.2.0 (2026-12-28)
### Ẩn thanh cử chỉ đáy màn hình + Gỡ khoảng trống tràn viền 0px nhưng vẫn giữ 100% tính năng ấn giữ!
- **Thêm tính năng hệ thống `Ẩn thanh cử chỉ (Vẫn dùng được ấn giữ)` (`system.hideGesturePill`)** trong mục *Tuỳ chọn hệ thống khác*:
  - Gắn thẳng vào cửa sổ `NavigationBar0` của `com.android.systemui`, làm trong suốt toàn bộ `NavigationHandle` (`id/home_handle`, cả màn hình dọc lẫn ngang) về `alpha = 0` trong khi giữ nguyên trạng thái `View.VISIBLE` & `NavigationBar0` sống 100%.
  - Khắc phục triệt để nhược điểm của cài đặt *Ẩn chỉ báo toàn màn hình* mặc định trên HyperOS (vốn phá hủy cửa sổ `NavigationBar0` làm mất hoàn toàn tính năng **ấn giữ thanh cử chỉ để Khoanh tròn tìm kiếm / Dịch màn hình**).
- **Thêm tuỳ chọn `Gỡ khoảng trống đáy màn hình (Tràn viền thực thụ)` (`system.reclaimGestureSpace`, bật sẵn mặc định)**:
  - Đưa vùng đệm `InsetsFrameProvider(type=navigationBars)` từ `60px` về **`0px` (`Insets.NONE`)** trên cả 4 chiều xoay màn hình & tắt lớp phủ scrim nền, giúp mọi ứng dụng (TikTok, trình duyệt, game, bàn phím...) hiển thị sát mép dưới không còn khoảng đen thừa.
  - Vẫn bảo toàn nguyên vẹn `mandatorySystemGestures` (`96px`), `hide_gesture_line = 0` và `mLongPressHomeEnabled = true` để thao tác **ấn giữ đáy màn hình & vuốt chuyển ứng dụng** hoạt động 100% y như gốc.
  - Bật/tắt hoàn tác ngay lập tức (`0ms`) không cần khởi động lại SystemUI.
- **Thanh trượt `Độ hiển thị thanh cử chỉ khi bật (0%–100%)`** (`system.gesturePillAlpha`, mặc định `0%` = tàng hình hoàn toàn, hoặc chỉnh `10–35%` để mờ nhẹ chống lưu ảnh OLED).
- Tự động đảm bảo `hide_gesture_line = 0` khi bật trong WebUI, hoạt động độc lập kể cả khi bạn tạm tắt tuỳ biến thanh trạng thái phía trên.

---

## v3.1.1 (2026-12-28)
### Sóng kép tách màu độc lập 100% (SIM 1 / SIM 2 / chữ 5G / Wi-Fi) & chọn SIM trên/dưới
- **Tách riêng hoàn toàn 4 màu độc lập**: đổi màu **SIM 1**, **SIM 2**, **chữ 5G / 4G** và **Wi-Fi** không còn bị ăn theo hay đổi lây sang nhau (cả phần vạch mờ chưa phủ sóng cũng bám đúng màu của từng SIM!).
- **Thêm tuỳ chọn `Thứ tự SIM 1 / SIM 2 (Hàng trên / Hàng dưới)` (`signal.dualOrder`)**:
  - `Trên: SIM 1 • Dưới: SIM 2` (cố định chuẩn theo khe SIM vật lý `slot 0` / `slot 1`).
  - `Trên: SIM 2 • Dưới: SIM 1` (đảo SIM 2 lên hàng trên, SIM 1 xuống hàng dưới — cả cột sóng, màu sắc & số dBm tự đảo theo).
  - `Tự đưa SIM dùng Data (5G/4G) lên trên`.
- **Thêm tuỳ chọn vị trí chữ `5G / 4G`** (`signal.typePosition`): đặt bên trái (`5G ▂▄▆█`) hoặc bên phải (`▂▄▆█ 5G`) cột sóng.
- Độc lập 100% giữa hồ sơ 2 dòng & 3 dòng và cập nhật đồng bộ 1:1 lên khung xem trước WebUI.

---

## v3.1.0 (2026-12-28)
### Nâng cấp lớn: Cử chỉ thanh trạng thái, Chữ ký Gradient, RAM/Hz, Âm lịch VN, Màu động, Preset & Tối ưu toàn diện
- **2 widget mới kéo thả tự do (độc lập cả 2 dòng & 3 dòng)**:
  - **🧠 RAM & Tần số quét (`sys_info`)**: hiện % RAM đã dùng / GB trống / GB đã dùng (đọc `/proc/meminfo` trên luồng nền) & tần số quét thực tế (`60Hz / 90Hz / 120Hz`), hỗ trợ 1/2 dòng và màu riêng từng mục.
  - **✨ Chữ ký cá nhân & Chữ Gradient (`custom_text`)**: hiển thị chữ / nhãn emoji tuỳ chọn kèm hiệu ứng **chuyển sắc Gradient 2 màu** sắc nét.
- **Đổi màu động theo ngưỡng thực tế**:
  - **Nhiệt độ động (`tempInfo.dynamicColor`)**: tự chuyển Xanh (mát) → Vàng (ấm) → Đỏ (nóng `>40°C` Pin / `>65°C` CPU).
  - **Công suất động (`powerInfo.dynamicColor`)**: tự đổi màu theo công suất sạc nhanh (`>35W` vàng rực, `15–35W` xanh ngọc) hoặc mức xả.
- **Âm lịch Việt Nam (`date.showLunar`)**: tính ngoại tuyến chuẩn lịch Âm Việt Nam (UTC+7), ghép gọn cạnh ngày dương với 3 kiểu hiển thị (`• 10/11`, `(10/11 ÂL)`, `10/11 ÂL`).
- **Bóng chữ nổi bật & Cân bằng tương phản nền sáng (`style`)**: đổ bóng mềm cho toàn bộ chữ (kể cả đồng hồ lật số) và tuỳ chọn tự kéo đậm màu chữ sáng khi mở ứng dụng nền trắng.
- **Cử chỉ trực tiếp trên thanh trạng thái (`gestures`)**: trượt ngang chỉnh độ sáng (đường cong mượt theo mắt) / âm lượng Media; chạm đúp hoặc nhấn giữ để khoá máy tức thì, bật/tắt đèn pin hoặc mở Trung tâm điều khiển (không ảnh hưởng vuốt xuống).
- **Nâng cấp Tốc độ mạng & Tối ưu hiệu năng**:
  - Chọn đơn vị tốc độ (`K / M`, `K/s / M/s`, `KB/s / MB/s`) & ngưỡng tự ẩn tốc độ thấp (`0–50 KB/s`).
  - Đưa toàn bộ đọc `TrafficStats` ra luồng nền `HyperSB-IO` (**0ms I/O trên luồng chính**).
  - Tự động tối ưu khi **xoay ngang màn hình** (`landscapeMode`: tự gộp 1 hàng & bỏ khoảng trống camera giữa màn hình).
  - Sửa đồng bộ `WeatherSyncManager` khi chỉ bật thời tiết ở hồ sơ 3 dòng.
- **Kho Preset & Sao lưu trong WebUI**:
  - **5 bộ giao diện dựng sẵn áp dụng 1 chạm** (*HyperOS Pro*, *iOS Tối giản*, *Gaming Telemetry*, *Neon Cyber Gradient*, *Siêu gọn 1 hàng*).
  - **3 ô lưu Preset cá nhân** + **Xuất / Nhập file sao lưu JSON** vào `/sdcard/Download/HyperStatusBar_backup.json` bảo toàn trọn bộ hồ sơ 2 dòng & 3 dòng.

---

## v3.0.1 (2026-12-28)
### Nâng cấp Tốc độ mạng: 1 dòng hiện cả Lên & Xuống, gộp tổng & ẩn/hiện mũi tên
- **Thêm kiểu hiển thị `1 dòng hiện cả Lên & Xuống (▲ ▼)` (`one_line_updown`)**: hiển thị song song tốc độ tải lên & tải xuống trên cùng 1 dòng (giữ nguyên tuỳ chọn màu riêng cho Tải lên / Tải xuống).
- **Hoàn thiện kiểu `1 dòng gộp tổng (Up + Down)` (`one_line`)**: cộng gộp tốc độ Up + Down làm 1 số duy nhất, kèm mũi tên chiều chiếm ưu thế khi bật mũi tên.
- **Thêm công tắc `Hiển thị mũi tên (▲ / ▼)` (`netspeed.showArrows`, mặc định BẬT)**: ẩn/hiện mũi tên trên mọi chế độ (2 dòng, 1 dòng cả Lên & Xuống, 1 dòng gộp tổng), chỉnh độc lập được giữa hồ sơ 2 dòng và 3 dòng & áp dụng nóng `0ms` không tụt về `0.00K`.

---

## v3.0.0 (2026-12-28)
### Chế độ 3 dòng ĐỘC LẬP HOÀN TOÀN 100% mọi cài đặt với chế độ 2 dòng
- **Kiến trúc hồ sơ kép (`island.profile3` + `island.independentConfig`)**:
  - Mọi thành phần đều có thể tuỳ biến **riêng biệt hoàn toàn** giữa chế độ 2 dòng bình thường và chế độ 3 dòng (Dynamic Island): **Đồng hồ** (cỡ chữ, màu, kiểu chữ, hiện giây, nhấp nháy `:`, hiệu ứng đổi số, dịch dọc), **Ngày tháng** (định dạng riêng vd `dd/MM`, cỡ chữ, màu, font), **Sóng kép & 5G / Wi-Fi** (kiểu cột sóng, tỉ lệ, màu SIM1/SIM2, chữ 5G, dBm), **Pin & Thanh năng lượng** (kiểu pin gốc/vuông/viên thuốc/tròn/chỉ số %, màu theo %, thanh pin trên/dưới), **Tốc độ mạng** (1/2 dòng, cỡ chữ, màu ▲▼), **Nhiệt độ Pin/CPU & Dòng mA/W** (nhãn chữ, đơn vị, 1/2 dòng, màu, cỡ chữ), **Thời tiết & Hiệu ứng thời tiết**, **Biểu tượng thông báo** (màu gốc, kích thước, đảo thứ tự), **Biểu tượng trạng thái** (kích thước, khoảng cách, màu, ẩn từng icon riêng), **Nền viên thuốc** và **Lề chung / Tỉ lệ trái-phải riêng của 3 dòng**.
  - Tự động chuyển mượt toàn bộ hồ sơ 2 dòng ↔ 3 dòng tức thì khi Đảo linh động mở/đóng (0 yêu cầu mạng lại, 0 giật khung hình).
  - Nâng cấp từ v2.9.x tự động kế thừa cấu hình 2 dòng hiện có làm điểm xuất phát cho hồ sơ 3 dòng, không làm mất cài đặt cũ.
- **Thanh chuyển hồ sơ cố định trên mọi trang WebUI (`⊞ Chỉnh 2 dòng` ↔ `🏝 Chỉnh 3 dòng (Độc lập)`)**:
  - Chuyển sang tab **`🏝 Chỉnh 3 dòng (Độc lập)`** sẽ lập tức chuyển khung xem trước 1:1 sang Đảo 3 dòng, đổi bảng kéo thả Trang chính sang 6 ô 3 dòng, và toàn bộ 11 mục tuỳ biến (*Đồng hồ, Pin, Sóng, Mạng, Nhiệt độ, Thông báo, Icon trạng thái...*) tự động lưu riêng vào hồ sơ 3 dòng (đổi màu nhấn xanh dương để nhận diện tức thì).
  - Tích hợp sẵn nút **`▶ Thử máy`** (ép hiện 3 dòng ngay trên thanh trạng thái thật khi đang chỉnh) và **`📋 2→3`** (chép nhanh toàn bộ cài đặt 2 dòng sang 3 dòng) ngay trên thanh cố định.

---

## v2.9.1 (2026-12-28)
### Bật / tắt chống HyperOS tự ẩn icon khi hiện Đảo linh động (Dynamic Island)
- **Thêm tuỳ chọn `Chống hệ thống tự ẩn icon khi hiện Đảo` (`island.keepIcons`, mặc định BẬT)** ngay trong mục *Đảo linh động (Dynamic Island)* (nạp nóng tức thì `0ms`, có mô phỏng trực tiếp trên khung xem trước 1:1):
  - **Khi BẬT (mặc định, tối ưu cho bố cục 3 dòng)**:
    - **Icon trạng thái (`Bluetooth`, `Điểm phát sóng`, `Im lặng/Rung`, `Báo thức`, `VPN`, `Tai nghe`...)**: Đọc trực tiếp cờ hoạt động thật `StatusBarIcon.visible`, chặn `RealContainerIslandMonitor` của HyperOS tự ẩn icon khi Đảo xuất hiện (nhưng vẫn tự ẩn ngay nếu bạn tắt Bluetooth/Điểm phát sóng thật).
    - **Icon thông báo**: Chặn `NotificationContainerIslandMonitor` bóp chiều rộng/ẩn biểu tượng thông báo trong `NotificationIconContainer`, giữ đầy đủ thông báo ở Hàng 3 Trái.
    - **Icon pin**: Giữ nguyên biểu tượng pin không bị HyperOS ẩn mất khi hiện Đảo sạc.
  - **Khi TẮT**: Khôi phục hành vi mặc định của HyperOS — cho phép hệ thống tự ẩn bớt icon trạng thái, thông báo & pin khi Đảo linh động xuất hiện.
- Duy trì theo dõi trạng thái Đảo linh động kể cả khi người dùng tắt bố cục 3 dòng nhưng vẫn bật chống tự ẩn icon.

---

## v2.9.0 (2026-12-28)
### Tự động thu gọn bố cục 3 dòng riêng khi hiện Đảo linh động (Dynamic Island)
- **Tự nhận diện & đo độ rộng Đảo linh động tức thì (`< 16ms`)**:
  - Bắt trực tiếp cửa sổ `DynamicIslandWindowView` (`BigIslandView` & `SmallIslandView`) kết hợp cờ `mIsIslandShowing` của HyperOS — tự động né chuẩn từng pixel dù là đảo nhỏ, đảo rộng hay đảo đôi, có trễ chống nháy `180ms` khi đảo đổi nội dung.
  - Hỗ trợ 3 chế độ trong WebUI: **`Tự động khi hiện Đảo`** *(mặc định)*, **`Luôn dùng 3 dòng mọi lúc`** (khi không có đảo tự khép sát nốt ruồi camera), và **`Tắt`**.
  - Cho phép chọn áp dụng 3 dòng cho **Cả 2 bên (Trái & Phải)**, **Chỉ Bên trái** hoặc **Chỉ Bên phải**.
- **Bảng kéo thả 6 ô RIÊNG BIỆT cho chế độ 3 dòng**:
  - Tách độc lập 100% với bố cục 2 dòng (`Trái H1/H2/H3`, `Phải H1/H2/H3` + khay ẩn riêng), hỗ trợ kéo thả, chạm đổi thứ tự & 3 mẫu nhanh (*Mặc định 3 dòng*, *Chia tự động từ 2 dòng*, *Siêu gọn*).
- **Đầy đủ tinh chỉnh chuyên sâu cho 3 dòng (áp dụng nóng tức thì & xem trước 1:1)**:
  - **Tự ép widget 2 dòng nhỏ về 1 dòng gọn** (`Tốc độ mạng`, `Nhiệt Pin/CPU`, `mA/W`) để 3 hàng luôn sắc nét, không đè chữ.
  - **Tự gộp hàng trống** (ví dụ hết thông báo ở Hàng 3 Trái tự dãn đều 2 hàng còn lại).
  - **Chỉnh chi tiết**: Tỉ lệ thu phóng 3 dòng (`55–115%`), chiều cao riêng khi 3 dòng, khoảng hở an toàn hai bên Đảo, độ rộng chừa Đảo thủ công (`%`), lề trên/dưới, khoảng cách giữa 3 hàng, khoảng cách ngang cụm icon, **lề trái/phải riêng H1/H2/H3** (tránh góc bo trên & sát mép dưới) và **dịch chuyển dọc riêng H1/H2/H3**.
- **Giả lập 1:1 & Thử trực tiếp trên máy thật**:
  - Nút **`🏝 Đảo: Tắt / Bật`** ngay trên thanh xem trước 1:1 cố định (vẽ viên thuốc Dynamic Island ở giữa).
  - Nút **`▶ Thử ngay`** trong mục *Đảo linh động* giúp bật tạm chế độ 3 dòng ngay trên thanh trạng thái thật để tinh chỉnh mọi thông số ngay cả khi chưa có thông báo Đảo!

---

## v2.8.1 (2026-12-28)
### Nâng cấp mây volumetric Perlin-Worley 3D chuẩn tỉ lệ 1:1
- **Sửa triệt để lỗi mây bị kéo dẹt thành vệt ngang**: chuyển sang bản đồ độ phân giải `512×64` chuẩn tỉ lệ 1:1 đẳng hướng (`isotropic`) để từng cụm mây phồng bồng bềnh tự nhiên, không bao giờ bị ép bẹt ngang.
- **Thuật toán mây 3D Perlin-Worley + dò sáng Beer-Lambert 4 bước**: tạo khối mây tích (cumulus) bồng bềnh có đỉnh bắt sáng bạc/trắng tự nhiên, bụng mây đổ bóng chiều sâu và khoảng trời hở giữa các cụm mây (tách riêng 4 sắc thái: *Mây ban ngày*, *Mây đêm ánh trăng*, *Mây giông bão* & *Mây sáng loé từ bên trong khi có sét*).
- Đồng bộ 1:1 thuật toán mây Perlin-Worley 3D lên khung xem trước WebUI.

---

## v2.8.0 (2026-12-28)
### Nâng cấp hiệu ứng thời tiết siêu thực, chỉnh khoảng cách trên/dưới & sửa khựng icon Control Center
- **Hiệu ứng thời tiết thế hệ mới — KHÔNG CÒN ĐƯỜNG CẮT CỨNG & MÂY TRÒN GIẢ**:
  - **Mây volumetric 4-octave fBM (Fractal Brownian Motion)** tạo kết cấu mây tự nhiên có ánh sáng đỉnh (Beer-Lambert) & biên tưa mềm, tiền xử lý 1 lần trên luồng nền `HyperSB-IO` rồi chuyển mờ mượt hoàn toàn về `0%` trước mép dưới thanh trạng thái.
  - **Mưa sợi mảnh tự nhiên (`0.7–1.6px`)**: loại bỏ nét mưa dày cứng và vòng bắn nước lơ lửng giữa trời; hạt mưa mảnh 3 nấc mờ-đậm tan nhẹ vào hình nền ở mép dưới.
  - **Sấm sét phân nhánh fractal 16 đoạn (`midpoint-displacement`)**: kèm quầng sáng loé xuyên từ *bên trong đám mây* (RadialGradient cục bộ), xoá hoàn toàn khung chớp hình chữ nhật cũ.
  - **Nắng & Đêm sao siêu thực**: chùm tia nắng Gaussian mềm mượt không góc cạnh, dải ngân hà fBM dịu nhẹ, sao đa nhiệt độ màu tinh tế và sao băng mảnh tan mượt.
  - **Tuỳ chỉnh tiết kiệm pin (`weather.animFps`: `15 / 24 / 30 FPS`)**: tự hạ về `18 FPS` cho các cảnh trôi chậm (mây/nắng/đêm/sương) và dừng hẳn khi tắt màn hình / chơi game toàn màn hình.
- **Chỉnh chi tiết khoảng cách trên / dưới cho từng hàng** trong *Kích thước & Vùng camera* (nạp nóng tức thì & xem trước 1:1):
  - **Lề từ mép dưới** (`marginBottom`), mở rộng **Khoảng cách giữa Hàng 1 & Hàng 2** (`rowGap: -24..30`), **Dịch chuyển lên/xuống riêng Hàng 1** (`row1OffsetY`), **Hàng 2** (`row2OffsetY`) và **khi thu gọn 1 hàng** (`collapsedOffsetY`).
- **Sửa triệt để lỗi cụm icon (`tốc độ mạng / BT / im lặng`) đứng khựng lại khi vuốt đóng Control Center**:
  - Không ép hiển thị lại `normal_control_center_status_bar` khi HyperOS đóng Trung tâm điều khiển, đồng bộ `alpha` theo giá trị nhỏ nhất của `IosBatteryView` / `IosSimLine` / `IosRotIcon` nên cụm icon mờ biến mất **khớp 100% cùng lúc** với thanh pin & tên nhà mạng khi vuốt lên.

---

## v2.7.0 (2026-12-27)
### Tự động đồng bộ thời tiết thật & Hiệu ứng thời tiết chân thực
- **Tự động đồng bộ thời tiết chuẩn 3 tầng (`WeatherSyncManager`)** chạy hoàn toàn trên luồng nền `HyperSB-IO` (0ms giật luồng chính, tự ngủ 0% pin khi tắt màn hình / chơi game toàn màn hình):
  1. **Thời tiết HyperOS gốc (`content://weather/actualWeatherData*`)**: đọc trực tiếp dữ liệu từ app Thời tiết Xiaomi (0 tốn mạng, khớp 100% thành phố, nhiệt độ, trạng thái & giờ bình minh/hoàng hôn ngày-đêm), lắng nghe tự động qua `ContentObserver`.
  2. **Open-Meteo chính xác theo toạ độ**: hỗ trợ nhập **Thành phố tuỳ chọn** (Hà Nội, TP.HCM, Đà Nẵng...) hoặc dùng toạ độ GPS chính xác từ thiết bị/HyperOS (không còn bị lệch tỉnh do IP nhà mạng Việt Nam!).
  3. **Tự động đổi biểu tượng & mô tả**: tự cập nhật `☀️ / 🌙 / ⛅ / ☁️ / 🌧️ / ⛈️ / ❄️ / 🌫️`, hỗ trợ đơn vị `°C / ° / °F`, mô tả ngắn tiếng Việt & chu kỳ cập nhật 15/30/60 phút.
- **Thiết kế lại toàn bộ hiệu ứng thời tiết chân thực (`WeatherAnimView`)** với **0 rác bộ nhớ (Zero-GC)** trong `onDraw()` và tự động đồng bộ theo thời tiết thật (`animStyle = "auto"`):
  - **Nắng vàng & Tia sáng (`sun`)**: vầng nắng toả ấm, 5 chùm tia sáng xoay nhẹ và hạt bụi nắng lấp lánh.
  - **Đêm quang, Sao & Sao băng (`clear_night`)**: bầu trời đêm xanh thẫm chuyển mờ, sao đa tầng lấp lánh kèm tia sao băng bay ngang bầu trời!
  - **Nắng/Trăng nhẹ & Mây trôi (`partly_cloudy`)** & **Nhiều mây đa tầng (`clouds`)**: mây volumetric chuyển biên mềm mượt (sprite tiền xử lý GPU) trôi 2 lớp thị sai, bỏ hoàn toàn hình tròn cứng cũ.
  - **Mây tối, Mưa rơi & Bắn nước (`rain_clouds`)**: mưa xiên 2 độ sâu có đuôi mờ-đầu sáng kèm vòng gợn sóng bắn nước dưới mép thanh trạng thái.
  - **Bão giông & Sấm sét (`thunder`)**: mưa gió mạnh kết hợp tia sét phân nhánh chớp kép và ánh sáng loé mây tự nhiên.
  - **Tuyết rơi lấp lánh (`snow`)** & **Sương mù trôi nhẹ (`fog`)**: bông tuyết phát sáng lắc lư theo gió và dải sương mù cuộn trôi nhẹ nhàng.
- **WebUI nâng cấp 1:1**: Thêm thẻ trạng thái thời tiết đang đồng bộ + nút `🔄 Đồng bộ`, chỉnh độ rõ & mật độ hiệu ứng, và khung xem trước 1:1 vẽ đồng bộ 100% cả 8 hiệu ứng mới.

---

## v2.6.1 (2026-12-27)
### 100% chỉnh là ăn ngay không cần khởi động lại SystemUI
- **Áp dụng tức thì `0ms`** cho mọi công tắc, chọn kiểu, chọn màu, kéo thả bố cục (và `90ms` mượt mà khi kéo thanh trượt) qua Broadcast `config_b64` xuyên SELinux Enforcing.
- **Sửa nạp nóng cho Biểu tượng thông báo**: Bật/tắt chế độ *Biểu tượng có màu gốc* tự động xoá lớp màu phủ ngay lập tức (`clearColorFilter`), và *Đảo thứ tự thông báo* (`RTL/LTR`) ăn ngay không cần khởi động lại SystemUI.
- **Chạy thử trực tiếp hiệu ứng đồng hồ lật số** ngay trên thanh trạng thái thật khi đổi kiểu hiệu ứng trong WebUI.
- **Chống cache WebView** (`style.css?v=261`, `app.js?v=261`) để KernelSU WebUI luôn tải ngay giao diện & script mới nhất sau khi cập nhật.

---

## v2.6.0 (2026-12-27)
### Tự động thu gọn 1 ↔ 2 hàng thông minh
- **Kiến trúc cột độc lập Trái / Phải**: Cho phép bên trái (và/hoặc bên phải) tự gộp thành **1 hàng căn giữa** khi dòng trên hoặc dòng dưới trống (ví dụ khi không có thông báo), rồi tự động tách lại **2 hàng** ngay lập tức (`~16ms` qua `OnHierarchyChangeListener`) khi thông báo mới đến — trong khi phía đối diện vẫn giữ nguyên bố cục 2 hàng ổn định.
- **Nhận diện thông minh kể cả khi đổi widget khác Thông báo**:
  - Chế độ **`Tự động thông minh (Mọi mục trống/ẩn)`** *(mặc định)*: Tự gộp 1 hàng khi dòng kia trống hoàn toàn (0 thông báo, tốc độ mạng ẩn khi 0, dòng/W chỉ hiện khi sạc, Wi-Fi ngắt kết nối hoặc bỏ trống ô) và tự giữ 2 hàng nếu bạn đặt mục luôn hiển thị (Ngày tháng, Thời tiết...).
  - Chế độ **`Chỉ khi không có thông báo`**: Chỉ thu gọn khi dòng đó chứa mục Thông báo đang trống; nếu đổi sang widget khác sẽ giữ cố định 2 hàng.
- **Bộ tuỳ chỉnh đầy đủ trong WebUI** (nút bật nhanh ngoài Trang chính + mục chuyên sâu trong *Kích thước & Vùng camera*):
  - Bật/tắt riêng cho **Bên trái** (`autoCollapseLeft`) & **Bên phải** (`autoCollapseRight`).
  - **Phóng to nhẹ khi thu gọn 1 hàng** (`100–135%`, mặc định `110%`) neo đúng mép trái/phải không cắt chữ.
  - **Lề ngang riêng khi thu gọn 1 hàng** (`-1 = Tự động theo Hàng 1` chống giật ngang, hoặc kéo `0–60`).
  - **Hiệu ứng trượt mượt 1 ↔ 2 hàng** (`220ms`, bật/tắt tuỳ ý).
- **Nút giả lập `🔔 Có TB / 🔕 0 TB` ngay trên khung xem trước 1:1** trong WebUI để thử hiệu ứng thu gọn trực quan trước khi áp dụng.
- **Sửa lỗi SELinux Enforcing trên Android 17 / HyperOS 4 khi áp dụng nóng từ WebUI**: Chuyển cơ chế đồng bộ trực tiếp sang `config_b64` qua Broadcast (không còn phụ thuộc `/data/local/tmp`, áp dụng tức thì `< 15ms` không cần khởi động lại SystemUI).

---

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
