package com.example.kidtimer

import android.os.Bundle
import androidx.core.content.ContextCompat
import org.json.JSONException
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.kidtimer.ui.theme.KidTimerTheme
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.remember
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.platform.LocalContext
import java.util.Calendar
import com.example.kidtimer.CameraPreview
import android.app.usage.UsageStatsManager
import android.app.usage.UsageEvents
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.example.kidtimer.sendParentWarningNotification
import com.example.kidtimer.resetPermissionRequests
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.shouldShowRationale
import androidx.compose.animation.AnimatedVisibility
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import android.provider.Settings
import android.net.Uri
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import java.io.OutputStreamWriter
import java.net.HttpURLConnection

data class User(
    val id: String,
    val username: String,
    val email: String,
    val phone: String,
    val maxPin: String,
    val createdAt: Long,
    val lastLogin: Long
)

data class LoginRequest(
    val username: String,
    val password: String
)

data class RegisterRequest(
    val username: String,
    val password: String,
    val email: String,
    val phone: String,
    val maxPin: String
)

data class ApiResponse(
    val success: Boolean,
    val message: String,
    val data: Any? = null
)

data class ScheduleItem(
    val startHour: Int,
    val startMinute: Int,
    val startSecond: Int,
    val endHour: Int,
    val endMinute: Int,
    val endSecond: Int,
    val link: String,
    val action: String
)

fun loadSchedules(context: Context): MutableList<ScheduleItem> {
    val prefs = context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)
    val json = prefs.getString("schedules", "[]") ?: "[]"
    val arr = JSONArray(json)
    val list = mutableListOf<ScheduleItem>()
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(
            ScheduleItem(
                o.getInt("startHour"),
                o.getInt("startMinute"),
                o.optInt("startSecond", 0),
                o.getInt("endHour"),
                o.getInt("endMinute"),
                o.optInt("endSecond", 0),
                o.getString("link"),
                o.getString("action")
            )
        )
    }
    return list
}

fun saveSchedules(context: Context, schedules: List<ScheduleItem>) {
    val prefs = context.getSharedPreferences("schedule_prefs", Context.MODE_PRIVATE)
    val arr = JSONArray()
    for (s in schedules) {
        val o = JSONObject()
        o.put("startHour", s.startHour)
        o.put("startMinute", s.startMinute)
        o.put("startSecond", s.startSecond)
        o.put("endHour", s.endHour)
        o.put("endMinute", s.endMinute)
        o.put("endSecond", s.endSecond)
        o.put("link", s.link)
        o.put("action", s.action)
        arr.put(o)
    }
    prefs.edit().putString("schedules", arr.toString()).apply()
}

data class AppHistoryItem(val app: String, val event: String, val timestamp: Long)

fun addAppHistory(context: Context, app: String, event: String, timestamp: Long) {
    val prefs = context.getSharedPreferences("history_prefs", Context.MODE_PRIVATE)
    val json = prefs.getString("history", "[]") ?: "[]"
    val arr = JSONArray(json)
    val o = JSONObject()
    o.put("app", app)
    o.put("event", event)
    o.put("timestamp", timestamp)
    arr.put(o)
    prefs.edit().putString("history", arr.toString()).apply()
}

fun loadAppHistory(context: Context): List<AppHistoryItem> {
    val prefs = context.getSharedPreferences("history_prefs", Context.MODE_PRIVATE)
    val json = prefs.getString("history", "[]") ?: "[]"
    val arr = JSONArray(json)
    val list = mutableListOf<AppHistoryItem>()
    for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(AppHistoryItem(o.getString("app"), o.getString("event"), o.getLong("timestamp")))
    }
    return list
}

fun getPin(context: Context): String? {
    val prefs = context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE)
    return prefs.getString("parent_pin", null)
}

fun setPin(context: Context, pin: String) {
    val prefs = context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE)
    prefs.edit().putString("parent_pin", pin).apply()
}

fun isPinVerifiedInSession(context: Context): Boolean {
    val prefs = context.getSharedPreferences("session_prefs", Context.MODE_PRIVATE)
    return prefs.getBoolean("pin_verified", false)
}

