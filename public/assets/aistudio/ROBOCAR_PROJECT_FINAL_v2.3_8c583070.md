# ROBOCAR-UNO-BT — PROJECT FINAL v2.3

**Tên bản:** Schematic-updated / recovery-first handover  
**Ngày cập nhật:** 2026-11-28  
**Trạng thái:** Arduino UNO đã được kiểm tra độc lập; xe đang tháo rời; người dùng vừa tạo lại schematic tham khảo theo video RC Man.  
**Mục đích:** Cho AI/developer khác tiếp quản đúng tiến độ, dùng sơ đồ mới nhất làm bản thiết kế tham khảo cho lần lắp lại, giữ code legacy làm baseline và không tự tuyên bố phần cứng đã được kiểm chứng.

---

## 0. ĐỌC TRƯỚC — TÓM TẮT ĐIỂM TIẾP QUẢN

Đây là dự án xe robot 4 motor đã từng hoạt động trong quá khứ. Người dùng cho biết trước đây đã đấu theo video RC Man, dùng firmware Arduino `.ino` đã gửi và app Android **Bluetooth RC Car Controller** để điều khiển. Trong lần khôi phục hiện tại, người dùng đã tháo các module khỏi UNO để kiểm tra riêng board. Người dùng vừa tự vẽ lại một sơ đồ mới dựa trên video RC Man và gửi ảnh vào ngày 2026-11-28.

### Trạng thái đã xác nhận trong phiên hiện tại

- Arduino UNO chỉ nối với PC qua USB; các module xe vẫn tháo rời.
- Arduino IDE đã chọn board `Arduino Uno` và nhận cổng COM (số COM chưa lưu).
- `Get Board Info`: `Unknown board`, VID `0x1A86`, PID `0x7523`, SN `null`.
- VID/PID tương thích nhóm USB-to-Serial WCH CH340/CH341; chưa xác định mã MCU chính trên board, không khẳng định board chính hãng hay clone.
- Ví dụ Blink: Verify thành công (`Done compiling`); Upload thành công (`Done uploading`); người dùng báo đèn L nhấp nháy.
- Vì đã Upload Blink nên firmware đang nằm trong UNO là Blink. Sketch điều khiển xe cũ **chưa được nạp lại**.
- Sketch legacy `.ino` chưa Verify lại trong phiên này.
- HC-05, L298N, pin holder và 4 motor chưa nối lại; Bluetooth/motor chưa test.
- App mới ROBOCAR chưa được tạo.
- Người dùng vừa gửi schematic mới: `Schematic_Adruino-rc-car-bluetooth_2026-11-28.png`, tiêu đề trong bản vẽ `ARDUINO RC CAR by KorlenDev`, REV 1.0, ngày 2026-11-28. Đây là sơ đồ mới nhất do người dùng tự vẽ lại theo video RC Man, **chưa được xác minh bằng cách lắp và đo trên xe thật**.

### Source-of-truth — phân biệt đúng các nguồn

1. **Schematic mới ngày 2026-11-28:** bản vẽ tham khảo mới nhất do người dùng tái dựng theo video RC Man; dùng để chuẩn bị đối chiếu khi lắp lại. Chưa phải ảnh chụp as-built và chưa phải xác nhận đã đấu dây.
2. **Legacy `.ino` do người dùng cung cấp:** nguồn phần mềm baseline. Người dùng nhớ đã dùng được trước đây. Giữ nguyên, không sửa/ghi đè.
3. **Video RC Man:** nguồn tham khảo lịch sử cho build cũ: https://youtu.be/7TohEboIngc. Người dùng xác nhận trước đây đấu theo video này.
4. **App cũ `Bluetooth RC Car Controller`:** người dùng nhớ đã dùng app này với firmware cũ. App/version/publisher chưa xác minh lại.
5. **Schematic transcription cũ do người dùng gõ:** lưu trữ tham khảo, không coi là sơ đồ vật lý. Người dùng đã nói không đấu theo bản đó và nghi nó có chi tiết sai.
6. **Mọi firmware/protocol do AI đề xuất trước đây:** chỉ là đề xuất, không xem là firmware đang chạy hoặc đã test.

