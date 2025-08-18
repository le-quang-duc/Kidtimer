const express = require('express');
const mysql = require('mysql2/promise');
const bcrypt = require('bcrypt');
const cors = require('cors');
const jwt = require('jsonwebtoken');
require('dotenv').config();

const app = express();
const PORT = process.env.PORT || 3000;
const JWT_SECRET = process.env.JWT_SECRET || 'kidtimer-super-secret-jwt-key-2024';

// Middleware
app.use(cors());
app.use(express.json());

// Database connection
const dbConfig = {
    host: process.env.DB_HOST || 'localhost',
    user: process.env.DB_USER || 'root',
    password: process.env.DB_PASSWORD || '',
    database: process.env.DB_NAME || 'kidtimer_db',
    port: process.env.DB_PORT || 3306,
    waitForConnections: true,
    connectionLimit: parseInt(process.env.DB_CONNECTION_LIMIT) || 10,
    queueLimit: parseInt(process.env.DB_QUEUE_LIMIT) || 0,
    acquireTimeout: 60000,
    timeout: 60000,
    reconnect: true
};

let pool;

async function connectDatabase() {
    try {
        pool = mysql.createPool(dbConfig);
        const connection = await pool.getConnection();
        console.log('✅ Database connected successfully to XAMPP');
        connection.release();
        return true;
    } catch (error) {
        console.error('❌ Database connection failed:', error.message);
        console.log('🔧 Please check:');
        console.log('   1. XAMPP is running (Apache + MySQL)');
        console.log('   2. Database "kidtimer_db" exists in phpMyAdmin');
        console.log('   3. MySQL credentials in .env file');
        return false;
    }
}

connectDatabase();

// Middleware để xác thực JWT
const authenticateToken = async (req, res, next) => {
    const authHeader = req.headers['authorization'];
    const token = authHeader && authHeader.split(' ')[1];

    if (!token) {
        return res.status(401).json({ success: false, message: 'Access token required' });
    }

    try {
        const decoded = jwt.verify(token, JWT_SECRET);
        req.user = decoded;
        next();
    } catch (error) {
        return res.status(403).json({ success: false, message: 'Invalid token' });
    }
};

// API Routes

// Health check
app.get('/api/health', async (req, res) => {
    try {
        if (!pool) {
            return res.status(503).json({
                success: false,
                message: 'Database not connected',
                timestamp: new Date().toISOString()
            });
        }
        
        res.json({
            success: true,
            message: 'Server is running',
            database: 'Connected',
            timestamp: new Date().toISOString()
        });
    } catch (error) {
        res.status(503).json({
            success: false,
            message: 'Database connection error',
            timestamp: new Date().toISOString()
        });
    }
});

