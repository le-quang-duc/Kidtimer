-- KidTimer Database Schema for XAMPP
-- Cơ sở dữ liệu cho ứng dụng KidTimer hoạt động với XAMPP

-- Tạo database nếu chưa có
CREATE DATABASE IF NOT EXISTS kidtimer_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE kidtimer_db;

-- Bảng users - Quản lý người dùng
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    max_pin VARCHAR(6) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at_unix BIGINT NOT NULL,
    last_login_unix BIGINT NOT NULL,
    INDEX idx_username (username),
    INDEX idx_email (email),
    INDEX idx_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Bảng activity_logs - Ghi log hoạt động
CREATE TABLE IF NOT EXISTS activity_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    activity_type ENUM('login', 'logout', 'app_launch', 'app_close', 'screen_time', 'block_app') NOT NULL,
    description TEXT,
    timestamp_unix BIGINT NOT NULL,
    metadata JSON,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_activity (user_id, activity_type),
    INDEX idx_timestamp (timestamp_unix)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Bảng schedules - Lịch trình sử dụng
CREATE TABLE IF NOT EXISTS schedules (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    schedule_name VARCHAR(100) NOT NULL,
    start_time_unix BIGINT NOT NULL,
    end_time_unix BIGINT NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    description TEXT,
    created_at_unix BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_schedule (user_id, is_active),
    INDEX idx_time_range (start_time_unix, end_time_unix),
    CHECK (start_time_unix < end_time_unix)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Bảng user_settings - Cài đặt người dùng
CREATE TABLE IF NOT EXISTS user_settings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    daily_limit_hours DECIMAL(4,2) DEFAULT 2.00,
    weekly_limit_hours DECIMAL(5,2) DEFAULT 14.00,
    auto_lock_enabled BOOLEAN DEFAULT FALSE,
    lock_duration_minutes INT DEFAULT 30,
    notification_enabled BOOLEAN DEFAULT TRUE,
    created_at_unix BIGINT NOT NULL,
    updated_at_unix BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_settings (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Bảng notifications - Thông báo
CREATE TABLE IF NOT EXISTS notifications (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    type ENUM('info', 'warning', 'error', 'success') DEFAULT 'info',
    is_read BOOLEAN DEFAULT FALSE,
    created_at_unix BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_notifications (user_id, is_read),
    INDEX idx_created_at (created_at_unix)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Bảng user_sessions - Phiên đăng nhập
CREATE TABLE IF NOT EXISTS user_sessions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    session_token VARCHAR(500) NOT NULL,
    expires_at DATETIME NOT NULL,
    created_at_unix BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_session_token (session_token),
    INDEX idx_user_sessions (user_id),
    INDEX idx_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Bảng blocked_apps - Ứng dụng bị chặn
CREATE TABLE IF NOT EXISTS blocked_apps (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    app_package_name VARCHAR(200) NOT NULL,
    app_name VARCHAR(200) NOT NULL,
    is_blocked BOOLEAN DEFAULT TRUE,
    block_reason TEXT,
    created_at_unix BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY unique_user_app (user_id, app_package_name),
    INDEX idx_user_blocked (user_id, is_blocked),
    INDEX idx_app_package (app_package_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Bảng app_usage_logs - Log sử dụng ứng dụng
CREATE TABLE IF NOT EXISTS app_usage_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    app_package_name VARCHAR(200) NOT NULL,
    app_name VARCHAR(200) NOT NULL,
    start_time_unix BIGINT NOT NULL,
    end_time_unix BIGINT NOT NULL,
    duration_seconds INT NOT NULL,
    created_at_unix BIGINT NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_app_usage (user_id, app_package_name),
    INDEX idx_time_range_usage (start_time_unix, end_time_unix),
    INDEX idx_duration (duration_seconds)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Thêm dữ liệu mẫu cho admin user
-- Mật khẩu: admin123 (đã được hash)
INSERT INTO users (username, password_hash, email, phone, max_pin, created_at_unix, last_login_unix) VALUES 
('admin', '$2b$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', 'admin@kidtimer.com', '0123456789', '1234', UNIX_TIMESTAMP(), UNIX_TIMESTAMP())
ON DUPLICATE KEY UPDATE last_login_unix = UNIX_TIMESTAMP();

-- Thêm cài đặt mặc định cho admin
INSERT INTO user_settings (user_id, daily_limit_hours, weekly_limit_hours, auto_lock_enabled, lock_duration_minutes, notification_enabled, created_at_unix, updated_at_unix) VALUES 
(1, 2.00, 14.00, TRUE, 30, TRUE, UNIX_TIMESTAMP(), UNIX_TIMESTAMP())
ON DUPLICATE KEY UPDATE updated_at_unix = UNIX_TIMESTAMP();

-- Thêm ứng dụng bị chặn mẫu
INSERT INTO blocked_apps (user_id, app_package_name, app_name, is_blocked, block_reason, created_at_unix) VALUES 
(1, 'com.facebook.katana', 'Facebook', TRUE, 'Mạng xã hội không phù hợp', UNIX_TIMESTAMP()),
(1, 'com.instagram.android', 'Instagram', TRUE, 'Mạng xã hội không phù hợp', UNIX_TIMESTAMP()),
(1, 'com.twitter.android', 'Twitter', TRUE, 'Mạng xã hội không phù hợp', UNIX_TIMESTAMP())
ON DUPLICATE KEY UPDATE created_at_unix = UNIX_TIMESTAMP();

-- Thêm lịch trình mẫu
INSERT INTO schedules (user_id, schedule_name, start_time_unix, end_time_unix, is_active, description, created_at_unix) VALUES 
(1, 'Giờ học buổi sáng', UNIX_TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 7 HOUR)), UNIX_TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 11 HOUR)), TRUE, 'Thời gian học tập buổi sáng', UNIX_TIMESTAMP()),
(1, 'Giờ học buổi chiều', UNIX_TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 14 HOUR)), UNIX_TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 17 HOUR)), TRUE, 'Thời gian học tập buổi chiều', UNIX_TIMESTAMP()),
(1, 'Giờ giải trí tối', UNIX_TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 19 HOUR)), UNIX_TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 21 HOUR)), TRUE, 'Thời gian giải trí có kiểm soát', UNIX_TIMESTAMP())
ON DUPLICATE KEY UPDATE created_at_unix = UNIX_TIMESTAMP();