**Quy tắc:** Không lấy schematic transcription cũ làm pinout. Không nói sơ đồ mới đã được kiểm chứng vật lý. Không upload firmware xe cho tới khi xác minh sơ đồ nguồn/dây ngoài thực tế.

---

## 1. MỤC TIÊU DỰ ÁN

### Phase A — Khôi phục baseline legacy

Khôi phục xe đã từng chạy bằng cách đối chiếu sơ đồ mới với video RC Man và code `.ino` cũ, sau đó dùng lại app `Bluetooth RC Car Controller`. Không cần đợi app mới mới được thử hệ thống cũ.

### Phase B — ROBOCAR Advanced Level 2

- Phát triển app Android mới bằng Google AI Studio Build mode.
- Stack app: Kotlin + Jetpack Compose + Material 3.
- Giao tiếp HC-05 bằng Bluetooth Classic RFCOMM/SPP, không dùng BLE/Web Bluetooth.
- Tự thiết kế protocol và firmware Arduino C++ mới.
- App và firmware dùng chung protocol version; mỗi lần nâng cấp phải giữ compatibility rõ ràng.
- Scope tối đa với phần cứng hiện tại: Advanced Level 2.

### Không thuộc phạm vi hiện tại

Không tự hành, camera, GPS, line-following, tránh vật cản, AI driving, đo RPM, đo dòng/đo nhiệt độ hoặc phần trăm pin thật vì chưa có module cảm biến phù hợp được xác nhận.

---

## 2. PHẦN CỨNG HIỆN CÓ

| Thành phần | Số lượng | Trạng thái |
|---|---:|---|
| Arduino UNO | 1 | Đã nhận diện dạng UNO; MCU/chính hãng/clone chưa xác minh. |
| USB-to-Serial | 1 | VID `1A86`, PID `7523`; CH340-family compatible. |
| Driver L298N module | 1 | Người dùng xác nhận; ảnh thấy board đỏ có heatsink. |
| HC-05 Bluetooth | 1 | Người dùng xác nhận; ảnh có breakout xanh. |
| Motor giảm tốc TT-130 + bánh | 4 | Người dùng xác nhận 4 motor; option mua cụ thể và stall current chưa xác minh. |
| Holder 2 cell 18650 | 1 | Người dùng xác nhận; ảnh thấy holder. |
| Cell 18650 | 2 | Model, tình trạng, protection và topology chưa đo/xác minh. |
| Công tắc / khung / dây | Một số | Thấy trong ảnh; trạng thái từng dây chưa kiểm tra. |

### Link motor/bánh xe do người dùng cung cấp

https://shopee.vn/Tt-%C4%90%E1%BB%99ng-C%C6%A1-130-%C4%90%E1%BB%99ng-C%C6%A1-B%C3%A1nh-Xe-%C3%94-T%C3%B4-Robot-B%C3%A1nh-Xe-%C3%94-T%C3%B4-Th%C3%B4ng-Minh-Robot-B%C3%A1nh-R%C4%83ng-%C4%90%E1%BB%99ng-C%C6%A1-Cho-Arduino-DC3V-6V-B%C3%A1nh-R%C4%83ng-%C4%90%E1%BB%99ng-C%C6%A1-i.578443443.28162601182?extraParams=%7B%22display_model_id%22%3A251682337528%2C%22model_selection_logic%22%3A3%7D&sp_atk=bf4a4438-e3b4-42d7-9307-c7ad3bde0b60&xptdk=bf4a4438-e3b4-42d7-9307-c7ad3bde0b60

Tên listing thể hiện động cơ TT-130 DC 3V–6V, nhưng chưa biết biến thể người dùng mua hoặc dòng kẹt trục. Không suy ra dòng motor từ tiêu đề listing.

