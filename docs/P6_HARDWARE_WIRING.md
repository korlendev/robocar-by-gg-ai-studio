# ROBOCAR P6 — sơ đồ đấu dây HC-SR04 và còi active 3 chân

Tài liệu này bám theo pin map của firmware P6 hiện tại trên Arduino UNO. Còi của người dùng có ba chân ghi **5V, GND, I/O**; theo triệu chứng thực tế đang được cấu hình active-LOW: I/O LOW = còi bật, I/O HIGH = còi tắt.

## 1. HC-SR04

| Chân trên HC-SR04 | Nối tới | Ghi chú |
|---|---|---|
| VCC | Arduino UNO 5V | Nguồn 5V ổn định |
| TRIG | Arduino D12 | Xung kích đo |
| ECHO | Arduino D2 | Tín hiệu phản hồi |
| GND | GND chung | Có thể lấy GND ở UNO hoặc cọc GND L298N nếu hai bo đã nối chung mass |

UNO là logic 5V, phù hợp với HC-SR04 loại 5V thông dụng. Không dùng cách nối ECHO trực tiếp này cho board chỉ chịu logic 3.3V.

## 2. Còi active module 3 chân — 5V / GND / I/O

| Chân trên module còi | Nối tới | Ghi chú |
|---|---|---|
| 5V | Arduino UNO 5V | Chỉ dùng khi nhãn/tài liệu module xác nhận nguồn 5V |
| GND | GND chung | GND UNO hoặc GND L298N đều được nếu đã thông mass với nhau |
| I/O | Arduino D11 | Tín hiệu điều khiển còi |

Firmware hiện tại đặt `ROBOCAR_ACTIVE_BUZZER_MODULE_ENABLED 1` và `ROBOCAR_ACTIVE_BUZZER_ACTIVE_LEVEL LOW`: D11 LOW = bật còi, D11 HIGH = tắt còi. Cực tính active-LOW được chọn vì triệu chứng người dùng báo cáo cho thấy D11 HIGH làm còi im và LOW làm còi kêu. App gửi lệnh bật 220 ms rồi lệnh tắt. Cảnh báo khoảng cách theo nhịp chỉ phát khi chế độ tự động an toàn vật cản được bật.

**Lưu ý về chân I/O:** cách nối trên dành cho module active có mạch dao động/driver tích hợp và đầu I/O nhận logic 5V. Cấu hình hiện tại là active-LOW: D11 được giữ HIGH khi tắt và kéo LOW khi bật. Không nối I/O cố định vào 5V hoặc GND; I/O phải đi về D11. Nếu còi vẫn phát tiếng trong giai đoạn reset/bootloader trước khi chương trình chạy, hãy nhờ người có kinh nghiệm kiểm tra xem module có cần điện trở kéo lên 10kΩ từ I/O lên 5V để giữ trạng thái tắt lúc D11 còn high-impedance hay không.

## 3. Lấy 5V ở Arduino hay L298N? GND có thể lấy ở đâu?

### GND

GND là mass tham chiếu chung. Nếu Arduino UNO và L298N đã có dây GND nối với nhau, có thể lấy GND cho HC-SR04/còi ở cọc GND của UNO **hoặc** cọc GND của L298N. Chọn điểm thuận tiện, nhưng phải chắc chắn chúng thực sự nối chung. Nếu hai bo chưa nối GND, cần nối GND chung trước khi tín hiệu I/O/Trig/Echo hoạt động ổn định.

### 5V

**Khuyến nghị cho cách đấu này: lấy 5V từ chân 5V của Arduino UNO** (khi UNO đang được cấp bởi USB hoặc nguồn đầu vào được điều chỉnh đúng), hoặc từ một bộ nguồn 5V ổn áp riêng đủ dòng; tất cả GND vẫn phải nối chung.

