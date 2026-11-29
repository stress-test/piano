# PianoBot 2.0

App Android tự đánh đàn (3 hàng × 7 phím trắng (21 phím)) theo bài hát.

- Thêm **nhiều bài** cùng lúc: file MIDI hoặc **MP3/M4A/WAV** (tự nhận diện nốt bằng Basic Pitch ngay trên máy).
- Mỗi bài có **cài đặt riêng** (track, số nốt cùng lúc, lọc nốt nhẹ, giãn nhịp, dịch giọng, tốc độ).
- Nút **Tự tối ưu**: chọn bản sắp xếp đầy đủ nhất mà vẫn đánh kịp.
- Bảng điều khiển nổi trong game: bài trước/sau, phát/dừng, tua, tốc độ, căn phím, kéo di chuyển.

## Build APK bằng GitHub
1. Tải toàn bộ file lên repo (giữ thư mục `.github`).
2. Tab **Actions** → **Build APK** → tải artifact `PianoBot-APK`.

## Dùng
1. Mở app: bật Trợ năng, cấp quyền hiện trên ứng dụng khác.
2. ➕ Thêm bài, chọn bài trong danh sách, chỉnh cài đặt nếu cần.
3. Bấm "Hiện bảng điều khiển nổi", mở game, mở bàn phím đàn, bấm **Căn phím** (chạm giữa phím DO hàng trên cùng rồi XI hàng dưới cùng), bấm ▶.

Mô hình nhận diện nốt: Basic Pitch của Spotify (Apache-2.0), xem NOTICE.md.
