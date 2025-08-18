# KidTimer API Test Script
# Script test các API endpoints của KidTimer

Write-Host "🧪 KidTimer API Test Script" -ForegroundColor Green
Write-Host "============================" -ForegroundColor Green

$baseUrl = "http://localhost:3000"
$jwtToken = ""

# Function test API
function Test-API {
    param(
        [string]$Method,
        [string]$Endpoint,
        [object]$Body = $null,
        [string]$Description
    )
    
    Write-Host "`n🔍 Testing: $Description" -ForegroundColor Yellow
    Write-Host "   $Method $Endpoint" -ForegroundColor Gray
    
    try {
        $headers = @{
            "Content-Type" = "application/json"
        }
        
        if ($jwtToken) {
            $headers["Authorization"] = "Bearer $jwtToken"
        }
        
        $params = @{
            Uri = "$baseUrl$Endpoint"
            Method = $Method
            Headers = $headers
        }
        
        if ($Body) {
            $params.Body = $Body | ConvertTo-Json -Depth 10
        }
        
        $response = Invoke-RestMethod @params
        
        Write-Host "✅ Success" -ForegroundColor Green
        Write-Host "   Response: $($response | ConvertTo-Json -Depth 3)" -ForegroundColor White
        
        return $response
    }
    catch {
        Write-Host "❌ Error: $($_.Exception.Message)" -ForegroundColor Red
        if ($_.Exception.Response) {
            $statusCode = $_.Exception.Response.StatusCode
            Write-Host "   Status Code: $statusCode" -ForegroundColor Red
        }
        return $null
    }
}

# Test health check
Write-Host "`n📊 Testing Health Check..." -ForegroundColor Cyan
$healthResponse = Test-API -Method "GET" -Endpoint "/api/health" -Description "Health Check"

if (-not $healthResponse) {
    Write-Host "`n❌ Server không khả dụng. Hãy kiểm tra:" -ForegroundColor Red
    Write-Host "   1. Server đã chạy chưa? (npm start)" -ForegroundColor White
    Write-Host "   2. Port 3000 có bị chiếm không?" -ForegroundColor White
    Write-Host "   3. XAMPP đã chạy chưa?" -ForegroundColor White
    exit
}

# Test register
Write-Host "`n📝 Testing User Registration..." -ForegroundColor Cyan
$registerData = @{
    username = "testuser"
    password = "testpass123"
    email = "test@example.com"
    phone = "0987654321"
    maxPin = "1234"
}

$registerResponse = Test-API -Method "POST" -Endpoint "/api/register" -Body $registerData -Description "User Registration"

# Test login
Write-Host "`n🔐 Testing User Login..." -ForegroundColor Cyan
$loginData = @{
    username = "admin"
    password = "admin123"
}

$loginResponse = Test-API -Method "POST" -Endpoint "/api/login" -Body $loginData -Description "User Login"

if ($loginResponse -and $loginResponse.data.token) {
    $jwtToken = $loginResponse.data.token
    Write-Host "✅ JWT Token obtained: $($jwtToken.Substring(0, 20))..." -ForegroundColor Green
} else {
    Write-Host "❌ Không thể lấy JWT token" -ForegroundColor Red
}

# Test authenticated endpoints
if ($jwtToken) {
    Write-Host "`n🔒 Testing Authenticated Endpoints..." -ForegroundColor Cyan
    
    # Test get profile
    Test-API -Method "GET" -Endpoint "/api/user/profile" -Description "Get User Profile"
    
    # Test get schedules
    Test-API -Method "GET" -Endpoint "/api/schedules" -Description "Get User Schedules"
    
    # Test get blocked apps
    Test-API -Method "GET" -Endpoint "/api/blocked-apps" -Description "Get Blocked Apps"
    
    # Test get user settings
    Test-API -Method "GET" -Endpoint "/api/user/settings" -Description "Get User Settings"
    
    # Test create schedule
    $scheduleData = @{
        schedule_name = "Test Schedule"
        start_time_unix = [math]::Floor([DateTimeOffset]::UtcNow.AddHours(1).ToUnixTimeSeconds())
        end_time_unix = [math]::Floor([DateTimeOffset]::UtcNow.AddHours(2).ToUnixTimeSeconds())
        is_active = $true
        description = "Test schedule created via API"
    }
    
    Test-API -Method "POST" -Endpoint "/api/schedules" -Body $scheduleData -Description "Create Schedule"
    
    # Test add blocked app
    $blockedAppData = @{
        app_package_name = "com.test.app"
        app_name = "Test App"
        is_blocked = $true
        block_reason = "Testing API"
    }
    
    Test-API -Method "POST" -Endpoint "/api/blocked-apps" -Body $blockedAppData -Description "Add Blocked App"
    
    # Test update settings
    $settingsData = @{
        daily_limit_hours = 3.5
        weekly_limit_hours = 20.0
        auto_lock_enabled = $true
        lock_duration_minutes = 45
        notification_enabled = $true
    }
    
    Test-API -Method "PUT" -Endpoint "/api/user/settings" -Body $settingsData -Description "Update User Settings"
    
    # Test logout
    Test-API -Method "POST" -Endpoint "/api/logout" -Description "User Logout"
}

Write-Host "`n✨ API Testing hoàn tất!" -ForegroundColor Green
Write-Host "Kiểm tra kết quả ở trên để đảm bảo tất cả endpoints hoạt động bình thường." -ForegroundColor White