### Pin pack

Người dùng xác nhận 2 cell 18650. Schematic mới ghi `2x18650` và có chú thích điện áp khoảng `7.2V`; đây là nhãn trên bản vẽ, không phải số đo điện áp hiện tại. Không tự kết luận topology, cell health, protection hay charger. Kiểm tra pack bằng người lớn/người có kinh nghiệm trước khi cấp điện.

---

## 3. SCHEMATIC MỚI — BẢN VẼ NGƯỜI DÙNG TÁI DỰNG THEO RC MAN

**File ảnh:** `assets/06_user_recreated_rc_man_schematic_2026-11-28.png`  
**Tên trong bản vẽ:** `ARDUINO RC CAR by KorlenDev`  
**REV:** 1.0  
**Ngày:** 2026-11-28  
**Vai trò:** Bản vẽ tham khảo wiring mới nhất để đối chiếu khi phục hồi xe. Không phải xác nhận as-built.

![Schematic do người dùng vẽ lại theo video RC Man](assets/06_user_recreated_rc_man_schematic_2026-11-28.png)

### 3.1 Kết nối Arduino ↔ L298N thể hiện trên sơ đồ

| Arduino UNO | L298N | Chức năng | So với legacy `.ino` |
|---|---|---|---|
| D5 | ENA | Enable/PWM channel A | Khớp |
| D6 | IN1 | Direction A1 | Khớp |
| D7 | IN2 | Direction A2 | Khớp |
| D8 | IN3 | Direction B1 | Khớp |
| D9 | IN4 | Direction B2 | Khớp |
| D10 | ENB | Enable/PWM channel B | Khớp |

**Kết luận:** Mapping điều khiển motor trên schematic mới khớp với các biến pin trong code legacy: `ENA=5`, `IN1=6`, `IN2=7`, `IN3=8`, `IN4=9`, `ENB=10`. Đây là đối chiếu giữa hai nguồn tài liệu, chưa xác nhận dây vật lý đã lắp đúng.

### 3.2 Kết nối HC-05 thể hiện trên sơ đồ

Schematic thể hiện hai đường UART chéo giữa RXD/TXD của HC-05 và D3/D4 của UNO. Điều này phù hợp với ý nghĩa của `SoftwareSerial HC05(4, 3)`:

- `SoftwareSerial` dùng tham số `(RX, TX)`.
- Arduino D4 là RX phần mềm, vì vậy nhận từ HC-05 TXD.
- Arduino D3 là TX phần mềm, vì vậy gửi tới HC-05 RXD.
- Theo bản vẽ: HC-05 GND về GND chung; HC-05 VCC tới 5V UNO.

Comment cũ `//TX, RX` ngay sau constructor dễ gây nhầm; không dùng comment đó để đảo thứ tự tham số. Khi lắp thật, đối chiếu ký hiệu pin trên breakout HC-05 và kiểm tra mức logic/nguồn theo đúng board breakout.

### 3.3 Nhóm đầu ra motor

Schematic mới vẽ hai cặp motor mắc song song:

- Channel A: `OUT1` và `OUT2` điều khiển chung M1 + M2.
- Channel B: `OUT3` và `OUT4` điều khiển chung M3 + M4.

L298N có hai kênh H-bridge; với kiểu mắc này, mỗi kênh điều khiển một nhóm hai motor cùng lúc. Không phải điều khiển bốn motor độc lập.

### 3.4 Kết nối nguồn — có một điểm đỏ cần kiểm tra

Schematic có các nhãn `+12V`, `GND`, `+5V` ở L298N, nguồn `2x18650 (~7.2V)` và các dây tới UNO/HC-05. Khi nhìn theo nét vẽ, đường `+5V` của module L298N **có vẻ được nối chung tới chân `VIN` của Arduino UNO**. Đây là điểm chưa được xác minh và không được lắp/cấp điện theo suy đoán.

