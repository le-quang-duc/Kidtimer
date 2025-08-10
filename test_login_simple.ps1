$body = '{"username":"admin","password":"admin123"}'
$headers = @{"Content-Type"="application/json"}

try {
    $response = Invoke-RestMethod -Uri "http://localhost:3000/api/login" -Method POST -Body $body -Headers $headers
    Write-Host "SUCCESS: $($response | ConvertTo-Json)"
} catch {
    Write-Host "ERROR: $($_.Exception.Message)"
    if ($_.Exception.Response) {
        $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
        $responseBody = $reader.ReadToEnd()
        Write-Host "RESPONSE: $responseBody"
    }
}