fun setPinVerifiedInSession(context: Context, verified: Boolean) {
    val prefs = context.getSharedPreferences("session_prefs", Context.MODE_PRIVATE)
    prefs.edit().putBoolean("pin_verified", verified).apply()
}

fun clearPinSession(context: Context) {
    val prefs = context.getSharedPreferences("session_prefs", Context.MODE_PRIVATE)
    prefs.edit().clear().apply()
}

// API Configuration
const val BASE_URL = "http://10.0.2.2/api_kidtimer/api_kidtimer.php"
const val API_TIMEOUT = 10000

// API Functions
suspend fun loginUser(username: String, password: String): ApiResponse {
    return withContext(Dispatchers.IO) {
        try {
            val url = URL("$BASE_URL?action=login")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            connection.doOutput = true
            connection.connectTimeout = API_TIMEOUT
            connection.readTimeout = API_TIMEOUT

            val requestBody = JSONObject().apply {
                put("username", username)
                put("password", password)
            }.toString()

            OutputStreamWriter(connection.outputStream).use { it.write(requestBody) }

            val responseCode = connection.responseCode
            val response = if (responseCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                connection.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
            }

            Log.d("API_LOGIN", "HTTP $responseCode\n$response")

            return@withContext try {
                val jsonResponse = JSONObject(response)
                ApiResponse(
                    success = jsonResponse.optBoolean("success", false),
                    message = jsonResponse.optString("message", "Unknown error"),
                    data = jsonResponse.opt("data")
                )
            } catch (e: JSONException) {
                ApiResponse(false, "Server returned non-JSON: $response")
            }
        } catch (e: Exception) {
            ApiResponse(false, "Network error: ${e.message}")
        }
    }
}

suspend fun registerUser(username: String, password: String, email: String, phone: String, maxPin: String): ApiResponse {
    return withContext(Dispatchers.IO) {
        try {
            val url = URL("$BASE_URL?action=register")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            connection.doOutput = true
            connection.connectTimeout = API_TIMEOUT
            connection.readTimeout = API_TIMEOUT

            val requestBody = JSONObject().apply {
                put("username", username)
                put("password", password)
                put("email", email)
                put("phone", phone)
                put("maxPin", maxPin)
            }.toString()

            OutputStreamWriter(connection.outputStream).use { it.write(requestBody) }

            val responseCode = connection.responseCode
            val response = if (responseCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                connection.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
            }

            Log.d("API_REGISTER", "HTTP $responseCode\n$response")

            return@withContext try {
                val jsonResponse = JSONObject(response)
                ApiResponse(
                    success = jsonResponse.optBoolean("success", false),
                    message = jsonResponse.optString("message", "Unknown error"),
                    data = jsonResponse.opt("data")
                )
            } catch (e: JSONException) {
                ApiResponse(false, "Server returned non-JSON: $response")
            }
        } catch (e: Exception) {
            ApiResponse(false, "Network error: ${e.message}")
        }
    }
}

// Local storage for user session
fun saveUserSession(context: Context, user: User) {
    val prefs = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    prefs.edit().apply {
        putString("user_id", user.id)
        putString("username", user.username)
        putString("email", user.email)
        putString("phone", user.phone)
        putString("max_pin", user.maxPin)
        putLong("created_at", user.createdAt)
        putLong("last_login", user.lastLogin)
        putBoolean("is_logged_in", true)
    }.apply()
}

fun getUserSession(context: Context): User? {
    val prefs = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    if (!prefs.getBoolean("is_logged_in", false)) return null
    
    return User(
        id = prefs.getString("user_id", "") ?: "",
        username = prefs.getString("username", "") ?: "",
        email = prefs.getString("email", "") ?: "",
        phone = prefs.getString("phone", "") ?: "",
        maxPin = prefs.getString("max_pin", "") ?: "",
        createdAt = prefs.getLong("created_at", 0),
        lastLogin = prefs.getLong("last_login", 0)
    )
}

fun clearUserSession(context: Context) {
    val prefs = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    prefs.edit().clear().apply()
}