Tài liệu Arduino nêu dải điện áp khuyến nghị đưa vào VIN của UNO Rev3 là 7–12V; VIN đi vào đầu vào bộ ổn áp onboard. Vì vậy không được mặc định một đường 5V logic từ module L298N có thể cấp vào VIN. Cần xác minh chính xác net và revision board trước khi đấu. Tham khảo: https://docs.arduino.cc/learn/electronics/power-pins/

Trước khi cấp nguồn, cần kiểm tra trực tiếp trên module L298N:

- Đúng terminal `12V/Vs`, `GND`, `5V/Vss` theo đúng revision module.
- Jumper regulator 5V trên module đang ở trạng thái nào.
- Chân `5V` của module đang là đầu ra regulator hay đầu vào logic khi jumper thay đổi.
- Đường `+5V` của L298N đang nối tới chân nào của UNO; không đưa 5V vào `VIN` và không nối song song hai nguồn 5V không chủ ý.
- Cực tính pack, loại holder, cell và công tắc.
- Listing motor ghi 3–6V; phải xác minh điện áp phù hợp với motor thực tế trước khi cấp pack, không coi sụt áp của L298N là bộ ổn áp bảo vệ motor.

Không coi nhãn `7.2V` trong sơ đồ là phép đo. Không cấp nguồn chỉ dựa trên màu dây hoặc sơ đồ hình vẽ; người có kinh nghiệm cần kiểm tra topology và cực tính trước.

---

## 4. CÂU HỎI VỀ ĐẢO OUT1/OUT2 — CÓ THỂ SỬA CHIỀU MOTOR SAU KHÔNG?

**Có.** Với motor DC chổi than, đảo cực tính giữa hai đầu ra của cùng một kênh sẽ đảo chiều quay.

- Nếu cả nhóm M1/M2 quay ngược so với chiều mong muốn: khi đã ngắt nguồn hoàn toàn, đảo hai dây chung tại cặp `OUT1`/`OUT2` (hoặc đổi logic chiều của channel A trong firmware).
- Nếu cả nhóm M3/M4 quay ngược: ngắt nguồn, đảo hai dây tại `OUT3`/`OUT4` (hoặc đổi logic channel B trong firmware).
- Nếu chỉ một motor trong nhóm quay ngược so với motor ghép cùng kênh: ngắt nguồn và đảo hai dây của riêng motor đó để hai bánh trong cùng nhóm cùng tạo hướng lực mong muốn.

### Phân biệt ba lỗi khác nhau

| Hiện tượng | Ý nghĩa | Hướng hiệu chỉnh |
|---|---|---|
| Cả cặp motor của channel quay ngược | Cực tính đầu ra channel bị đảo so với quy ước mong muốn | Đảo cặp dây OUT của channel hoặc đảo logic INx trong firmware |
| Một motor trong cặp quay ngược | Cực tính riêng motor đó ngược với motor ghép cặp | Đảo hai dây của riêng motor đó |
| Hai nhóm trái/phải bị hoán đổi | Nhóm motor đang vào nhầm channel A/B | Sau khi ngắt nguồn, chuyển đúng nhóm output hoặc sửa mapping trong firmware |

Không cần cố đoán đúng chiều ở bản vẽ ngay lần đầu. Ghi lại kết quả thực tế và điều chỉnh có kiểm soát. **Không đổi dây khi mạch đang cấp điện.** Tránh để bánh quay tự do trên bàn; test phải có người lớn/người có kinh nghiệm giám sát, phương tiện ngắt nguồn vật lý và motor/xe được cố định phù hợp.

### Lưu ý tải

Hai motor mắc song song trên mỗi kênh khiến dòng của hai motor cộng lại. Việc xe từng chạy trước đây là lịch sử hữu ích nhưng không thay thế kiểm tra dòng tải/độ nóng. Chưa có số đo stall current nên không tuyên bố module chắc chắn chịu được tải hiện tại.

