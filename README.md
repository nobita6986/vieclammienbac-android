# Việc làm Miền Bắc — Android (NLĐ)

Ứng dụng Android chính thức dành cho Người lao động (NLĐ) của **Sàn Việc Làm Miền Bắc** — **CÔNG TY TNHH HRP VIỆT NAM**.

- **Application ID / Namespace**: `vn.com.vieclammienbac.app`
- **Cổng việc làm công khai**: `https://vieclammienbac.com.vn`
- **Phiên bản khởi tạo**: `1.0.1.30112026` (`versionCode = 1`)

## Tính năng v1.0

1. **Việc làm**: Duyệt danh sách việc làm công khai 2D từ `https://vieclammienbac.com.vn`, tìm kiếm, lọc (tỉnh, KCN, ngành nghề, ca làm, giới tính, hỗ trợ ứng lương), xem chi tiết tin & tin liên quan, và **Ứng tuyển nhanh** (chỉ Họ tên + SĐT, chống trùng đơn bằng `Idempotency-Key`).
2. **Giới thiệu**: Thông tin **HRP Việt Nam – Kết nối doanh nghiệp và người lao động**, **Sàn Việc Làm Miền Bắc** và 5 nhóm dịch vụ cung ứng nhân lực.
3. **Liên hệ**: Thông tin pháp lý CÔNG TY TNHH HRP VIỆT NAM (`MST: 2500754513`), hotline bấm gọi trực tiếp, email, website và định vị Google Maps.
4. **Tài khoản**: Khung tài khoản NLĐ đơn giản (1 bước, không bộ chọn vai trò nội bộ) — hiển thị lộ trình tiện ích NLĐ ở v1.0 (`WORKER_LOGIN_ENABLED=false`) và sẵn sàng mở rộng cho Đợt 2 (`WorkerAuthenticatedTab`, `WorkerSessionRepository`).

## Kiểm thử & Build

```bash
# Kiểm tra manifest shard CI (0 orphan, 0 duplicate)
java scripts/CiTestShards.java --verify

# Chạy toàn bộ unit test & Robolectric UI test
./gradlew :app:testDebugUnitTest

# Build APK Debug
./gradlew :app:assembleDebug
```
