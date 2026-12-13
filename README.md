# SUPER MẠNH – Tháo USB an toàn PS4 (Android)  v1.30

App Android gửi payload tháo ổ USB (nhúng sẵn `app/src/main/res/raw/payload.bin`) tới GoldHEN BinLoader cổng 9090.

## Build APK bằng GitHub
1. Tạo repo mới, đẩy cả thư mục này lên.
2. Vào tab **Actions** → lượt chạy **Build APK** → tải `SuperManh_USB_Eject_APK` ở mục Artifacts.

APK ký bằng debug key, cài trực tiếp được (bật "Cài app không rõ nguồn gốc").

## Dùng
Chạy GoldHEN trên PS4 → mở app → bấm **Tìm PS4** (hoặc nhập IP) → bấm **THÁO Ổ USB** → đợi thông báo trên PS4 rồi rút ổ.

## Đổi payload
Thay file `app/src/main/res/raw/payload.bin` bằng bản .bin mới (build `make bin` trong project SuperManh_USB_Eject) rồi đẩy lên lại.