---

## 5. LEGACY FIRMWARE — GIỮ NGUYÊN

File nguyên bản: `firmware/legacy/legacy_firmware_as_provided.ino`.

Không chỉnh sửa/ghi đè. Người dùng nhớ sketch này đã từng chạy với app Bluetooth RC Car Controller. Trong phiên khôi phục hiện tại, nó chưa Verify và chưa Upload lại.

### 5.1 Pin map suy ra từ code

```cpp
SoftwareSerial HC05 (4, 3); //TX, RX
int ENA = 5;
int IN1 = 6;
int IN2 = 7;
int IN3 = 8;
int IN4 = 9;
int ENB = 10;
```

| Role | Pin |
|---|---:|
| HC-05 TXD → Arduino software RX | D4 |
| Arduino software TX → HC-05 RXD | D3 |
| ENA | D5 |
| IN1 | D6 |
| IN2 | D7 |
| IN3 | D8 |
| IN4 | D9 |
| ENB | D10 |

Schematic mới khớp các chân L298N và thể hiện UART chéo phù hợp với constructor. Chỉ có thể xác nhận wiring sau khi lắp và kiểm tra trên xe.

### 5.2 Thông số và lệnh cũ

- HC-05 UART: `9600` baud.
- USB Serial debug: `9600` baud.
- Speed cố định lúc khởi động: `150/255` qua ENA và ENB.
- Không có lệnh thay đổi tốc độ qua Bluetooth.

| Lệnh | Hàm trong code | Ý nghĩa tên gọi |
|---|---|---|
| `F` | `tien()` | Tiến |
| `B` | `lui()` | Lùi |
| `L` | `trai()` | Trái |
| `R` | `phai()` | Phải |
| `I` | `tien_phai()` | Tiến chéo phải |
| `G` | `tien_trai()` | Tiến chéo trái |
| `J` | `lui_phai()` | Lùi chéo phải |
| `H` | `lui_trai()` | Lùi chéo trái |
| `S` | `Stop()` | Dừng logic |

Tên hướng phụ thuộc cách đặt motor, nhóm trái/phải và polarity. Đây là tên hàm trong code, chưa phải kết quả test lại.

### 5.3 Giới hạn legacy

- Không có watchdog/motion timeout.
- Không có xử lý mất kết nối rõ ràng.
- Không có ACK/telemetry/handshake.
- Lệnh chuyển động có thể giữ trạng thái cho tới lệnh mới.
- `S` chỉ đưa các chân IN về LOW, không ngắt nguồn pin vật lý.
- Speed cố định `150`, không hỗ trợ speed slider.

---

## 6. APP CŨ ĐỂ PHỤC HỒI XE

Người dùng nhớ đã dùng app Android **Bluetooth RC Car Controller** với firmware cũ. Dùng lại đúng app cũ làm legacy test controller trước khi app ROBOCAR mới hoàn thành.

- App cũ chưa xác minh lại publisher/version/link trong phiên này.
- Không tự cài một APK không rõ nguồn chỉ vì tên giống.
- App cũ sẽ gửi các ký tự legacy `F/B/L/R/I/G/J/H/S` nếu đó đúng là app người dùng từng sử dụng.
- Baud `9600` đến từ code; kiểm tra HC-05 module và app khi khôi phục.

Luồng phục hồi:

```text
Bluetooth RC Car Controller (app cũ)
          ↕ Bluetooth Classic
        HC-05
          ↕ UART 9600
     Arduino UNO + legacy .ino
          ↕
         L298N
          ↕
   4 motors (2 groups)
```

Không cần đợi app mới mới được test legacy. Nếu app cũ không còn, dừng lại để xác minh app đúng; không tùy tiện tải ứng dụng trùng tên.

---

## 7. TRẠNG THÁI TIẾN ĐỘ CHÍNH XÁC