-- Thêm thông báo mẫu
INSERT INTO notifications (user_id, title, message, type, is_read, created_at_unix) VALUES 
(1, 'Chào mừng đến với KidTimer', 'Chào mừng bạn đến với ứng dụng quản lý thời gian sử dụng thiết bị cho trẻ em!', 'info', FALSE, UNIX_TIMESTAMP()),
(1, 'Thiết lập hoàn tất', 'Hệ thống đã được thiết lập thành công. Bạn có thể bắt đầu sử dụng các tính năng.', 'success', FALSE, UNIX_TIMESTAMP()),
(1, 'Nhắc nhở cài đặt', 'Hãy cập nhật cài đặt thời gian sử dụng phù hợp với nhu cầu của bạn.', 'warning', FALSE, UNIX_TIMESTAMP())
ON DUPLICATE KEY UPDATE created_at_unix = UNIX_TIMESTAMP();

-- Kiểm tra dữ liệu đã được tạo
SELECT 'Users count:' as info, COUNT(*) as count FROM users;
SELECT 'User settings count:' as info, COUNT(*) as count FROM user_settings;
SELECT 'Blocked apps count:' as info, COUNT(*) as count FROM blocked_apps;
SELECT 'Schedules count:' as info, COUNT(*) as count FROM schedules;
SELECT 'Notifications count:' as info, COUNT(*) as count FROM notifications;

-- Hiển thị thông tin admin
SELECT username, email, phone, max_pin, created_at_unix, last_login_unix FROM users WHERE username = 'admin';

-- Hiển thị cài đặt admin
SELECT daily_limit_hours, weekly_limit_hours, auto_lock_enabled, lock_duration_minutes, notification_enabled FROM user_settings WHERE user_id = 1;
