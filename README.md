# PianoBot

App Android tự đánh đàn (3 hàng × 7 phím DO–XI) theo file MIDI.

## Build APK bằng GitHub (không cần Android Studio)
1. Tạo repo mới, tải toàn bộ file trong thư mục này lên (giữ nguyên thư mục `.github`).
2. Vào tab **Actions** → chạy **Build APK** (tự chạy khi push).
3. Mở lần chạy xong → mục **Artifacts** → tải `PianoBot-APK` → giải nén → cài `app-debug.apk`.

## Dùng
1. Mở app → làm lần lượt bước 1–4.
2. Mở game, mở bàn phím đàn, bấm **Căn phím** trên nút nổi, chạm phím DO hàng trên cùng rồi phím XI hàng dưới cùng.
3. Bấm ▶ để đánh, ■ để dừng.

## Đổi mp3 → MIDI (trên máy tính)
```
pip install basic-pitch
basic-pitch ./out ten_bai.mp3
```
File `.mid` nằm trong thư mục `out`, chép sang điện thoại.