| Hạng mục | Trạng thái |
|---|---|
| Arduino IDE | Cài và mở được |
| Board selected | Arduino Uno |
| USB COM | Được nhận; số COM chưa ghi lại |
| Board Info | Unknown board; VID `1A86`, PID `7523`, SN null |
| USB-to-Serial | CH340-family compatible; MCU chính chưa xác định |
| Blink Verify | Done compiling — đạt |
| Blink Upload | Done uploading — đạt; LED L nhấp nháy theo báo cáo người dùng |
| Firmware hiện trong UNO | Blink |
| Legacy `.ino` Verify trong phiên hiện tại | Chưa làm |
| Legacy `.ino` Upload trong phiên hiện tại | Chưa làm |
| Schematic mới | Người dùng vừa vẽ lại; đã đưa vào bộ bàn giao; chưa kiểm chứng vật lý |
| Các module xe | Đang tháo rời |
| HC-05 pair/serial test | Chưa làm |
| L298N test | Chưa làm |
| Motor direction test | Chưa làm |
| Xe chạy lại | Chưa làm |
| App ROBOCAR mới | Chưa tạo |

---

## 8. LỘ TRÌNH THỰC HIỆN — RECOVERY FIRST

### P0 — Arduino/PC bring-up: DONE

Arduino UNO được nhận qua USB; Blink Verify và Upload thành công. Chỉ là kiểm tra độc lập board/USB/bootloader, không phải test xe.

### P1 — Legacy software check: NEXT

1. Mở file `firmware/legacy/legacy_firmware_as_provided.ino` bằng Arduino IDE.
2. Board `Arduino Uno`, chọn đúng COM.
3. Bấm Verify (✓) בלבד; chưa Upload.
4. Ghi lại kết quả/lỗi nguyên văn. Không sửa code gốc trước khi lưu lỗi.

Verify không thay đổi Blink đang lưu trong UNO.

### P2 — Review schematic + restore wiring

1. Dùng ảnh schematic mới trong `assets/06_user_recreated_rc_man_schematic_2026-11-28.png` làm bản vẽ tham khảo mới nhất.
2. Đối chiếu từng terminal trên board L298N và HC-05 thật; không chỉ nhìn biểu tượng schematic.
3. Kiểm tra lại nguồn 2 cell, polarity, jumper 5V regulator trên L298N, chân VIN/5V của UNO.
4. Ghi ảnh wiring thực tế sau khi lắp; cập nhật schematic nếu wiring as-built khác.
5. Chưa cấp nguồn trước khi wiring/power path được người lớn/người có kinh nghiệm kiểm tra.

### P3 — Restore legacy firmware + old app

Chỉ sau khi P2 đã được kiểm tra:
1. Upload sketch legacy nguyên bản (sau khi người dùng xác nhận thực hiện).
2. Pair/kết nối HC-05 với đúng app cũ `Bluetooth RC Car Controller`.
3. Kiểm tra lệnh ngắn, có người giám sát, xe cố định và có ngắt nguồn vật lý đã xác minh.
4. Ghi lại nhóm motor, chiều quay, lệnh thực tế, disconnect behavior và lỗi.
5. Vì firmware cũ không có watchdog, không test không giám sát.

### P4 — Build app ROBOCAR mới (mock first)

- Google AI Studio Build mode.
- Kotlin + Jetpack Compose + Material 3.
- UI Dashboard, paired device picker, connection state, D-pad, diagonal, STOP, event log.
- Đầu tiên dùng mock transport; chưa gửi lệnh motor thật.

### P5 — Native Bluetooth integration

- Bluetooth Classic RFCOMM/SPP tới HC-05.
- Xử lý permission Android theo API level.
- Bluetooth IO ngoài main thread.
- Kết nối không tự phát lệnh chuyển động.
- Giai đoạn legacy gửi đúng byte ký tự cũ; không bật speed slider vì firmware cũ không có speed command.

