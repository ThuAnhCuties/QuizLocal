# Learnsy Studio

App học offline, một người dùng. Không đăng nhập, không server — dữ liệu nằm trong Room (`learnsy.db`).

## Build
1. Mở thư mục này bằng Android Studio (Koala trở lên, JDK 17) → Sync → Run.
2. Vào Cài đặt trong sidebar → "Tạo dữ liệu thử" để thấy Trang chủ / Thống kê có số liệu.

## Cấu trúc
- `data/`      Room (lessons, results), Repository, ProfileStore
- `ui/Shell`   top bar + sidebar + điều hướng
- `ui/home`    Trang chủ     · `ui/stats` Thống kê

## Nhập JSON (Soạn bài → Nhập JSON)
Nhận một bài, mảng bài, hoặc `{ "lessons": [...] }`. Mỗi bài:
```json
{ "title": "Tiếng Anh", "subject": "Tiếng Anh", "timeLimitMin": 0,
  "kind": "normal", "published": true,
  "questions": [ { "type": "multiple", "text": "...", "options": ["a","b","c","d"], "correctIndex": 1 } ] }
```
`type`: multiple (TN), multi_select (NC), true_false (ĐS), fill_blank (ĐT), rewrite (VL). `id` có thì ghi đè bài cùng id.

## Trình soạn bài (Soạn bài → Thêm bài mới / Sửa)
- Tự lưu vào máy ~0,8 giây sau lần sửa cuối; nút xanh = lưu ngay, nút đỏ / "Lưu JSON" = ghi file JSON để nhập lại.
- Loại câu: TN (trắc nghiệm, có công tắc nhiều đáp án), ĐS (đoạn tư liệu + các ý Đ/S), ĐT (điền chỗ trống), VL (viết lại câu).
- Tab **Nhập**: tải file JSON (đọc được nhiều tên field) — ô dán văn bản đang chờ bộ nhận diện (`data/QuickPaste.kt`).
- Room phiên bản 3 (có migration 2→3, không mất dữ liệu).
