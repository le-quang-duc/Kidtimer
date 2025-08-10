-- KidTimer Database Schema
-- Tạo database cho hệ thống quản lý tài khoản KidTimer

CREATE DATABASE IF NOT EXISTS kidtimer_db;
USE kidtimer_db;

-- Bảng người dùng
CREATE TABLE users (
    id VARCHAR(36) PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    phone VARCHAR(20) NOT NULL,
    max_pin VARCHAR(6) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_active BOOLEAN DEFAULT TRUE,
    created_at_unix BIGINT NOT NULL,
    last_login_unix BIGINT NOT NULL
);

-- Bảng lịch sử hoạt động (có thể sync từ app)
CREATE TABLE activity_logs (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    app_name VARCHAR(100) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    event_description TEXT,
    timestamp_unix BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Bảng lịch trình (có thể sync từ app)
CREATE TABLE schedules (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    start_hour INT NOT NULL,
    start_minute INT NOT NULL,
    start_second INT NOT NULL,
    end_hour INT NOT NULL,
    end_minute INT NOT NULL,
    end_second INT NOT NULL,
    link TEXT,
    action VARCHAR(50) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Bảng cài đặt người dùng
CREATE TABLE user_settings (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) UNIQUE NOT NULL,
    monitoring_enabled BOOLEAN DEFAULT TRUE,
    camera_detection_enabled BOOLEAN DEFAULT TRUE,
    notification_enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Bảng thông báo
CREATE TABLE notifications (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50) NOT NULL, -- 'warning', 'info', 'error'
    is_read BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Bảng phiên đăng nhập (sessions)
CREATE TABLE user_sessions (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    session_token VARCHAR(255) UNIQUE NOT NULL,
    device_info TEXT,
    ip_address VARCHAR(45),
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Indexes để tối ưu hiệu suất
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_activity_logs_user_id ON activity_logs(user_id);
CREATE INDEX idx_activity_logs_timestamp ON activity_logs(timestamp_unix);
CREATE INDEX idx_schedules_user_id ON schedules(user_id);
CREATE INDEX idx_schedules_active ON schedules(is_active);
CREATE INDEX idx_user_sessions_token ON user_sessions(session_token);
CREATE INDEX idx_user_sessions_expires ON user_sessions(expires_at);

-- Trigger để tự động cập nhật last_login
DELIMITER //
CREATE TRIGGER update_last_login
BEFORE UPDATE ON users
FOR EACH ROW
BEGIN
    IF NEW.last_login_unix != OLD.last_login_unix THEN
        SET NEW.last_login = FROM_UNIXTIME(NEW.last_login_unix);
    END IF;
END//
DELIMITER ;

-- Stored procedure để tạo user mới
DELIMITER //
CREATE PROCEDURE CreateUser(
    IN p_username VARCHAR(50),
    IN p_password_hash VARCHAR(255),
    IN p_email VARCHAR(100),
    IN p_phone VARCHAR(20),
    IN p_max_pin VARCHAR(6)
)
BEGIN
    DECLARE user_id VARCHAR(36);
    DECLARE current_time BIGINT;
    
    SET user_id = UUID();
    SET current_time = UNIX_TIMESTAMP();
    
    INSERT INTO users (id, username, password_hash, email, phone, max_pin, created_at_unix, last_login_unix)
    VALUES (user_id, p_username, p_password_hash, p_email, p_phone, p_max_pin, current_time, current_time);
    
    -- Tạo cài đặt mặc định cho user
    INSERT INTO user_settings (id, user_id)
    VALUES (UUID(), user_id);
    
    SELECT user_id as new_user_id;
END//
DELIMITER ;

-- Stored procedure để xác thực đăng nhập
DELIMITER //
CREATE PROCEDURE AuthenticateUser(
    IN p_username VARCHAR(50),
    IN p_password_hash VARCHAR(255)
)
BEGIN
    DECLARE user_exists INT;
    DECLARE current_time BIGINT;
    
    SET current_time = UNIX_TIMESTAMP();
    
    SELECT COUNT(*) INTO user_exists
    FROM users 
    WHERE username = p_username 
    AND password_hash = p_password_hash 
    AND is_active = TRUE;
    
    IF user_exists > 0 THEN
        -- Cập nhật last_login
        UPDATE users 
        SET last_login_unix = current_time
        WHERE username = p_username;
        
        -- Trả về thông tin user
        SELECT 
            id, username, email, phone, max_pin, 
            created_at_unix, last_login_unix
        FROM users 
        WHERE username = p_username;
    ELSE
        SELECT NULL as id;
    END IF;
END//
DELIMITER ;

-- Tạo user admin mặc định (password: admin123)
INSERT INTO users (id, username, password_hash, email, phone, max_pin, created_at_unix, last_login_unix)
VALUES (
    UUID(), 
    'admin', 
    '$2y$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi', -- admin123
    'admin@kidtimer.com',
    '0123456789',
    '123456',
    UNIX_TIMESTAMP(),
    UNIX_TIMESTAMP()
);