// Đăng ký tài khoản
app.post('/api/register', async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const { username, password, email, phone, maxPin } = req.body;

        // Validation
        if (!username || !password || !email || !phone || !maxPin) {
            return res.status(400).json({
                success: false,
                message: 'Tất cả các trường đều bắt buộc'
            });
        }

        if (password.length < 6) {
            return res.status(400).json({
                success: false,
                message: 'Mật khẩu phải có ít nhất 6 ký tự'
            });
        }

        if (maxPin.length < 4 || maxPin.length > 6 || !/^\d+$/.test(maxPin)) {
            return res.status(400).json({
                success: false,
                message: 'Mã PIN phải có 4-6 số'
            });
        }

        // Kiểm tra username và email đã tồn tại
        const [existingUsers] = await pool.execute(
            'SELECT id FROM users WHERE username = ? OR email = ?',
            [username, email]
        );

        if (existingUsers.length > 0) {
            return res.status(400).json({
                success: false,
                message: 'Tên đăng nhập hoặc email đã tồn tại'
            });
        }

        // Hash password
        const hashedPassword = await bcrypt.hash(password, 10);

        // Tạo user mới
        const [result] = await pool.execute(
            'INSERT INTO users (username, password_hash, email, phone, max_pin, created_at_unix, last_login_unix) VALUES (?, ?, ?, ?, ?, ?, ?)',
            [username, hashedPassword, email, phone, maxPin, Math.floor(Date.now() / 1000), Math.floor(Date.now() / 1000)]
        );

        const userId = result.insertId;

        // Tạo cài đặt mặc định cho user
        await pool.execute(
            'INSERT INTO user_settings (user_id) VALUES (?)',
            [userId]
        );

        res.status(201).json({
            success: true,
            message: 'Đăng ký thành công',
            data: {
                userId: userId
            }
        });

    } catch (error) {
        console.error('Register error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Đăng nhập
app.post('/api/login', async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const { username, password } = req.body;

        if (!username || !password) {
            return res.status(400).json({
                success: false,
                message: 'Tên đăng nhập và mật khẩu là bắt buộc'
            });
        }

        // Tìm user
        const [users] = await pool.execute(
            'SELECT * FROM users WHERE username = ? AND is_active = TRUE',
            [username]
        );

        if (users.length === 0) {
            return res.status(401).json({
                success: false,
                message: 'Tên đăng nhập hoặc mật khẩu không đúng'
            });
        }

        const user = users[0];

        // Kiểm tra password
        const isValidPassword = await bcrypt.compare(password, user.password_hash);
        if (!isValidPassword) {
            return res.status(401).json({
                success: false,
                message: 'Tên đăng nhập hoặc mật khẩu không đúng'
            });
        }

        // Cập nhật last_login
        await pool.execute(
            'UPDATE users SET last_login_unix = ? WHERE id = ?',
            [Math.floor(Date.now() / 1000), user.id]
        );

        // Tạo JWT token
        const token = jwt.sign(
            { userId: user.id, username: user.username },
            JWT_SECRET,
            { expiresIn: '7d' }
        );

        // Lưu session
        await pool.execute(
            'INSERT INTO user_sessions (user_id, session_token, expires_at) VALUES (?, ?, DATE_ADD(NOW(), INTERVAL 7 DAY))',
            [user.id, token]
        );

        res.json({
            success: true,
            message: 'Đăng nhập thành công',
            data: {
                id: user.id,
                username: user.username,
                email: user.email,
                phone: user.phone,
                maxPin: user.max_pin,
                createdAt: user.created_at_unix,
                lastLogin: Math.floor(Date.now() / 1000),
                token: token
            }
        });

    } catch (error) {
        console.error('Login error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Đăng xuất
app.post('/api/logout', authenticateToken, async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const token = req.headers['authorization'].split(' ')[1];
        
        // Xóa session
        await pool.execute(
            'DELETE FROM user_sessions WHERE session_token = ?',
            [token]
        );

        res.json({
            success: true,
            message: 'Đăng xuất thành công'
        });

    } catch (error) {
        console.error('Logout error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Lấy thông tin user
app.get('/api/user/profile', authenticateToken, async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const [users] = await pool.execute(
            'SELECT id, username, email, phone, max_pin, created_at_unix, last_login_unix FROM users WHERE id = ?',
            [req.user.userId]
        );

        if (users.length === 0) {
            return res.status(404).json({
                success: false,
                message: 'Không tìm thấy người dùng'
            });
        }

        res.json({
            success: true,
            data: users[0]
        });

    } catch (error) {
        console.error('Get profile error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Cập nhật thông tin user
app.put('/api/user/profile', authenticateToken, async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const { email, phone, maxPin } = req.body;

        // Validation
        if (maxPin && (maxPin.length < 4 || maxPin.length > 6 || !/^\d+$/.test(maxPin))) {
            return res.status(400).json({
                success: false,
                message: 'Mã PIN phải có 4-6 số'
            });
        }

        // Kiểm tra email đã tồn tại
        if (email) {
            const [existingUsers] = await pool.execute(
                'SELECT id FROM users WHERE email = ? AND id != ?',
                [email, req.user.userId]
            );

            if (existingUsers.length > 0) {
                return res.status(400).json({
                    success: false,
                    message: 'Email đã được sử dụng'
                });
            }
        }

        // Cập nhật thông tin
        const updateFields = [];
        const updateValues = [];

        if (email) {
            updateFields.push('email = ?');
            updateValues.push(email);
        }
        if (phone) {
            updateFields.push('phone = ?');
            updateValues.push(phone);
        }
        if (maxPin) {
            updateFields.push('max_pin = ?');
            updateValues.push(maxPin);
        }

        if (updateFields.length > 0) {
            updateValues.push(req.user.userId);
            await pool.execute(
                `UPDATE users SET ${updateFields.join(', ')} WHERE id = ?`,
                updateValues
            );
        }

        res.json({
            success: true,
            message: 'Cập nhật thành công'
        });

    } catch (error) {
        console.error('Update profile error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Đổi mật khẩu
app.put('/api/user/change-password', authenticateToken, async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const { currentPassword, newPassword } = req.body;

        if (!currentPassword || !newPassword) {
            return res.status(400).json({
                success: false,
                message: 'Mật khẩu hiện tại và mật khẩu mới là bắt buộc'
            });
        }

        if (newPassword.length < 6) {
            return res.status(400).json({
                success: false,
                message: 'Mật khẩu mới phải có ít nhất 6 ký tự'
            });
        }

        // Lấy thông tin user
        const [users] = await pool.execute(
            'SELECT password_hash FROM users WHERE id = ?',
            [req.user.userId]
        );

        if (users.length === 0) {
            return res.status(404).json({
                success: false,
                message: 'Không tìm thấy người dùng'
            });
        }

        // Kiểm tra mật khẩu hiện tại
        const isValidPassword = await bcrypt.compare(currentPassword, users[0].password_hash);
        if (!isValidPassword) {
            return res.status(400).json({
                success: false,
                message: 'Mật khẩu hiện tại không đúng'
            });
        }

        // Hash mật khẩu mới
        const hashedNewPassword = await bcrypt.hash(newPassword, 10);

        // Cập nhật mật khẩu
        await pool.execute(
            'UPDATE users SET password_hash = ? WHERE id = ?',
            [hashedNewPassword, req.user.userId]
        );

        res.json({
            success: true,
            message: 'Đổi mật khẩu thành công'
        });

    } catch (error) {
        console.error('Change password error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Lấy danh sách lịch trình
app.get('/api/schedules', authenticateToken, async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const [schedules] = await pool.execute(
            'SELECT * FROM schedules WHERE user_id = ? ORDER BY start_time_unix ASC',
            [req.user.userId]
        );

        res.json({
            success: true,
            data: schedules
        });

    } catch (error) {
        console.error('Get schedules error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Tạo lịch trình mới
app.post('/api/schedules', authenticateToken, async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const { schedule_name, start_time_unix, end_time_unix, is_active, description } = req.body;

        if (!schedule_name || !start_time_unix || !end_time_unix) {
            return res.status(400).json({
                success: false,
                message: 'Tên lịch trình, thời gian bắt đầu và kết thúc là bắt buộc'
            });
        }

        const [result] = await pool.execute(
            'INSERT INTO schedules (user_id, schedule_name, start_time_unix, end_time_unix, is_active, description, created_at_unix) VALUES (?, ?, ?, ?, ?, ?, ?)',
            [req.user.userId, schedule_name, start_time_unix, end_time_unix, is_active || true, description || '', Math.floor(Date.now() / 1000)]
        );

        res.status(201).json({
            success: true,
            message: 'Tạo lịch trình thành công',
            data: {
                id: result.insertId
            }
        });

    } catch (error) {
        console.error('Create schedule error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Lấy danh sách ứng dụng bị chặn
app.get('/api/blocked-apps', authenticateToken, async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const [blockedApps] = await pool.execute(
            'SELECT * FROM blocked_apps WHERE user_id = ? ORDER BY created_at_unix DESC',
            [req.user.userId]
        );

        res.json({
            success: true,
            data: blockedApps
        });

    } catch (error) {
        console.error('Get blocked apps error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Thêm ứng dụng bị chặn
app.post('/api/blocked-apps', authenticateToken, async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const { app_package_name, app_name, is_blocked, block_reason } = req.body;

        if (!app_package_name || !app_name) {
            return res.status(400).json({
                success: false,
                message: 'Tên package và tên ứng dụng là bắt buộc'
            });
        }

        const [result] = await pool.execute(
            'INSERT INTO blocked_apps (user_id, app_package_name, app_name, is_blocked, block_reason, created_at_unix) VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE app_name = VALUES(app_name), is_blocked = VALUES(is_blocked), block_reason = VALUES(block_reason)',
            [req.user.userId, app_package_name, app_name, is_blocked || true, block_reason || '', Math.floor(Date.now() / 1000)]
        );

        res.status(201).json({
            success: true,
            message: 'Thêm ứng dụng bị chặn thành công',
            data: {
                id: result.insertId || result.insertId
            }
        });

    } catch (error) {
        console.error('Add blocked app error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Lấy cài đặt người dùng
app.get('/api/user/settings', authenticateToken, async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const [settings] = await pool.execute(
            'SELECT * FROM user_settings WHERE user_id = ?',
            [req.user.userId]
        );

        if (settings.length === 0) {
            return res.status(404).json({
                success: false,
                message: 'Không tìm thấy cài đặt người dùng'
            });
        }

        res.json({
            success: true,
            data: settings[0]
        });

    } catch (error) {
        console.error('Get settings error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Cập nhật cài đặt người dùng
app.put('/api/user/settings', authenticateToken, async (req, res) => {
    if (!pool) {
        return res.status(503).json({
            success: false,
            message: 'Database not available'
        });
    }

    try {
        const { daily_limit_hours, weekly_limit_hours, auto_lock_enabled, lock_duration_minutes, notification_enabled } = req.body;

        const updateFields = [];
        const updateValues = [];

        if (daily_limit_hours !== undefined) {
            updateFields.push('daily_limit_hours = ?');
            updateValues.push(daily_limit_hours);
        }
        if (weekly_limit_hours !== undefined) {
            updateFields.push('weekly_limit_hours = ?');
            updateValues.push(weekly_limit_hours);
        }
        if (auto_lock_enabled !== undefined) {
            updateFields.push('auto_lock_enabled = ?');
            updateValues.push(auto_lock_enabled);
        }
        if (lock_duration_minutes !== undefined) {
            updateFields.push('lock_duration_minutes = ?');
            updateValues.push(lock_duration_minutes);
        }
        if (notification_enabled !== undefined) {
            updateFields.push('notification_enabled = ?');
            updateValues.push(notification_enabled);
        }

        if (updateFields.length > 0) {
            updateValues.push(req.user.userId);
            await pool.execute(
                `UPDATE user_settings SET ${updateFields.join(', ')} WHERE user_id = ?`,
                updateValues
            );
        }

        res.json({
            success: true,
            message: 'Cập nhật cài đặt thành công'
        });

    } catch (error) {
        console.error('Update settings error:', error);
        res.status(500).json({
            success: false,
            message: 'Lỗi server'
        });
    }
});

// Error handling middleware
app.use((error, req, res, next) => {
    console.error('Unhandled error:', error);
    res.status(500).json({
        success: false,
        message: 'Lỗi server nội bộ'
    });
});

// 404 handler
app.use('*', (req, res) => {
    res.status(404).json({
        success: false,
        message: 'API endpoint không tồn tại'
    });
});

// Start server
app.listen(PORT, () => {
    console.log(`🚀 KidTimer API Server running on port ${PORT}`);
    console.log(`📊 Health check: http://localhost:${PORT}/api/health`);
    console.log(`💾 Database: ${dbConfig.host}:${dbConfig.port}/${dbConfig.database}`);
    console.log(`👤 Default admin: admin / admin123`);
});

module.exports = app;
