# KidTimer XAMPP Setup Script
# Script thiết lập dự án KidTimer trên XAMPP

Write-Host "🚀 KidTimer XAMPP Setup Script" -ForegroundColor Green
Write-Host "=================================" -ForegroundColor Green

# Kiểm tra XAMPP services
Write-Host "`n📊 Kiểm tra XAMPP services..." -ForegroundColor Yellow

$mysqlService = Get-Service -Name "MySQL*" -ErrorAction SilentlyContinue
$apacheService = Get-Service -Name "Apache*" -ErrorAction SilentlyContinue

if ($mysqlService) {
    $mysqlStatus = $mysqlService.Status
    Write-Host "MySQL: $mysqlStatus" -ForegroundColor $(if ($mysqlStatus -eq "Running") { "Green" } else { "Red" })
} else {
    Write-Host "MySQL: Không tìm thấy service" -ForegroundColor Red
}

if ($apacheService) {
    $apacheStatus = $apacheService.Status
    Write-Host "Apache: $apacheStatus" -ForegroundColor $(if ($apacheStatus -eq "Running") { "Green" } else { "Red" })
} else {
    Write-Host "Apache: Không tìm thấy service" -ForegroundColor Red
}

# Hướng dẫn thiết lập
Write-Host "`n📋 Hướng dẫn thiết lập:" -ForegroundColor Cyan
Write-Host "1. Khởi động XAMPP Control Panel" -ForegroundColor White
Write-Host "2. Start Apache và MySQL services" -ForegroundColor White
Write-Host "3. Mở phpMyAdmin: http://localhost/phpmyadmin" -ForegroundColor White
Write-Host "4. Tạo database 'kidtimer_db'" -ForegroundColor White
Write-Host "5. Import file database_schema.sql" -ForegroundColor White

# Kiểm tra file .env
Write-Host "`n🔧 Kiểm tra cấu hình:" -ForegroundColor Yellow
if (Test-Path ".env") {
    Write-Host "✅ File .env đã tồn tại" -ForegroundColor Green
} else {
    Write-Host "❌ File .env chưa tồn tại" -ForegroundColor Red
    Write-Host "   Copy nội dung từ file env_xampp.txt vào file .env" -ForegroundColor Yellow
}

# Kiểm tra dependencies
Write-Host "`n📦 Kiểm tra dependencies:" -ForegroundColor Yellow
if (Test-Path "node_modules") {
    Write-Host "✅ Node modules đã được cài đặt" -ForegroundColor Green
} else {
    Write-Host "❌ Node modules chưa được cài đặt" -ForegroundColor Red
    Write-Host "   Chạy: npm install" -ForegroundColor Yellow
}

# Hướng dẫn chạy server
Write-Host "`n🚀 Hướng dẫn chạy server:" -ForegroundColor Cyan
Write-Host "1. Cài đặt dependencies: npm install" -ForegroundColor White
Write-Host "2. Khởi động server: npm start" -ForegroundColor White
Write-Host "3. Kiểm tra API: http://localhost:3000/api/health" -ForegroundColor White

# Thông tin đăng nhập mặc định
Write-Host "`n👤 Thông tin đăng nhập mặc định:" -ForegroundColor Cyan
Write-Host "Username: admin" -ForegroundColor White
Write-Host "Password: admin123" -ForegroundColor White

# Kiểm tra port
Write-Host "`n🔍 Kiểm tra port 3000:" -ForegroundColor Yellow
$portCheck = Get-NetTCPConnection -LocalPort 3000 -ErrorAction SilentlyContinue
if ($portCheck) {
    Write-Host "❌ Port 3000 đang được sử dụng bởi process: $($portCheck.ProcessId)" -ForegroundColor Red
} else {
    Write-Host "✅ Port 3000 có thể sử dụng" -ForegroundColor Green
}

Write-Host "`n✨ Setup script hoàn tất!" -ForegroundColor Green
Write-Host "Hãy làm theo các bước trên để thiết lập dự án." -ForegroundColor White
