# ROBOT-CAR-UNO-BT — Project Handover & Advanced Specification

**Phiên bản:** 0.3 — Advanced scope  
**Ngày:** 28-11-2026  
**Mục đích:** Tài liệu bàn giao cho người/AI khác có thể tiếp quản mà không phải suy đoán từ lịch sử chat.  
**Trạng thái:** Đặc tả và kế hoạch triển khai; chưa xác nhận firmware mới, app mới hoặc APK mới đã chạy.

> **Định hướng đã chốt:** Tham khảo video RC Man để hiểu dự án xe Bluetooth gốc, sau đó tự phát triển và nâng cấp app, giao thức và firmware. Phạm vi dừng ở **Level 2 — Advanced** vì bộ phần cứng hiện tại chưa có cảm biến/module bổ sung cho Level 3.

## 0. Tóm tắt tiếp quản nhanh

Người dùng đang khôi phục một xe robot bốn bánh/bốn motor. Người dùng xác nhận bộ phần cứng gồm **Arduino UNO, driver L298N, Bluetooth HC-05, đế 2 vị trí cho 2 cell 18650 và 4 motor**. Người dùng cho biết cấu hình này đã từng chạy bình thường trong dự án cũ. Ảnh người dùng gửi cho thấy chassis gỗ, bánh cao su đen/mâm vàng, bo UNO, module driver đỏ có tản nhiệt, module Bluetooth dạng UART với anten PCB, khay hai cell và công tắc.

Người dùng không muốn sao chép nguyên app/code từ video. Video là **nguồn tham khảo cho cấu hình và cách làm dự án gốc**. Mục tiêu là tự thiết kế app Android bằng **React + TypeScript/TSX + Vite + CSS**, đóng gói bằng **Capacitor**, và tự viết firmware Arduino.

### Trạng thái chắc chắn

| Hạng mục | Trạng thái |
|---|---|
| Arduino UNO | Người dùng xác nhận |
| Driver L298N | Người dùng xác nhận |
| Bluetooth HC-05 | Người dùng xác nhận |
| Đế 2 vị trí + 2 cell 18650 | Người dùng xác nhận |
| 4 motor | Người dùng xác nhận |
| Cấu hình 4 motor từng chạy | Người dùng xác nhận về lịch sử dự án |
| Stack app React + TS + Vite + Capacitor | Đã chốt |
| Máy phát triển | Windows + VS Code; có điện thoại Android để thử |
| Pin map, baud UART, cách ghép motor, cấu hình điện khay pin | Chưa xác minh |
| Firmware/app/APK mới | Chưa triển khai/kiểm thử trong phiên này |

### Việc AI tiếp quản phải làm đầu tiên

1. Đọc mục 1 về video tham khảo và phân biệt dữ kiện nguồn với quyết định thiết kế mới.
2. Lấy lại sơ đồ/code gốc nếu người dùng còn giữ được link tải trong mô tả video; nếu không thì hỏi ảnh wiring hiện tại và khôi phục pin map bằng truy vết từng dây, không đoán theo màu.
3. Giữ phần cứng cũ làm baseline; không tự ý đổi driver hoặc nguồn khi chưa có lý do được kiểm chứng.
4. Dựng app có **MockTransport** trước để test UI/logic không cần xe.
5. Xây native Android Bluetooth Classic SPP bridge cho HC-05; không dùng Web Bluetooth BLE như thể nó tương thích HC-05.
6. Chỉ chốt chân Arduino và firmware sau khi có sơ đồ gốc hoặc pin map được xác minh.

## 1. Video RC Man — nguồn tham khảo, không phải bản thiết kế bắt buộc