### P6 — Upgrade firmware + protocol cùng app

- Giữ legacy `.ino` bất biến.
- Tạo firmware mới file/version riêng.
- Chốt protocol specification có version, ACK, timeout, STOP và speed command.
- Đồng bộ app ↔ firmware và test mỗi version compatibility.
- Không ghi telemetry giả; tính năng chỉ hoạt động sau khi firmware hỗ trợ và test thật.

---

## 9. KIẾN TRÚC APP MỚI — ADVANCED LEVEL 2

### Stack

- Google AI Studio Build mode.
- Kotlin, Jetpack Compose, Material 3.
- Android Bluetooth Classic RFCOMM/SPP.
- Android Studio có thể dùng để export, build, debug native project.

### MVP

- Dark dashboard, Bluetooth device picker, connect/disconnect, trạng thái kết nối.
- D-pad và diagonal controls, STOP.
- Event log app events, không mô phỏng số đo motor.
- Legacy compatibility mode gửi `F/B/L/R/I/G/J/H/S`.

### Advanced sau khi firmware hỗ trợ

- Joystick, speed profiles/slider, steering trim, calibration.
- ACK, protocol version, reconnect health, event log mở rộng.
- Cấu hình lưu local.

Không bật tính năng điều khiển không có đối tác firmware hỗ trợ.

---

## 10. AN TOÀN VÀ ĐIỂM CẦN XÁC MINH

1. Power path của schematic mới: kiểm tra terminal L298N `12V/GND/5V`, regulator jumper, Arduino `VIN/5V` và nguồn HC-05 trước khi cấp điện.
2. Pack 2 cell: topology, polarity, cell condition, protection, charger và điện áp đo thực tế.
3. Motor TT-130: exact variant, rated voltage và stall current.
4. Hai motor song song mỗi kênh: tổng dòng và nhiệt của L298N chưa đo.
5. Chiều và vị trí trái/phải của từng motor chưa test.
6. HC-05: breakout revision, baud thực tế, pairing PIN và app cũ.
7. Legacy firmware chưa Verify lại ở session hiện tại.

Ngắt pin trước khi thay đổi dây. Không cắm/rút motor ở output driver khi đang cấp điện. Mọi kiểm tra pin/motor cần người lớn hoặc người có kinh nghiệm điện tử giám sát; có ngắt nguồn vật lý đã kiểm tra. Không dựa riêng vào lệnh `S`.

---

## 11. HƯỚNG DẪN CHO AI TIẾP QUẢN

1. Đọc `README_FIRST.md`, file này và `docs/CURRENT_STATUS_AND_NEXT_STEPS.md` trước khi hướng dẫn.
2. Schematic mới ngày 2026-11-28 là bản vẽ tham khảo mới nhất do người dùng vẽ lại theo RC Man. Không coi là wiring đã lắp/test.
3. Pin map motor trên schematic mới khớp code legacy: D5 ENA, D6 IN1, D7 IN2, D8 IN3, D9 IN4, D10 ENB.
4. HC-05 serial schematic thể hiện D3/D4 cross mapping; đối chiếu với `SoftwareSerial HC05(4,3)` theo `(RX,TX)`.
5. OUT1/OUT2 là channel A, vẽ nhóm M1/M2; OUT3/OUT4 là channel B, vẽ nhóm M3/M4. Đổi chiều một nhóm bằng cách đảo cặp dây OUT tương ứng khi đã ngắt nguồn, hoặc đảo logic firmware; motor lẻ quay ngược thì đảo dây motor lẻ.
6. Schematic cũ được gõ lại từ mô tả trước đó chỉ là archive/reference-only.
7. Trạng thái hiện tại: Blink Verify/Upload đã đạt; UNO đang chạy Blink; legacy chưa Verify/Upload; modules tháo rời; HC-05/motor chưa test; app mới chưa build.
8. Bước tiếp theo là Verify-only legacy `.ino`; chưa Upload cho đến khi wiring/power path được rà soát.
9. Khi phục hồi, dùng app Bluetooth RC Car Controller cũ trước; không đợi app ROBOCAR.
10. App mới dùng Google AI Studio, Kotlin + Jetpack Compose, Bluetooth Classic RFCOMM/SPP.
11. Firmware mới và app phải cùng protocol version; không gọi một tính năng chưa test là đã hoạt động.
12. Không hỏi lại điều đã có trong tài liệu; hỏi một câu làm rõ duy nhất khi thực sự thiếu thông tin thiết yếu.

