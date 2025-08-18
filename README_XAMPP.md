# KidTimer - Ứng dụng quản lý thời gian sử dụng thiết bị cho trẻ em

## 🚀 Tổng quan

KidTimer là một ứng dụng Android kết hợp với backend Node.js để giúp phụ huynh quản lý thời gian sử dụng thiết bị của trẻ em một cách hiệu quả và an toàn.

## 📋 Yêu cầu hệ thống

- **Windows 10/11** hoặc **macOS** hoặc **Linux**
- **XAMPP** (Apache + MySQL)
- **Node.js** (version 16.0.0 trở lên)
- **npm** (Node Package Manager)

## 🛠️ Cài đặt XAMPP

### 1. Tải và cài đặt XAMPP
- Tải XAMPP từ: https://www.apachefriends.org/
- Cài đặt với quyền Administrator
- Chọn Apache và MySQL trong quá trình cài đặt

### 2. Khởi động XAMPP
- Mở XAMPP Control Panel
- Start Apache và MySQL services
- Đảm bảo cả hai services đều hiển thị màu xanh

## 🗄️ Thiết lập Database

### 1. Tạo database
- Mở trình duyệt và truy cập: http://localhost/phpmyadmin
- Tạo database mới tên `kidtimer_db`
- Chọn charset: `utf8mb4_unicode_ci`

### 2. Import schema
- Chọn database `kidtimer_db`
- Vào tab SQL
- Copy nội dung từ file `database_schema.sql` và chạy

### 3. Kiểm tra dữ liệu
- Kiểm tra các bảng đã được tạo
- Kiểm tra user admin mặc định: `admin` / `admin123`

## ⚙️ Cấu hình Server

### 1. Tạo file .env
Copy nội dung từ file `env_xampp.txt` vào file `.env` mới:

```bash
# Server Configuration
PORT=3000
JWT_SECRET=kidtimer-super-secret-jwt-key-2024

# Database Configuration for XAMPP
DB_HOST=localhost
DB_USER=root
DB_PASSWORD=
DB_NAME=kidtimer_db
DB_PORT=3306

# Database Connection Pool
DB_CONNECTION_LIMIT=10
DB_QUEUE_LIMIT=0

# Security
NODE_ENV=development

# CORS Configuration
CORS_ORIGIN=http://localhost:3000

# Logging
LOG_LEVEL=info
```

### 2. Cài đặt dependencies
```bash
npm install
```

### 3. Khởi động server
```bash
npm start
```

## 🧪 Kiểm tra hoạt động

### 1. Health Check
```bash
curl http://localhost:3000/api/health
```

### 2. Test API với PowerShell
```powershell
.\test_api.ps1
```

### 3. Test thủ công
- Mở trình duyệt: http://localhost:3000/api/health
- Kiểm tra response có chứa "Server is running" và "database: Connected"

## 📊 Cấu trúc Database

### Bảng chính:
- **users**: Thông tin người dùng
- **user_settings**: Cài đặt người dùng
- **schedules**: Lịch trình sử dụng
- **blocked_apps**: Ứng dụng bị chặn
- **activity_logs**: Log hoạt động
- **notifications**: Thông báo
- **user_sessions**: Phiên đăng nhập
- **app_usage_logs**: Log sử dụng ứng dụng

### Dữ liệu mẫu:
- User admin: `admin` / `admin123`
- Cài đặt mặc định: 2 giờ/ngày, 14 giờ/tuần
- Ứng dụng bị chặn mẫu: Facebook, Instagram, Twitter
- Lịch trình mẫu: Giờ học sáng, chiều, tối

## 🔌 API Endpoints

### Authentication:
- `POST /api/register` - Đăng ký tài khoản
- `POST /api/login` - Đăng nhập
- `POST /api/logout` - Đăng xuất

### User Management:
- `GET /api/user/profile` - Lấy thông tin profile
- `PUT /api/user/profile` - Cập nhật profile
- `PUT /api/user/change-password` - Đổi mật khẩu

### Settings & Configuration:
- `GET /api/user/settings` - Lấy cài đặt
- `PUT /api/user/settings` - Cập nhật cài đặt

### Schedules:
- `GET /api/schedules` - Lấy danh sách lịch trình
- `POST /api/schedules` - Tạo lịch trình mới

### Blocked Apps:
- `GET /api/blocked-apps` - Lấy danh sách ứng dụng bị chặn
- `POST /api/blocked-apps` - Thêm ứng dụng bị chặn

### System:
- `GET /api/health` - Kiểm tra trạng thái server và database

## 🔒 Bảo mật

- **JWT Authentication**: Sử dụng JWT token cho xác thực
- **Password Hashing**: Mật khẩu được hash bằng bcrypt
- **Input Validation**: Kiểm tra và validate tất cả input
- **SQL Injection Protection**: Sử dụng prepared statements
- **CORS Configuration**: Cấu hình CORS để bảo mật

## 🚨 Xử lý lỗi

### Lỗi thường gặp:

1. **Database connection failed**
   - Kiểm tra XAMPP đã chạy chưa
   - Kiểm tra database `kidtimer_db` đã tạo chưa
   - Kiểm tra thông tin kết nối trong file `.env`

2. **Port 3000 already in use**
   - Kiểm tra process nào đang sử dụng port 3000
   - Thay đổi PORT trong file `.env` nếu cần

3. **JWT token invalid**
   - Kiểm tra JWT_SECRET trong file `.env`
   - Đảm bảo token chưa hết hạn

4. **Table doesn't exist**
   - Kiểm tra database schema đã được import chưa
   - Chạy lại file `database_schema.sql`

## 📱 Ứng dụng Android

### Tính năng chính:
- **App Blocker**: Chặn ứng dụng theo lịch trình
- **Screen Time Monitoring**: Theo dõi thời gian sử dụng
- **Schedule Management**: Quản lý lịch trình sử dụng
- **Parental Control**: Kiểm soát của phụ huynh
- **Notifications**: Thông báo và cảnh báo

### Permissions cần thiết:
- Accessibility Service
- Usage Access
- Notification Access
- Camera Access (tùy chọn)

## 🔧 Scripts hỗ trợ

### 1. setup_xampp.ps1
- Kiểm tra trạng thái XAMPP services
- Hướng dẫn thiết lập từng bước
- Kiểm tra cấu hình và dependencies

### 2. test_api.ps1
- Test tất cả API endpoints
- Kiểm tra authentication
- Test CRUD operations

## 📝 Ghi chú

- **Development Mode**: Server chạy ở chế độ development
- **Auto-restart**: Sử dụng nodemon để tự động restart khi có thay đổi
- **Logging**: Log được ghi ra console với emoji để dễ đọc
- **Error Handling**: Xử lý lỗi graceful với thông báo rõ ràng

## 🤝 Đóng góp

1. Fork repository
2. Tạo feature branch
3. Commit changes
4. Push to branch
5. Tạo Pull Request

## 📄 License

Dự án này được phát hành dưới MIT License.

## 📞 Hỗ trợ

Nếu gặp vấn đề, hãy:
1. Kiểm tra logs trong console
2. Chạy script test để debug
3. Kiểm tra cấu hình XAMPP
4. Tạo issue với thông tin chi tiết

---

**Happy Coding! 🎉**