**Video:** [RC Man — Robot điều khiển bằng bluetooth điện thoại V1](https://youtu.be/7TohEboIngc)  
**Ngày đăng hiển thị:** 13-01-2023  
**Mô tả nguồn:** Robot điều khiển Bluetooth bằng điện thoại Android. Danh sách linh kiện trong mô tả gồm Arduino UNO x1, module L298 x1, bánh xe vàng x4, module Bluetooth HC-05 x1, dây jumper đực-cái 10 cm/20 cm, đế pin 2P 18650 x1, hai cell 18650 và bộ sạc. Mô tả nói có link code + sơ đồ mạch + app điều khiển; ứng dụng được nhắc tới trong mô tả không còn trên Play Store tại thời điểm tác giả đăng. Mô tả cũng cảnh báo một số HC-05 trên thị trường có thể dùng firmware tùy chỉnh, khiến ứng dụng Bluetooth Controller không nhận như HC-05 chuẩn.

**Điều video xác nhận:** Đây là một dự án robot điều khiển từ điện thoại Android qua Bluetooth, dùng UNO, L298, HC-05 và bộ khung bốn bánh. Mô tả video có nhắc tới tài nguyên code/sơ đồ/app.

**Điều video KHÔNG xác nhận trong phần mô tả đã đọc:** Pin Arduino cụ thể, baud rate, cấu hình ghép 4 motor, cách mắc điện của khay 2 cell, model chính xác của board L298/HC-05 đang có trên xe người dùng, hay nội dung code đầy đủ. URL đích của các liên kết code/sơ đồ/app không hiển thị trong bản trích xuất nguồn hiện có. Không được bịa ra các thông tin này.

**Điều người dùng bổ sung độc lập:** Xe của người dùng có **4 motor** và cấu hình đó đã từng chạy bình thường. Mô tả video ghi “4 bánh xe”; không được trộn lẫn hai thông tin này. Người dùng xác nhận model phần cứng hiện tại là UNO, L298N, HC-05 và đế 2 cell 18650.

**Cách sử dụng video:** Dùng như reference để phục hồi tư duy phần cứng/luồng hoạt động và tìm lại sơ đồ/code nếu có. Không sao chép app cũ làm sản phẩm cuối, không coi pin map của video là pin map của xe hiện tại khi chưa đối chiếu. Video liên quan “Robot điều khiển bluetooth sử dụng bánh xe mecanum V2” và video “Nâng cấp robot điều khiển bằng giọng nói (phần 2)” là tham khảo ngoài phạm vi; dự án hiện tại không làm mecanum hay voice-control.

## 2. Mục tiêu sản phẩm — Level 2 Advanced

### 2.1 Level 1 — chức năng nền (bắt buộc)

- Android app kết nối/ngắt kết nối Bluetooth HC-05 đã pair.
- Điều khiển tiến, lùi, rẽ trái, rẽ phải và STOP.
- Điều chỉnh tốc độ lệnh PWM trong giới hạn đã cấu hình.
- Hiển thị trạng thái kết nối và trạng thái điều khiển.
- Arduino khởi động ở trạng thái dừng; timeout/mất lệnh khiến motor dừng.

### 2.2 Level 2 — Advanced (phạm vi mục tiêu)

- Hai kiểu điều khiển: D-pad (nút nhấn) và joystick ảo có điều khiển tỷ lệ.
- Thanh tốc độ và 3 profile giới hạn tốc độ (Precision / Normal / Sport); giá trị PWM cụ thể chỉ đặt sau khi kiểm thử an toàn.
- Cân chỉnh độ lệch trái/phải (left/right trim) bằng phần mềm để xe chạy thẳng hơn; đây là hiệu chỉnh **lệnh đặt**, không phải phản hồi tốc độ thực.
- Kiểm tra động cơ theo **nhóm trái/phải** khi đã xác minh wiring; không hứa điều khiển độc lập từng motor với một L298N hai kênh.
- Trạng thái/telemetry phần mềm: trạng thái kết nối, phiên bản firmware, protocol version, uptime (nếu firmware cung cấp), lệnh PWM đặt cho hai bên, trạng thái watchdog, lỗi parser gần nhất.
- Nhật ký sự kiện trong app: connect/disconnect, command sent, STOP, timeout, lỗi giao thức.
- Lưu cấu hình app cục bộ: profile, giới hạn PWM, trim, chế độ điều khiển, thiết bị đã chọn (không lưu thông tin nhạy cảm).
- Tự phục hồi UI khi Bluetooth ngắt; sau reconnect không tự chạy lại lệnh chuyển động cũ.
- Màn hình Settings/Diagnostics để kiểm tra protocol, firmware và thử lệnh an toàn.

### 2.3 Ngoài phạm vi — Level 3 / cần module phần cứng bổ sung

Không đưa vào phiên bản hiện tại: tự hành, line-following, tránh vật cản, đo khoảng cách, encoder feedback, đo tốc độ bánh thực, đo điện áp/dung lượng pin, camera, GPS, điều khiển qua Internet, AI onboard. Các tính năng này cần sensor/module/phần cứng chưa có.

**Lưu ý về telemetry:** Với phần cứng hiện có, app chỉ có thể hiển thị trạng thái và giá trị lệnh mà Arduino biết. Không được hiển thị phần trăm pin, tốc độ bánh xe thực, nhiệt độ driver hay dòng motor như dữ liệu đo nếu chưa có cảm biến phù hợp.

## 3. Phần cứng hiện có và các giả định cần kiểm tra

| Thành phần | Đã biết | Cần xác minh trước khi chốt wiring |
|---|---|---|
| Arduino UNO | Người dùng xác nhận; ảnh thấy bo UNO | UNO R3/clone, revision, tình trạng chân, serial USB |
| L298N | Người dùng xác nhận; ảnh thấy board đỏ/tản nhiệt | Nhãn terminal, board revision, jumper ENA/ENB, tình trạng heatsink/terminal |
| HC-05 | Người dùng xác nhận; ảnh thấy module Bluetooth UART/anten PCB | Board breakout cụ thể, baud UART, PIN pairing, firmware, logic RX và chân KEY/EN/STATE có hay không |
| 4 motor DC giảm tốc | Người dùng xác nhận; ảnh có motor vàng kiểu TT | Điện áp/dòng từng motor, model có đồng nhất không, motor nào nằm trái/phải, chiều lắp |
| 4 bánh | Ảnh thấy bánh cao su đen/mâm vàng; video cũng liệt kê 4 bánh | Kiểm tra cơ khí, bánh có ma sát/kẹt không |
| Khay 2 cell 18650 + 2 cell | Người dùng xác nhận; ảnh thấy khay hai cell | Cách nối thực tế của khay (không suy từ tên “2P”), model và tình trạng cell, mạch bảo vệ, điện áp pack hiện tại |
| Công tắc và dây jumper | Ảnh thấy công tắc và dây | Định mức công tắc, từng dây đi đâu; màu dây không đủ chứng minh chức năng |

### 3.1 Điều khiển 4 motor qua L298N

L298 là **dual full-bridge driver**: một IC có hai cầu H độc lập. Vì thế kiến trúc điều khiển hợp lý nhất cho khung xe thường là hai nhóm trái/phải (differential drive). Nếu xe đang ghép hai motor bên trái vào một kênh và hai motor bên phải vào kênh còn lại, ta có thể điều khiển hai bên độc lập; tuy nhiên phải đối chiếu sơ đồ/video gốc và wiring thực tế trước khi chốt.

Người dùng xác nhận cấu hình 4 motor đã từng chạy; vì vậy **không được tự ý thay L298N chỉ vì thấy có 4 motor**. Đồng thời việc từng chạy không thay thế việc kiểm tra tình trạng hiện tại, dòng tải, đầu nối và nhiệt độ. Datasheet L298 xác nhận đây là driver cầu H kép; board module thực tế có thể khác nhau về layout/tản nhiệt/linh kiện phụ. Chỉ thay đổi cấu hình nếu có bằng chứng kỹ thuật hoặc vấn đề thực tế.

**Giới hạn điều khiển:** Một L298N hai kênh không tạo ra bốn kênh điều khiển độc lập. Trong app v0.3, mục “motor test” chỉ nên là test nhóm trái và nhóm phải, không phải bốn thanh tốc độ độc lập cho từng motor.

### 3.2 Nguồn 2 cell 18650

Người dùng xác nhận bộ khay hai cell 18650. Chưa xác minh được khay nối tiếp hay song song, loại cell, tình trạng, mạch bảo vệ hoặc điện áp pack. Không tự tạo sơ đồ nguồn dựa trên ảnh. Trước khi cấp nguồn lại, cần người có kinh nghiệm kiểm tra cell/khay, không để chập cực, không sử dụng cell hư hỏng hoặc nóng bất thường và không sạc khi không có giám sát phù hợp. Dừng nếu có dấu hiệu nóng, mùi lạ, phồng hoặc dây/đầu nối bất thường.

## 4. Kiến trúc hệ thống đề xuất

```text
ANDROID APP (React + TypeScript)
  ├── Dashboard / D-pad / Joystick / Settings / Diagnostics
  ├── DriveMixer + Profile + Trim + EventLog
  └── Transport interface
          │
          ▼
CAPACITOR APP SHELL
  └── Custom native Android plugin (Kotlin/Java)
          │  Bluetooth Classic RFCOMM / SPP
          ▼
HC-05 Bluetooth UART
          │  UART TX/RX
          ▼
ARDUINO UNO FIRMWARE
  ├── Protocol parser + sequence/ACK
  ├── Drive controller (left/right command)
  ├── L298N driver adapter
  ├── Watchdog + STOP state
  └── Status reporter
          │
          ▼
L298N — 2 independent H-bridge channels
  ├── Channel A → motor group (mapping to verify)
  └── Channel B → motor group (mapping to verify)
          │
          ▼
4 DC geared motors + 4 wheels
```

Power distribution từ khay pin tới logic/driver chưa được xác nhận và phải được vẽ riêng sau khi truy vết wiring. Không coi sơ đồ khối trên là sơ đồ đấu dây.

## 5. App — kiến trúc và cấu trúc source

### 5.1 Stack đã chốt

- UI: React + TypeScript (`.tsx`) + CSS.
- Tooling: Vite.
- Android container: Capacitor.
- Native Bluetooth: custom Capacitor plugin viết bằng Kotlin hoặc Java, vì HC-05 là hướng Bluetooth Classic serial/SPP; Web Bluetooth BLE không phải giao diện kết nối phù hợp.
- Dev environment: Windows + VS Code; test trên Android phone.
- Browser mode: `MockTransport` để xây UI và test logic trước khi kết nối phần cứng.

Tại ngày tài liệu, trang Vite yêu cầu Node.js 20.19+ hoặc 22.12+; tài liệu Capacitor hiện hành là v8 và yêu cầu Android Studio/Android SDK tương ứng. Khi khởi tạo repo, cần chốt version thực tế trong `package-lock.json` và ghi vào `ENVIRONMENT.md`, không cài trôi nổi mà không lưu version.

### 5.2 Cấu trúc thư mục đề xuất

```text
robot-car/
├── android/                       # Capacitor Android project
├── src/
│   ├── app/                       # Router, providers, app state
│   ├── components/                # Header, cards, controls, dialogs
│   ├── features/
│   │   ├── connection/             # Pair/connect/disconnect/status
│   │   ├── drive/                  # D-pad, joystick, speed, trim
│   │   ├── diagnostics/            # Protocol test, event log
│   │   └── settings/               # Profiles and local preferences
│   ├── domain/
│   │   ├── driveMixer.ts           # Joystick -> left/right targets
│   │   ├── driveProfiles.ts        # Precision/Normal/Sport caps
│   │   └── types.ts
│   ├── protocol/
│   │   ├── encode.ts               # Build ASCII frames
│   │   ├── decode.ts               # Parse Arduino responses
│   │   └── messages.ts
│   ├── transport/
│   │   ├── Transport.ts            # Common interface
│   │   ├── MockTransport.ts        # Browser simulation
│   │   └── CapacitorBluetooth.ts   # JS wrapper over native plugin
│   ├── storage/                    # Preferences only
│   ├── styles/
│   ├── App.tsx
│   └── main.tsx
├── capacitor.config.ts
├── package.json
└── README.md

android/app/src/main/java/.../bluetooth/
└── BluetoothClassicPlugin.kt       # Native RFCOMM/SPP implementation
```

### 5.3 Quy tắc thiết kế

- UI không gọi Bluetooth API trực tiếp; chỉ dùng `Transport` interface.
- `MockTransport` và `CapacitorBluetooth` dùng cùng interface để chuyển môi trường dễ dàng.
- `DriveMixer` là pure function, test được bằng unit test.
- Không để event handler joystick phụ thuộc DOM/browser APIs ngoài component.
- Native connect/read/write không chạy trên UI thread; có vòng đọc dữ liệu, đóng socket đúng cách và phát event về JS.
- Mất kết nối, app background hoặc lỗi transport phải đưa trạng thái UI về disconnected và gửi STOP khi kênh còn hoạt động; firmware watchdog là lớp bảo vệ cuối cùng.
- App không tự động phục hồi lệnh tốc độ cũ sau reconnect.

## 6. Bluetooth Classic — thiết kế kết nối Android

HC-05 được dùng như Bluetooth Classic serial module (SPP) theo mục tiêu thiết kế. Android native plugin sẽ:

1. Đọc danh sách thiết bị đã pair hoặc mở màn hình chọn thiết bị.
2. Xin quyền `BLUETOOTH_CONNECT` với Android 12/API 31 trở lên. Chỉ xin `BLUETOOTH_SCAN` nếu app tự thực hiện discovery; không xin quyền không cần thiết.
3. Kết nối RFCOMM theo UUID SPP well-known `00001101-0000-1000-8000-00805F9B34FB` sau khi xác nhận module quảng bá SPP.
4. Thực hiện connect trên worker thread, không khóa UI thread.
5. Dùng InputStream/OutputStream để nhận/gửi dữ liệu có khung newline.
6. Đóng socket và dừng reader thread khi disconnect/lifecycle kết thúc.

Android yêu cầu quyền Bluetooth phù hợp theo target SDK; từ Android 12 trở lên `BLUETOOTH_CONNECT` và `BLUETOOTH_SCAN` là runtime permissions tùy chức năng. Kết nối RFCOMM là blocking call và cần chạy khỏi main thread. UUID SPP nói trên được Android API reference gợi ý cho Bluetooth serial boards; vẫn cần xác minh HC-05 breakout/firmware thực tế.

**Lưu ý:** Không dựa vào Web Bluetooth trong trình duyệt để kết nối HC-05. Web UI chỉ chạy simulation; kết nối HC-05 thật đi qua Android native plugin. Nếu module HC-05 có firmware tùy chỉnh/không chuẩn, quy trình pair, PIN và SPP có thể khác; xử lý bằng chẩn đoán thực tế, không đoán mật khẩu.

## 7. Firmware Arduino — thiết kế module

### 7.1 Module firmware

- `BluetoothUart`: abstraction cho serial Bluetooth; pin/baud để trong config và chỉ chốt sau khi khôi phục sơ đồ.
- `ProtocolParser`: đọc frame theo dòng, giới hạn độ dài buffer, kiểm tra số trường và dải giá trị.
- `DriveController`: nhận setpoint trái/phải -255..255.
- `L298NDriver`: adapter chuyển signed PWM thành direction + enable; mapping pin để trong `config.h` sau khi xác minh.
- `SafetyWatchdog`: theo dõi thời điểm command hợp lệ gần nhất; timeout thì dừng hai kênh.
- `StatusReporter`: trả phiên bản firmware, trạng thái watchdog và setpoint đang áp dụng.

### 7.2 Quy tắc an toàn bắt buộc

- Sau reset/boot: motor OFF, setpoint 0.
- `STOP` là lệnh ưu tiên, không cần sequence tăng dần để có hiệu lực.
- Frame sai/giá trị ngoài dải: bỏ qua và báo lỗi; không biến dữ liệu sai thành tốc độ.
- Nếu không nhận command/heartbeat hợp lệ trong khoảng timeout cấu hình (giá trị khởi đầu đề xuất 600 ms, phải thử nghiệm và điều chỉnh), dừng motor.
- Khi mất kết nối: không tiếp tục lệnh cuối vô thời hạn.
- Không cho phép tự chạy lại sau reconnect; cần người dùng thao tác điều khiển mới.

### 7.3 Drive mixing

Input joystick: `x` và `y` chuẩn hóa trong [-1.0, +1.0]. Quy tắc differential-drive dự kiến:

```text
left  = clamp(y + x, -1.0, +1.0)
right = clamp(y - x, -1.0, +1.0)
```

Sau đó áp dụng profile cap và trim trái/phải, rồi chuyển về signed PWM trong [-255, +255]. Quy ước dấu/chiều tiến phải hiệu chỉnh trên xe thực tế vì motor có thể lắp ngược chiều. Cần test với bánh không chạm sàn và tốc độ thấp dưới sự giám sát phù hợp.

## 8. Giao thức app ↔ Arduino — đề xuất v0.1

Giao thức này là **thiết kế mới đề xuất**, chưa phải giao thức của video RC Man hay firmware cũ. Dùng ASCII line-based, mỗi frame kết thúc bằng `\n`; parser bỏ qua `\r` nếu có. Dễ debug bằng serial monitor và Bluetooth terminal.

| Frame | Hướng | Ý nghĩa |
|---|---|---|
| `HELLO,1` | App → UNO | Bắt đầu handshake, protocol version 1 |
| `READY,ROBOCAR,1` | UNO → App | Firmware sẵn sàng |
| `CMD,seq,left,right` | App → UNO | Setpoint hai bên, mỗi bên -255..255 |
| `ACK,seq` | UNO → App | Xác nhận frame đã nhận hợp lệ |
| `PING,seq` | App → UNO | Heartbeat/kiểm tra đường truyền |
| `PONG,seq` | UNO → App | Phản hồi heartbeat |
| `STAT,fw,left,right,wd` | UNO → App | Firmware, setpoint đang áp dụng, watchdog status |
| `STOP` | App → UNO | Dừng ngay hai kênh |
| `ERR,code` | UNO → App | Mã lỗi parser/protocol |

Ví dụ:

```text
HELLO,1\n
READY,ROBOCAR,1\n
CMD,42,120,120\n
ACK,42\n
PING,43\n
PONG,43\n
STOP\n```

Ràng buộc:
- `seq` là số nguyên tăng dần theo phiên kết nối; xử lý wrap-around có kiểm thử.
- `left/right` chỉ nhận số nguyên [-255,255].
- Giới hạn frame tối đa (ví dụ 48 byte) để tránh tràn buffer trên UNO.
- Firmware không thực thi frame thiếu trường, sai định dạng hoặc ngoài range.
- ACK xác nhận nhận lệnh; không đồng nghĩa bánh đã đạt tốc độ thực.
- `STAT` phản ánh setpoint phần mềm, không phải encoder feedback.
- Nếu sau này thêm checksum/CRC, tăng protocol version và giữ tương thích có chủ đích.

## 9. Thiết kế UX/UI Advanced

### Màn hình Dashboard

- Header: ROBOT CAR, trạng thái BT, tên thiết bị đang kết nối.
- Khu vực điều khiển chính: chuyển D-pad/Joystick.
- Nút STOP nổi bật, dễ chạm, luôn hiện.
- Speed slider và profile Precision / Normal / Sport.
- Hiển thị setpoint L/R, mode đang dùng và watchdog/link state.

### Màn hình Diagnostics

- Protocol version và firmware version.
- Kết nối/độ ổn định: thời gian từ ACK gần nhất, số lỗi parser/transport trong phiên (nếu thu thập được).
- Motor group test: Left group / Right group, chỉ kích hoạt khi chassis được kê an toàn và pin map đã xác minh.
- Event log: timestamp + loại sự kiện + nội dung ngắn.

### Settings

- Control mode mặc định: D-pad.
- Profile và speed cap.
- Left/right trim với giới hạn phần mềm.
- Reconnect preference; không tự resume movement.
- Clear event log / reset preferences.

## 10. Kế hoạch triển khai theo phase

| Phase | Deliverable | Điều kiện hoàn thành |
|---|---|---|
| P0 — Re-baseline | Ảnh hiện trạng, sơ đồ dây, danh sách model và nguồn | Pin map/nguồn được ghi lại, không suy đoán |
| P1 — App shell | React + TS + Vite, layout, routing, design tokens | Chạy browser và responsive Android viewport |
| P2 — Drive domain | DriveMixer, profile, trim, unit tests | Test vectors cho tiến/lùi/quay/stop đạt |
| P3 — Mock integration | MockTransport + UI state + event log | Demo UI điều khiển giả lập không cần xe |
| P4 — Arduino firmware | Parser, L298 adapter, watchdog, status | Serial tests; STOP và timeout hoạt động |
| P5 — Android Bluetooth | Capacitor plugin Classic SPP | Connect/read/write/disconnect trên HC-05 thực |
| P6 — Full integration | App ↔ HC-05 ↔ UNO ↔ L298N ↔ 4 motor | Chạy test chức năng có kiểm soát, không tự resume |
| P7 — Advanced polish | Trim, profiles, diagnostics, saved settings | Tất cả tính năng Level 2 đã test và ghi lại |

## 11. Kế hoạch kiểm thử và tiêu chí nghiệm thu

### Không có xe / chỉ browser
- UI responsive; d-pad/joystick state; stop; speed profiles; trim.
- DriveMixer unit tests cho các góc joystick.
- Protocol encoder/decoder tests: valid, malformed, truncated, out-of-range.
- MockTransport simulate connect/disconnect/timeout/ACK/ERR.

### Firmware trên bàn test
- Boot luôn STOP.
- Parse từng loại frame; từ chối frame lỗi.
- STOP luôn dừng cả hai kênh.
- Watchdog timeout dừng hai kênh.
- Parser không treo khi nhận frame dài/sai liên tục.
- Chưa nối motor thì xác minh logic/serial trước khi thử chuyển động.

### Hardware integration
- Trước khi cấp nguồn: đối chiếu sơ đồ, pin map, terminal, polarities, thông số và tình trạng pack/cell với người có kinh nghiệm.
- Test từng nhóm ở mức lệnh thấp, chassis được kê chắc để bánh không chạm sàn; không chạm tay vào bánh/nhông khi đang cấp nguồn.
- Kiểm tra chiều tiến từng bên; hiệu chỉnh direction mapping.
- Thử STOP bằng app, nhả joystick, mất Bluetooth và timeout.
- Dừng test nếu driver, motor, dây hoặc cell nóng bất thường, có mùi lạ, tiếng bất thường hoặc reset liên tục.

### Điều kiện nghiệm thu Level 2

- App Android cài và mở được trên điện thoại thử nghiệm.
- Pair/connect/disconnect HC-05 ổn định và UI phản ánh đúng trạng thái.
- D-pad và joystick điều khiển đúng chiều sau calibration.
- Speed profiles và trim ảnh hưởng đúng setpoint.
- STOP và watchdog dừng được motor trong trường hợp bình thường và khi mất link.
- Diagnostic status không tuyên bố đo tốc độ/pin nếu không có sensor.
- Không tự chạy sau reconnect hoặc app mở lại.
- Có sơ đồ wiring as-built, pin map, firmware version, app version và test log.

## 12. Rủi ro và câu hỏi còn mở

| Mục | Rủi ro/điểm chưa biết | Cách đóng |
|---|---|---|
| Sơ đồ gốc | Link code/schematic trong mô tả video chưa trích được URL đích | Người dùng gửi link tải nếu còn, hoặc ảnh sơ đồ/video frame |
| Motor grouping | Chưa biết 4 motor đang ghép theo hai bên thế nào | Đối chiếu sơ đồ gốc và truy vết dây |
| L298N | Board clone/thermal/current khác nhau | Đọc mã board, thông số motor và quan sát test có giám sát |
| HC-05 | Firmware/baud/PIN có thể khác; video cảnh báo module custom | Kiểm tra tên thiết bị, pairing và thử UART theo tài liệu module |
| Battery pack | Cách nối khay 2 cell và tình trạng cell chưa biết | Kiểm tra nhãn/điện áp/tình trạng bởi người có kinh nghiệm |
| Android permissions | Android 12+ thay đổi Bluetooth runtime permissions | Dùng manifest/runtime permission theo target SDK |
| Capacitor | Plugin Bluetooth Classic custom phải tự kiểm thử | Prototype native plugin riêng, không phụ thuộc plugin BLE không tương thích |

### Các thông tin cần người dùng cung cấp khi làm P0

1. Ảnh toàn xe nhìn từ trên xuống và mặt dưới, rõ cả bốn motor.
2. Ảnh cận cảnh toàn bộ nhãn chân L298N, hai mặt board nếu có.
3. Ảnh cận HC-05 thấy chân VCC/GND/TXD/RXD và KEY/EN/STATE (nếu có).
4. Ảnh nhãn trên từng motor và nhãn hai cell 18650; không tháo vỏ cell.
5. Nếu tìm được: link file code/sơ đồ mạch mà RC Man đặt trong mô tả video.

## 13. Cấu hình môi trường phát triển

- VS Code trên Windows.
- Node.js theo yêu cầu Vite hiện tại (trang Vite ghi Node 20.19+ hoặc 22.12+).
- React + TypeScript + Vite.
- Capacitor v8 theo tài liệu hiện hành; Android Studio và Android SDK phù hợp.
- Android Studio/SDK version phải được ghi lại sau khi cài, vì build native phụ thuộc toolchain.
- Đề xuất repo có `README.md`, `ENVIRONMENT.md`, `CHANGELOG.md`, `docs/hardware/`, `docs/protocol/`, `firmware/`, `app/`.

## 14. Prompt khởi động cho AI tiếp quản

> Bạn đang tiếp quản dự án ROBOT-CAR-UNO-BT, phiên bản tài liệu v0.3 Advanced. Người dùng xác nhận phần cứng: Arduino UNO, L298N, HC-05, đế hai cell 18650 và 4 motor; cấu hình 4 motor từng chạy được trong dự án cũ. Video RC Man (https://youtu.be/7TohEboIngc) là tài liệu tham khảo cho dự án gốc, không phải yêu cầu sao chép app/code. Mục tiêu là tự xây app Android React + TypeScript + Vite + CSS, đóng gói Capacitor, custom native Android Bluetooth Classic SPP plugin, firmware Arduino mới và protocol riêng. Chỉ làm Level 2 Advanced: D-pad + joystick, speed profiles, left/right trim, status software, event log, diagnostics, saved settings, STOP + watchdog. Không đưa tự hành/camera/line follower/obstacle avoidance/AI hoặc tính năng cần sensor/module chưa có vào scope. Một L298N là dual H-bridge, vì vậy không hứa điều khiển độc lập 4 motor; cần kiểm tra cách nhóm motor trái/phải trên sơ đồ gốc và xe thực. Phân biệt rõ dữ kiện từ video, xác nhận của người dùng và thiết kế đề xuất. Không bịa pin map, baud, wiring nguồn, hoặc test results. Ưu tiên P0: phục hồi sơ đồ gốc và lập wiring as-built; sau đó dựng app mock trước khi tích hợp Bluetooth thật. Luôn đặt STOP mặc định và watchdog khi mất link.

## 15. Nguồn tham khảo

1. **Video gốc RC Man:** [Robot điều khiển bằng bluetooth điện thoại V1](https://youtu.be/7TohEboIngc) — phần mô tả linh kiện và tài nguyên code/sơ đồ/app.
2. **Android Developers:** [Bluetooth permissions](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions) — quyền Bluetooth theo Android version/target SDK.
3. **Android Developers:** [Connect Bluetooth devices](https://developer.android.com/develop/connectivity/bluetooth/connect-bluetooth-devices) — RFCOMM socket, connect thread và trao đổi dữ liệu.
4. **Android API:** [BluetoothDevice.createRfcommSocketToServiceRecord](https://developer.android.com/reference/android/bluetooth/BluetoothDevice) — UUID SPP `00001101-0000-1000-8000-00805F9B34FB` được nhắc cho Bluetooth serial boards.
5. **Capacitor:** [Android documentation](https://capacitorjs.com/docs/android) và [Plugins](https://capacitorjs.com/docs/plugins) — Android runtime và bridge JS/native.
6. **Vite:** [Getting Started](https://vite.dev/guide/) — yêu cầu Node.js hiện hành.
7. **Arduino:** [UNO R3 hardware page](https://docs.arduino.cc/hardware/uno-rev3/) — tổng quan phần cứng UNO.
8. **STMicroelectronics:** [L298 product page](https://www.st.com/en/motor-drivers/l298.html) và [L298 datasheet PDF](https://www.st.com/resource/en/datasheet/cd00000240.pdf) — dual full-bridge driver.

## 16. Lịch sử phiên bản

| Version | Ngày | Thay đổi |
|---|---|---|
| 0.1 | 28-11-2026 | Baseline ban đầu từ ảnh và yêu cầu tự xây app. |
| 0.2 | 28-11-2026 | Người dùng xác nhận UNO, L298N, HC-05, đế 2 cell 18650 và 4 motor; bổ sung video tham khảo. |
| 0.3 | 28-11-2026 | Làm lại scope: tham khảo video để nâng cấp dự án; xác định rõ Level 2 Advanced; loại bỏ Level 3 cần sensor/module; định nghĩa app architecture, firmware, protocol và kiểm thử riêng. |

---

**End of handover — ROBOT-CAR-UNO-BT v0.3 Advanced**
