-- KidTimer Database Schema for XAMPP
-- Tạo database cho hệ thống quản lý tài khoản KidTimer
-- Tương thích với MySQL 5.7+ (XAMPP)
-- Sử dụng: Copy toàn bộ nội dung này và chạy trong phpMyAdmin

-- Tạo database
CREATE DATABASE IF NOT EXISTS kidtimer_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE kidtimer_db;

-- Bảng người dùng
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    phone VARCHAR(20) NOT NULL,
    max_pin VARCHAR(6) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE,
    created_at_unix BIGINT NOT NULL,
    last_login_unix BIGINT NOT NULL,
    INDEX idx_username (username),
    INDEX idx_email (email),
    INDEX idx_active (is_active)
);

-- Bảng lịch sử hoạt động
CREATE TABLE activity_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    app_name VARCHAR(100) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    event_description TEXT,
    timestamp_unix BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id),
    INDEX idx_timestamp (timestamp_unix),
    INDEX idx_app_name (app_name)
);

-- Bảng lịch trình
CREATE TABLE schedules (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    schedule_name VARCHAR(100) NOT NULL,
    start_hour INT NOT NULL CHECK (start_hour >= 0 AND start_hour <= 23),
    start_minute INT NOT NULL CHECK (start_minute >= 0 AND start_minute <= 59),
    start_second INT NOT NULL CHECK (start_second >= 0 AND start_second <= 59),
    end_hour INT NOT NULL CHECK (end_hour >= 0 AND end_hour <= 23),
    end_minute INT NOT NULL CHECK (end_minute >= 0 AND end_minute <= 59),
    end_second INT NOT NULL CHECK (end_second >= 0 AND end_second <= 59),
    link TEXT,
    action VARCHAR(50) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id),
    INDEX idx_active (is_active),
    INDEX idx_time_range (start_hour, start_minute, end_hour, end_minute)
);

-- Bảng cài đặt người dùng
CREATE TABLE user_settings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT UNIQUE NOT NULL,
    monitoring_enabled BOOLEAN DEFAULT TRUE,
    camera_detection_enabled BOOLEAN DEFAULT TRUE,
    notification_enabled BOOLEAN DEFAULT TRUE,
    auto_lock_enabled BOOLEAN DEFAULT FALSE,
    lock_duration_minutes INT DEFAULT 30,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Bảng thông báo
CREATE TABLE notifications (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50) NOT NULL, -- 'warning', 'info', 'error', 'success'
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id),
    INDEX idx_read_status (is_read),
    INDEX idx_type (type),
    INDEX idx_created_at (created_at)
);

-- Bảng phiên đăng nhập (sessions)
CREATE TABLE user_sessions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    session_token VARCHAR(255) UNIQUE NOT NULL,
    device_info TEXT,
    ip_address VARCHAR(45),
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_session_token (session_token),
    INDEX idx_expires_at (expires_at),
    INDEX idx_user_id (user_id)
);

-- Bảng ứng dụng bị chặn
CREATE TABLE blocked_apps (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    app_package_name VARCHAR(255) NOT NULL,
    app_name VARCHAR(100) NOT NULL,
    is_blocked BOOLEAN DEFAULT TRUE,
    block_reason TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY unique_user_app (user_id, app_package_name),
    INDEX idx_user_id (user_id),
    INDEX idx_blocked (is_blocked)
);

-- Bảng lịch sử sử dụng ứng dụng
CREATE TABLE app_usage_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    app_package_name VARCHAR(255) NOT NULL,
    app_name VARCHAR(100) NOT NULL,
    start_time_unix BIGINT NOT NULL,
    end_time_unix BIGINT,
    duration_seconds INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_id (user_id),
    INDEX idx_app_package (app_package_name),
    INDEX idx_start_time (start_time_unix),
    INDEX idx_duration (duration_seconds)
);

-- Tạo user admin mặc định (password: admin123)
-- Lưu ý: Mật khẩu này đã được hash bằng bcrypt
INSERT INTO users (username, password_hash, email, phone, max_pin, created_at_unix, last_login_unix)
VALUES (
    'admin', 
    '$2b$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', -- admin123
    'admin@kidtimer.com',
    '0123456789',
    '123456',
    UNIX_TIMESTAMP(),
    UNIX_TIMESTAMP()
);

-- Tạo cài đặt mặc định cho admin
INSERT INTO user_settings (user_id, monitoring_enabled, camera_detection_enabled, notification_enabled)
VALUES (1, TRUE, TRUE, TRUE);

-- Tạo một số ứng dụng mẫu bị chặn
INSERT INTO blocked_apps (user_id, app_package_name, app_name, block_reason)
VALUES 
(1, 'com.facebook.katana', 'Facebook', 'Ứng dụng mạng xã hội'),
(1, 'com.instagram.android', 'Instagram', 'Ứng dụng chia sẻ ảnh'),
(1, 'com.twitter.android', 'Twitter', 'Ứng dụng mạng xã hội');

-- Tạo lịch trình mẫu
INSERT INTO schedules (user_id, schedule_name, start_hour, start_minute, start_second, end_hour, end_minute, end_second, action)
VALUES 
(1, 'Thời gian học tập', 8, 0, 0, 11, 0, 0, 'block'),
(1, 'Thời gian nghỉ trưa', 11, 0, 0, 13, 0, 0, 'allow'),
(1, 'Thời gian học buổi chiều', 13, 0, 0, 17, 0, 0, 'block'),
(1, 'Thời gian giải trí', 17, 0, 0, 19, 0, 0, 'allow'),
(1, 'Thời gian học buổi tối', 19, 0, 0, 21, 0, 0, 'block');

-- Tạo thông báo mẫu
INSERT INTO notifications (user_id, title, message, type)
VALUES 
(1, 'Chào mừng sử dụng KidTimer', 'Hệ thống đã được thiết lập thành công. Bạn có thể bắt đầu sử dụng các tính năng.', 'info'),
(1, 'Nhắc nhở cài đặt', 'Vui lòng cập nhật thông tin cá nhân và thiết lập lịch trình phù hợp.', 'warning');

-- Hiển thị thông tin database
SELECT 'KidTimer Database đã được tạo thành công!' as message;
SELECT COUNT(*) as total_users FROM users;
SELECT COUNT(*) as total_schedules FROM schedules;
SELECT COUNT(*) as total_blocked_apps FROM blocked_apps;