**Không mặc định cọc +5V trên L298N luôn là đầu ra.** Trên nhiều module L298N phổ biến:
- Jumper `5V-EN`/regulator đang cắm: bộ ổn áp trên module hoạt động và cọc +5V thường là **đầu ra** của regulator.
- Jumper này tháo: regulator bị ngắt và cọc +5V thường trở thành **đầu vào 5V logic** cho L298N.
- Cách bố trí/định tuyến có thể khác theo phiên bản bo; phải đọc chữ in trên đúng bo của mày.

Không nối song song cọc +5V đầu ra của L298N với chân 5V đang được cấp từ USB/regulator của Arduino — hai nguồn 5V có thể đẩy ngược vào nhau. Vì chưa xác nhận phiên bản L298N và trạng thái jumper của bo mày, **đừng lấy 5V từ L298N trong sơ đồ này**. Dùng UNO 5V là cách đơn giản hơn.

Không cấp nguồn motor từ chân 5V Arduino. Không thay đổi dây nguồn động cơ hoặc cọc motor chỉ dựa trên sơ đồ tín hiệu này.

## 4. Các chân tín hiệu khác theo firmware hiện tại

| Arduino UNO | Kết nối trên phần cứng | Chức năng |
|---|---|---|
| D3 | HC-05 RXD | Arduino SoftwareSerial TX |
| D4 | HC-05 TXD | Arduino SoftwareSerial RX |
| D5 | L298N ENA | PWM tốc độ Motor A |
| D6 | L298N IN1 | Chiều Motor A |
| D7 | L298N IN2 | Chiều Motor A |
| D8 | L298N IN3 | Chiều Motor B |
| D9 | L298N IN4 | Chiều Motor B |
| D10 | L298N ENB | PWM tốc độ Motor B |
| D11 | Còi I/O | Tín hiệu còi active |
| D12 | HC-SR04 TRIG | Kích đo |
| D2 | HC-SR04 ECHO | Phản hồi đo |
| A0 | Điểm lấy mẫu bộ chia áp pin hiện có | Đo điện áp pin |

Vì firmware dùng D5 và D10 cho PWM ENA/ENB, hai jumper ENA/ENB trên module L298N phải ở cấu hình cho phép Arduino điều khiển chân EN (thường là tháo jumper ENA và ENB). Chỉ kiểm tra/thay jumper khi đã ngắt toàn bộ nguồn.

Với HC-05, D4 là RX của Arduino nên nối tới TXD của HC-05; D3 là TX của Arduino nên nối tới RXD của HC-05. Kiểm tra loại breakout HC-05 và mức logic đầu RXD theo tài liệu module; không mặc định mọi bo HC-05 có cùng mạch chia áp.

A0 phải giữ đúng điểm lấy mẫu của bộ chia áp hiện có trong firmware (4.95 kΩ / 4.97 kΩ). Không nối pin A0 trực tiếp vào pack pin.

## 5. Trình tự kiểm tra an toàn

1. Tắt và tháo USB cùng nguồn động cơ trước khi cắm/rút dây.
2. Đọc đúng nhãn 5V, GND, I/O trên module còi; không dựa vào thứ tự chân theo hình dáng.
3. Nối dây tín hiệu D11, D12, D2 và nguồn 5V/GND theo bảng. Kiểm tra không chập 5V-GND.
4. Nhờ người lớn có kinh nghiệm kiểm tra nguồn và dây trước khi cấp điện.
5. Khi thử còi/cảm biến, đặt xe đứng yên, bánh xe không chạm mặt đất và giữ cách dừng khẩn cấp sẵn sàng.
6. Nếu khoảng cách hiện `-- cm` hoặc `ĐANG ĐO`, coi như cảm biến chưa có số đo hợp lệ; không coi đó là đường phía trước đang trống.

## 6. Giới hạn xác minh

GitHub Actions biên dịch app Android và firmware Arduino UNO; CI không thể xác nhận trạng thái jumper L298N, điện áp thực tế, cực tính I/O, dòng tiêu thụ của module còi, chất lượng echo HC-SR04 hoặc hoạt động thực tế trên xe. Các mục này cần đối chiếu đúng phần cứng và kiểm tra có giám sát.