---

## 12. FILE TREE

```text
ROBOCAR_PROJECT_FINAL_v2.3_SCHEMATIC_UPDATED/
├── README_FIRST.md
├── ROBOCAR_PROJECT_FINAL_v2.3.docx
├── ROBOCAR_PROJECT_FINAL_v2.3.md
├── SHA256SUMS.txt
├── assets/
│   ├── 01_vehicle_and_motor_overview.jpg
│   ├── 02_arduino_uno_closeup.jpg
│   ├── 03_l298n_and_battery_holder.jpg
│   ├── 04_hc05_bluetooth_module.jpg
│   ├── 05_battery_holder_switch.jpg
│   ├── hardware_contact_sheet.jpg
│   └── 06_user_recreated_rc_man_schematic_2026-11-28.png
├── docs/
│   ├── CURRENT_STATUS_AND_NEXT_STEPS.md
│   ├── SCHEMATIC_RC_MAN_RECREATION_2026-11-28.md
│   ├── MOTOR_OUTPUT_DIRECTION_CORRECTION.md
│   ├── LEGACY_CODE_ANALYSIS.md
│   ├── APP_FIRMWARE_ROADMAP.md
│   ├── RC_MAN_VIDEO_REFERENCE.md
│   ├── OLD_SCHEMATIC_REFERENCE_ONLY.md
│   └── EXTERNAL_SOURCES.md
├── firmware/legacy/legacy_firmware_as_provided.ino
└── prompts/GOOGLE_AI_STUDIO_MASTER_PROMPT.md
```

---

## 13. THAM KHẢO

- RC Man — Robot điều khiển bằng bluetooth điện thoại V1: https://youtu.be/7TohEboIngc
- Shopee motor TT-130 DC 3V–6V (listing do người dùng cung cấp): https://shopee.vn/Tt-%C4%90%E1%BB%99ng-C%C6%A1-130-%C4%90%E1%BB%99ng-C%C6%A1-B%C3%A1nh-Xe-%C3%94-T%C3%B4-Robot-B%C3%A1nh-Xe-%C3%94-T%C3%B4-Th%C3%B4ng-Minh-Robot-B%C3%A1nh-R%C4%83ng-%C4%90%E1%BB%99ng-C%C6%A1-Cho-Arduino-DC3V-6V-B%C3%A1nh-R%C4%83ng-%C4%90%E1%BB%99ng-C%C6%A1-i.578443443.28162601182?extraParams=%7B%22display_model_id%22%3A251682337528%2C%22model_selection_logic%22%3A3%7D&sp_atk=bf4a4438-e3b4-42d7-9307-c7ad3bde0b60&xptdk=bf4a4438-e3b4-42d7-9307-c7ad3bde0b60
- Arduino SoftwareSerial reference: https://docs.arduino.cc/learn/built-in-libraries/software-serial
- Google AI Studio Build mode: https://ai.google.dev/gemini-api/docs/aistudio-build-mode
- Android Bluetooth Classic connection: https://developer.android.com/develop/connectivity/bluetooth/connect-bluetooth-devices

---

## PHỤ LỤC A — LEGACY SKETCH

The exact sketch is stored in `firmware/legacy/legacy_firmware_as_provided.ino` and preserved byte-for-byte. Do not edit that archival file. Use it as the starting reference after it is Verify-tested and wiring is reviewed.
