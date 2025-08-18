# Hướng dẫn cài đặt Database KidTimer trên XAMPP

## Yêu cầu hệ thống
- XAMPP (phiên bản 7.4+ hoặc 8.0+)
- MySQL 5.7+ hoặc 8.0+
- Node.js 14.0+

## Bước 1: Khởi động XAMPP
1. Mở XAMPP Control Panel
2. Khởi động Apache và MySQL
3. Đảm bảo MySQL đang chạy trên port 3306

## Bước 2: Tạo Database
### Cách 1: Sử dụng phpMyAdmin (Khuyến nghị)
1. Mở trình duyệt và truy cập: `http://localhost/phpmyadmin`
2. Đăng nhập với username: `root`, password: `` (để trống)
3. Chọn tab "SQL"
4. Copy toàn bộ nội dung file `setup_database.sql`
5. Paste vào ô SQL và nhấn "Go"

### Cách 2: Sử dụng MySQL Console
1. Mở Command Prompt/Terminal
2. Di chuyển đến thư mục XAMPP: `cd C:\xampp\mysql\bin`
3. Chạy lệnh: `mysql -u root -p`
4. Nhập password (để trống nếu không có)
5. Copy và paste nội dung file `setup_database.sql`

## Bước 3: Cấu hình Server
1. Copy file `env.example` thành `.env`
2. Cập nhật thông tin database trong file `.env`:
   ```
   DB_HOST=localhost
   DB_USER=root
   DB_PASSWORD=
   DB_NAME=kidtimer_db
   DB_PORT=3306
   ```

## Bước 4: Cài đặt Dependencies
```bash
npm install
```

## Bước 5: Khởi động Server
```bash
npm start
```

## Bước 6: Kiểm tra
1. Server sẽ chạy trên: `http://localhost:3000`
2. Health check: `http://localhost:3000/api/health`
3. Kiểm tra database trong phpMyAdmin

## Cấu trúc Database

### Bảng `users`
- Lưu thông tin người dùng
- Username và email phải unique
- Password được hash bằng bcrypt

### Bảng `user_settings`
- Cài đặt cá nhân của từng user
- Tự động tạo khi đăng ký user mới

### Bảng `activity_logs`
- Lưu lịch sử hoạt động của user
- Có thể sync từ app Android

### Bảng `schedules`
- Lịch trình và quy tắc
- Có thể sync từ app Android

### Bảng `notifications`
- Thông báo hệ thống
- Hỗ trợ nhiều loại: warning, info, error

### Bảng `user_sessions`
- Quản lý phiên đăng nhập
- Tự động xóa khi hết hạn

## Tài khoản mặc định
- **Username**: `admin`
- **Password**: `admin123`
- **Email**: `admin@kidtimer.com`

## Xử lý lỗi thường gặp

### Lỗi kết nối database
- Kiểm tra MySQL đã khởi động chưa
- Kiểm tra thông tin kết nối trong file `.env`
- Kiểm tra port 3306 có bị block không

### Lỗi "Access denied"
- Đảm bảo user `root` có quyền truy cập
- Kiểm tra password trong file `.env`

### Lỗi "Database doesn't exist"
- Chạy lại file `setup_database.sql`
- Kiểm tra tên database trong file `.env`

## Backup và Restore
### Backup
```bash
mysqldump -u root -p kidtimer_db > backup.sql
```

### Restore
```bash
mysql -u root -p kidtimer_db < backup.sql
```

## Liên hệ hỗ trợ
Nếu gặp vấn đề, vui lòng kiểm tra:
1. Log của MySQL trong XAMPP
2. Log của Node.js server
3. Đảm bảo tất cả services đã khởi động