@Composable
fun PinDialog(onSuccess: () -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val savedPin = getPin(context)
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Nhập mã PIN phụ huynh") },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Mã PIN") },
                    singleLine = true
                )
                if (error) Text("Sai mã PIN!", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (savedPin == null || input == savedPin) {
                    error = false
                    setPinVerifiedInSession(context, true)
                    onSuccess()
                } else {
                    error = true
                }
            }) { Text("Xác nhận") }
        },
        dismissButton = {
            Button(onClick = onCancel) { Text("Hủy") }
        }
    )
}

@Composable
fun SetPinDialog(onSet: () -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Đặt/đổi mã PIN phụ huynh") },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Mã PIN mới") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = { Text("Nhập lại mã PIN") },
                    singleLine = true
                )
                if (error) Text("Mã PIN không khớp!", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (input.isNotBlank() && input == confirm) {
                    setPin(context, input)
                    addAppHistory(context, "Settings", "Đặt/đổi mã PIN", System.currentTimeMillis())
                    error = false
                    onSet()
                } else {
                    error = true
                }
            }) { Text("Lưu") }
        },
        dismissButton = {
            Button(onClick = onCancel) { Text("Hủy") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentSettingsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE)
    var monitoringEnabled by remember { mutableStateOf(prefs.getBoolean("monitoringEnabled", true)) }
    var cameraDetectionEnabled by remember { mutableStateOf(prefs.getBoolean("cameraDetectionEnabled", true)) }
    var showPinDialog by remember { mutableStateOf(getPin(context) != null && !isPinVerifiedInSession(context)) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var shouldOpenSetPinAfterVerify by remember { mutableStateOf(false) }
    
    if (showPinDialog) {
        PinDialog(onSuccess = { 
            showPinDialog = false 
            if (shouldOpenSetPinAfterVerify) {
                showSetPinDialog = true
                shouldOpenSetPinAfterVerify = false
            }
        }, onCancel = { navController.popBackStack() })
        return
    }
    if (showSetPinDialog) {
        SetPinDialog(
            onSet = {
                showSetPinDialog = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Đã đặt mã PIN thành công!")
                }
            },
            onCancel = { showSetPinDialog = false }
        )
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cài đặt phụ huynh") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Bật giám sát", modifier = Modifier.weight(1f))
                        Switch(
                            checked = monitoringEnabled,
                            onCheckedChange = {
                                monitoringEnabled = it
                                prefs.edit().putBoolean("monitoringEnabled", it).apply()
                                addAppHistory(context, "Settings", "Thay đổi giám sát: ${if (it) "Bật" else "Tắt"}", System.currentTimeMillis())
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Nhận diện camera", modifier = Modifier.weight(1f))
                        Switch(
                            checked = cameraDetectionEnabled,
                            onCheckedChange = {
                                cameraDetectionEnabled = it
                                prefs.edit().putBoolean("cameraDetectionEnabled", it).apply()
                                addAppHistory(context, "Settings", "Thay đổi nhận diện camera: ${if (it) "Bật" else "Tắt"}", System.currentTimeMillis())
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = { navController.navigate("schedule") }) {
                Text("Sửa thời gian biểu")
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { 
                // Nếu đã có PIN thì yêu cầu nhập PIN cũ trước
                if (getPin(context) != null && !isPinVerifiedInSession(context)) {
                    shouldOpenSetPinAfterVerify = true
                    showPinDialog = true
                } else {
                    showSetPinDialog = true
                }
            }) {
                Text("Đặt/đổi mã PIN")
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { 
                resetPermissionRequests(context)
                addAppHistory(context, "Settings", "Reset quyền ứng dụng", System.currentTimeMillis())
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Đã reset trạng thái quyền. Khởi động lại ứng dụng để yêu cầu quyền lại.")
                }
            }) {
                Text("Reset quyền ứng dụng")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(navController: NavHostController) {
    val context = LocalContext.current
    var history by remember { mutableStateOf(loadAppHistory(context).reversed()) }
    val snackbarHostState = remember { SnackbarHostState() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lịch sử sử dụng thiết bị") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (history.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Chưa có dữ liệu lịch sử.")
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(history) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(
                                    text = when {
                                        item.app == "KidTimer" -> "KidTimer"
                                        item.app == "Settings" -> "Cài đặt"
                                        item.app == "Schedule" -> "Lịch trình"
                                        item.app == "Unknown" -> "Không xác định"
                                        else -> "Ứng dụng khác"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = when {
                                        item.event.contains("Cảnh báo") -> MaterialTheme.colorScheme.error
                                        item.event.contains("Khởi động") -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text("Sự kiện: ${item.event}", style = MaterialTheme.typography.bodyMedium)
                                Text("Thời gian: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(java.util.Date(item.timestamp))}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Clear PIN session when app starts
        clearPinSession(this)
        setContent {
            KidTimerTheme {
                val navController = rememberNavController()
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = if (getUserSession(this) != null) "home" else "login"
                    ) {
                        composable("login") { LoginScreen(navController) }
                        composable("home") { HomeScreen(navController) }
                        composable("schedule") { ScheduleScreen(navController) }
                        composable("camera_monitor") { CameraMonitorScreen(navController) }
                        composable("settings") { ParentSettingsScreen(navController) }
                        composable("history") { HistoryScreen(navController) }
                    }
                }
            }
        }
    }
}


@Composable
fun LoginScreen(navController: NavHostController) {
    var showRegister by remember { mutableStateOf(false) }
    
    if (showRegister) {
        RegisterScreen(navController) { showRegister = false }
    } else {
        LoginForm(navController) { showRegister = true }
    }
}

@Composable
fun LoginForm(navController: NavHostController, onShowRegister: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text("KidTimer", style = MaterialTheme.typography.headlineLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Đăng nhập", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(32.dp))
            
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Tên đăng nhập") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Mật khẩu") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
            
            Button(
                onClick = {
                    if (username.isBlank() || password.isBlank()) {
                        error = "Vui lòng nhập đầy đủ thông tin"
                        return@Button
                    }
                    
                    coroutineScope.launch {
                        isLoading = true
                        error = ""
                        
                        val response = loginUser(username, password)
                        if (response.success) {
                            // Parse user data and save session
                            val userData = response.data as? JSONObject
                            if (userData != null) {
                                val user = User(
                                    id = userData.getString("id"),
                                    username = userData.getString("username"),
                                    email = userData.getString("email"),
                                    phone = userData.getString("phone"),
                                    maxPin = userData.getString("maxPin"),
                                    createdAt = userData.getLong("createdAt"),
                                    lastLogin = userData.getLong("lastLogin")
                                )
                                saveUserSession(context, user)
                                addAppHistory(context, "Auth", "Đăng nhập thành công: ${user.username}", System.currentTimeMillis())
                                val serviceIntent = Intent(context, ScheduleService::class.java)
                                ContextCompat.startForegroundService(context, serviceIntent)
                                navController.navigate("home") {
                        popUpTo("login") { inclusive = true }
                                }
                    }
                } else {
                            error = response.message
                        }
                        isLoading = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                Text("Đăng nhập")
            }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            TextButton(onClick = onShowRegister) {
                Text("Chưa có tài khoản? Đăng ký ngay")
            }
            
            if (error.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun RegisterScreen(navController: NavHostController, onBackToLogin: () -> Unit) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var maxPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text("KidTimer", style = MaterialTheme.typography.headlineLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Đăng ký tài khoản", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(24.dp))
            
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Tên đăng nhập") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Mật khẩu") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text("Xác nhận mật khẩu") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Số điện thoại") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = maxPin,
                onValueChange = { maxPin = it },
                label = { Text("Mã PIN tối đa (4-6 số)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
            
            Button(
                onClick = {
                    // Validation
                    when {
                        username.isBlank() -> error = "Vui lòng nhập tên đăng nhập"
                        password.isBlank() -> error = "Vui lòng nhập mật khẩu"
                        password != confirmPassword -> error = "Mật khẩu xác nhận không khớp"
                        password.length < 6 -> error = "Mật khẩu phải có ít nhất 6 ký tự"
                        email.isBlank() -> error = "Vui lòng nhập email"
                        !email.contains("@") -> error = "Email không hợp lệ"
                        phone.isBlank() -> error = "Vui lòng nhập số điện thoại"
                        maxPin.isBlank() -> error = "Vui lòng nhập mã PIN"
                        maxPin.length < 4 || maxPin.length > 6 -> error = "Mã PIN phải có 4-6 số"
                        !maxPin.all { it.isDigit() } -> error = "Mã PIN chỉ được chứa số"
                        else -> {
                            coroutineScope.launch {
                                isLoading = true
                                error = ""
                                
                                val response = registerUser(username, password, email, phone, maxPin)
                                if (response.success) {
                                    addAppHistory(context, "Auth", "Đăng ký thành công: $username", System.currentTimeMillis())
                                    onBackToLogin()
                                } else {
                                    error = response.message
                                }
                                isLoading = false
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Đăng ký")
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            TextButton(onClick = onBackToLogin) {
                Text("Đã có tài khoản? Đăng nhập")
            }
            
            if (error.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun HomeScreen(navController: NavHostController) {
    val context = LocalContext.current
    var warning by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    
    LaunchedEffect(Unit) {
        checkAndRequestPermissions(context)
        try{
            val intent =Intent( context, ScheduleService ::class.java)
            if (Build.VERSION.SDK_INT>=Build.VERSION_CODES.O){
                context.startForegroundService(intent)
            }else{
                context.startService((intent))
            }
        }catch(e: Exception){
            Log.e("MainACtivity","Failde to start ScheduleService",e)
    }
        var lastCheckedTime = 0L
        var lastWarningTime = 0L
        
        // Log app start
        addAppHistory(context, "KidTimer", "Khởi động ứng dụng", System.currentTimeMillis())
        
        while (true) {
            val currentTime = System.currentTimeMillis()
            
            // Check schedules and auto-open links
            checkAndExecuteSchedules(context)
            
            val runningApp = getForegroundApp(context)
            val allowed = isAppAllowedNow(context, runningApp)
            if (!allowed) {
                // Try to return to active entertainment session if exists
                val session = getActiveEntertainmentSession(context)
                if (session != null && System.currentTimeMillis() < session.endMs) {
                    PlayerActivity.start(context, session.url, session.scheduleKey, session.endMs)
                }
                // Only log warning once per minute to avoid spam
                if (currentTime - lastWarningTime > 60000) {
                warning = "Bạn đang sử dụng ứng dụng không cho phép ngoài khung giờ!"
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(warning!!)
                }
                sendParentWarningNotification(context, warning!!)
                    addAppHistory(context, runningApp ?: "Unknown", "Cảnh báo: Sử dụng app không được phép", currentTime)
                    lastWarningTime = currentTime
                }
            }
            
            val prefs = context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE)
            val cameraDetectionEnabled = prefs.getBoolean("cameraDetectionEnabled", true)
            if (cameraDetectionEnabled) {
                startCameraMonitoring(context)
            }
            
            delay(5000)
        }
    }
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("KidTimer", style = MaterialTheme.typography.headlineLarge)
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = { navController.navigate("schedule") }) {
                    Text("Quản lý lịch giải trí")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { navController.navigate("camera_monitor") }) {
                    Text("Giám sát camera")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { navController.navigate("history") }) {
                    Text("Xem lịch sử")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { navController.navigate("settings") }) {
                    Text("Cài đặt")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { 
                        clearUserSession(context)
                        addAppHistory(context, "Auth", "Đăng xuất", System.currentTimeMillis())
                        context.stopService(Intent(context, ScheduleService::class.java))
                        navController.navigate("login") {
                            popUpTo("home") { inclusive = true }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Đăng xuất")
                }
            }
        }
    }
}

fun getForegroundApp(context: Context): String? {
    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val time = System.currentTimeMillis()
    val events = usm.queryEvents(time - 10000, time)
    var lastApp: String? = null
    val event = UsageEvents.Event()
    
    while (events.hasNextEvent()) {
        events.getNextEvent(event)
        if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
            val packageName = event.packageName
            if (packageName != lastApp) {
                lastApp = packageName
                // Log app switch
                addAppHistory(context, packageName, "Chuyển sang ứng dụng", time)
            }
        } else if (event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND) {
            // Log app background
            addAppHistory(context, event.packageName, "Thoát ứng dụng", time)
        }
    }
    return lastApp
}

fun isAppAllowedNow(context: Context, packageName: String?): Boolean {
    if (packageName == null) return true
    
    // Check against all schedules
    val schedules = loadSchedules(context)
    if (schedules.isEmpty()) return true
    
    val now = java.util.Calendar.getInstance()
    val nowSeconds = now.get(java.util.Calendar.HOUR_OF_DAY) * 3600 + 
                     now.get(java.util.Calendar.MINUTE) * 60 + 
                     now.get(java.util.Calendar.SECOND)
    var anyScheduleActive = false
    for (schedule in schedules) {
        val startSeconds = schedule.startHour * 3600 + schedule.startMinute * 60 + schedule.startSecond
        val endSeconds = schedule.endHour * 3600 + schedule.endMinute * 60 + schedule.endSecond
        val inTime = nowSeconds in startSeconds..endSeconds
        
        if (inTime) {
            anyScheduleActive = true
            val isAllowedApp = packageName == context.packageName
            if (isAllowedApp) return true
        }
    }
    // If there is no active schedule window, allow all apps
    return !anyScheduleActive
}

fun checkAndExecuteSchedules(context: Context) {
    val schedules = loadSchedules(context)
    if (schedules.isEmpty()) return
    
    val now = java.util.Calendar.getInstance()
    val nowSeconds = now.get(java.util.Calendar.HOUR_OF_DAY) * 3600 + 
                     now.get(java.util.Calendar.MINUTE) * 60 + 
                     now.get(java.util.Calendar.SECOND)
    val nowMs = System.currentTimeMillis()
    val todayStartMs = (nowMs / (24 * 60 * 60 * 1000)) * (24 * 60 * 60 * 1000)
    val prefs = context.getSharedPreferences("schedule_execution", Context.MODE_PRIVATE)
    
    for ((index, schedule) in schedules.withIndex()) {
        val startSeconds = schedule.startHour * 3600 + schedule.startMinute * 60 + schedule.startSecond
        val endSeconds = schedule.endHour * 3600 + schedule.endMinute * 60 + schedule.endSecond
        val inTime = nowSeconds in startSeconds..endSeconds
        val scheduleKey = "schedule_${index}_${startSeconds}"
        val endMs = todayStartMs + (endSeconds * 1000L)
        if (schedule.action.equals("Khóa máy", ignoreCase = true)) {
            val bypass = isBypassActiveFor(context, scheduleKey, nowMs)
            val lockPrefs = context.getSharedPreferences("lock_state", Context.MODE_PRIVATE)
            val overlayActive = lockPrefs.getBoolean("overlay_active", false)
            if (!bypass && !overlayActive && inTime) {
                showLockOverlay(context, scheduleKey, endMs)
            } else if (!inTime) {
                hideLockOverlay(context)
            }
        }
        val lastExecuted = prefs.getLong(scheduleKey, 0)
        val currentDay= nowMs / (24*60*60*1000)
        val lastExecutedDay = lastExecuted / (24 * 60 * 60 * 1000)

        if (kotlin.math.abs(nowSeconds - startSeconds) <= 5 && currentDay > lastExecutedDay) {
            when (schedule.action) {
                "Mở link giải trí" -> {
                    if (schedule.link.isNotBlank()) {
                        try {
                            // Start locked player instead of external browser
                            setActiveEntertainmentSession(context, scheduleKey, schedule.link, endMs)
                            PlayerActivity.start(context, schedule.link, scheduleKey, endMs)
                            

                            prefs.edit().putLong(scheduleKey, System.currentTimeMillis()).apply()
                            

                            addAppHistory(context, "Schedule", "Mở link: ${schedule.link}", System.currentTimeMillis())
                        } catch (e: Exception) {
                            Log.e("MainActivity", "Error opening link: ${schedule.link}", e)
                        }
                    }
                }
                "Khóa máy" -> {
                    if (!isBypassActiveFor(context, scheduleKey, nowMs)) {
                        if (Settings.canDrawOverlays(context)) {
                            // Có quyền -> hiển thị overlay
                            showLockOverlay(context, scheduleKey, endMs)
                        } else {

                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + context.packageName)
                            )

                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }
                    }
                    prefs.edit().putLong(scheduleKey, System.currentTimeMillis()).apply()
                    addAppHistory(context, "Schedule", "Khóa máy theo lịch", System.currentTimeMillis())
                }


            }
        }
    }
}

fun checkAndRequestPermissions(context: Context) {
    val prefs = context.getSharedPreferences("permission_prefs", Context.MODE_PRIVATE)
    val overlayRequested = prefs.getBoolean("overlay_requested", false)
    
    if (!Settings.canDrawOverlays(context) && !overlayRequested) {
        prefs.edit().putBoolean("overlay_requested", true).apply()
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
    checkAndRequestUsageAccess(context)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(navController: NavHostController) {
    val context = LocalContext.current
    var showPinDialog by remember { mutableStateOf(getPin(context) != null && !isPinVerifiedInSession(context)) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    if (showPinDialog) {
        PinDialog(onSuccess = { showPinDialog = false }, onCancel = { navController.popBackStack() })
        return
    }
    var schedules by remember { mutableStateOf(loadSchedules(context)) }
    var showAddDialog by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Danh sách lịch giải trí") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (schedules.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Chưa có lịch nào. Hãy thêm lịch mới!")
                    }
                }
            } else {
                schedules.forEachIndexed { idx, s ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Từ %02d:%02d:%02d đến %02d:%02d:%02d".format(s.startHour, s.startMinute, s.startSecond, s.endHour, s.endMinute, s.endSecond))
                            Text("Link: ${s.link}")
                            Text("Hành động: ${s.action}")
                            Row {
                                Button(onClick = {
                                    val deletedSchedule = schedules[idx]
                                    schedules = schedules.toMutableList().also { it.removeAt(idx) }
                                    saveSchedules(context, schedules)
                                    addAppHistory(context, "Schedule", "Xóa lịch: ${deletedSchedule.startHour}:${deletedSchedule.startMinute} - ${deletedSchedule.action}", System.currentTimeMillis())
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Đã xóa lịch!")
                                    }
                                }) { Text("Xóa") }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(onClick = {
                                    if (s.action == "Mở link giải trí" && s.link.isNotBlank()) {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(s.link))
                                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            context.startActivity(intent)
                                            addAppHistory(context, "Schedule", "Test mở link: ${s.link}", System.currentTimeMillis())
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Đã mở link!")
                                            }
                                        } catch (e: Exception) {
                                            addAppHistory(context, "Schedule", "Lỗi test link: ${s.link}", System.currentTimeMillis())
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar("Lỗi mở link: ${e.message}")
                                            }
                                        }
                                    }
                                }) { Text("Test") }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { showAddDialog = true }) { Text("Thêm lịch mới") }
        }
    }
    if (showAddDialog) {
        AddScheduleDialog(
            onAdd = { item ->
                schedules = schedules.toMutableList().also { it.add(item) }
                saveSchedules(context, schedules)
                addAppHistory(context, "Schedule", "Thêm lịch mới: ${item.startHour}:${item.startMinute} - ${item.action}", System.currentTimeMillis())
                showAddDialog = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Đã thêm lịch mới!")
                }
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddScheduleDialog(onAdd: (ScheduleItem) -> Unit, onDismiss: () -> Unit) {
    var startHour by remember { mutableStateOf("08") }
    var startMinute by remember { mutableStateOf("00") }
    var startSecond by remember { mutableStateOf("00") }
    var endHour by remember { mutableStateOf("09") }
    var endMinute by remember { mutableStateOf("00") }
    var endSecond by remember { mutableStateOf("00") }
    var link by remember { mutableStateOf("") }
    val actions = listOf("Mở link giải trí", "Khóa máy")
    var selectedAction by remember { mutableStateOf(actions[0]) }
    var expanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm lịch mới") },
        text = {
            Column {
                Text("Thời gian bắt đầu:", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) startHour = it },
                        label = { Text("Giờ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Text(":", modifier = Modifier.padding(horizontal = 4.dp))
                    OutlinedTextField(
                        value = startMinute,
                        onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) startMinute = it },
                        label = { Text("Phút") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Text(":", modifier = Modifier.padding(horizontal = 4.dp))
                    OutlinedTextField(
                        value = startSecond,
                        onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) startSecond = it },
                        label = { Text("Giây") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Thời gian kết thúc:", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = endHour,
                        onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) endHour = it },
                        label = { Text("Giờ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Text(":", modifier = Modifier.padding(horizontal = 4.dp))
                    OutlinedTextField(
                        value = endMinute,
                        onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) endMinute = it },
                        label = { Text("Phút") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Text(":", modifier = Modifier.padding(horizontal = 4.dp))
                    OutlinedTextField(
                        value = endSecond,
                        onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) endSecond = it },
                        label = { Text("Giây") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text("Link giải trí (YouTube, web...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(0.9f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    TextField(
                        value = selectedAction,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Hành động") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        actions.forEach { action ->
                            DropdownMenuItem(text = { Text(action) }, onClick = {
                                selectedAction = action
                                expanded = false
                            })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val startH = startHour.toIntOrNull() ?: 0
                val startM = startMinute.toIntOrNull() ?: 0
                val startS = startSecond.toIntOrNull() ?: 0
                val endH = endHour.toIntOrNull() ?: 0
                val endM = endMinute.toIntOrNull() ?: 0
                val endS = endSecond.toIntOrNull() ?: 0
                
                // Validate time ranges
                if (startH in 0..23 && startM in 0..59 && startS in 0..59 &&
                    endH in 0..23 && endM in 0..59 && endS in 0..59) {
                onAdd(
                    ScheduleItem(
                            startH, startM, startS, endH, endM, endS, link, selectedAction
                    )
                )
                }
            }) { Text("Thêm") }
        },
        dismissButton = {
            Button(onClick = onDismiss) { Text("Hủy") }
        }
    )
}



@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CameraMonitorScreen(navController: NavHostController) {
    var warning by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val cameraPermissionState = rememberPermissionState(android.Manifest.permission.CAMERA)
    
    when {
        cameraPermissionState.status.isGranted -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Giám sát camera") },
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                            }
                        }
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { paddingValues ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    CameraPreview(
                        modifier = Modifier.fillMaxSize(),
                        onWarning = { msg ->
                            warning = msg
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                            sendParentWarningNotification(context, msg)
                        }
                    )
                    AnimatedVisibility(visible = warning != null) {
                        AlertDialog(
                            onDismissRequest = { warning = null },
                            title = { Text("Cảnh báo") },
                            text = { Text(warning!!) },
                            confirmButton = {
                                Button(onClick = { warning = null }) { Text("Đã hiểu") }
                            }
                        )
                    }
                }
            }
        }
        cameraPermissionState.status.shouldShowRationale -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Giám sát camera") },
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                            }
                        }
                    )
                }
            ) { paddingValues ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally, 
                    modifier = Modifier.fillMaxSize().padding(paddingValues), 
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Ứng dụng cần quyền camera để hoạt động.")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { cameraPermissionState.launchPermissionRequest() }) {
                        Text("Cấp quyền camera")
                    }
                }
            }
        }
        else -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Giám sát camera") },
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                            }
                        }
                    )
                }
            ) { paddingValues ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally, 
                    modifier = Modifier.fillMaxSize().padding(paddingValues), 
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Quyền camera chưa được cấp hoặc bị từ chối.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Hãy cấp quyền camera trong cài đặt ứng dụng để sử dụng tính năng này.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = { 
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }) {
                        Text("Mở cài đặt ứng dụng")
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { 
                        cameraPermissionState.launchPermissionRequest() 
                    }) {
                        Text("Thử yêu cầu quyền lại")
                    }
                }
            }
        }
    }
}

fun startCameraMonitoring(context: Context) {
    try {
        val intent = Intent(context, CameraMonitoringService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    } catch (e: Exception) {
        Log.e("MainActivity", "Error starting camera monitoring", e)
    }
}

fun stopCameraMonitoring(context: Context) {
    try {
        val intent = Intent(context, CameraMonitoringService::class.java)
        context.stopService(intent)
    } catch (e: Exception) {
        Log.e("MainActivity", "Error stopping camera monitoring", e)
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    KidTimerTheme {
        Greeting("Android")
    }
}