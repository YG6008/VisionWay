package com.example.myqm;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * 用户账户管理器
 * 负责用户登录、注册、个人信息管理
 */
public class UserManager {
    private static final String TAG = "UserManager";
    private static final String PREFS_NAME = "user_prefs";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_VIP_EXPIRY = "vip_expiry"; // VIP到期时间戳
    
    private static UserManager instance;
    private final Context context;
    
    private UserManager(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static synchronized UserManager getInstance(Context context) {
        if (instance == null) {
            instance = new UserManager(context);
        }
        return instance;
    }
    
    /**
     * 用户登录（真实API调用，失败时回退到本地模拟模式）
     */
    public void login(String username, String password, LoginCallback callback) {
        // 验证输入
        if (username == null || username.trim().isEmpty()) {
            callback.onError("请输入用户名");
            return;
        }
        if (password == null || password.length() < 6) {
            callback.onError("密码至少6位");
            return;
        }
        
        // 检查是否使用本地模拟模式
        ApiClient apiClient = ApiClient.getInstance(context);
        if (apiClient.isMockMode()) {
            // 使用本地模拟登录
            mockLogin(username, password, callback);
            return;
        }
        
        // 尝试真实API调用
        try {
            JSONObject data = new JSONObject();
            data.put("username", username);
            data.put("password", password);
            
            apiClient.post("/auth/login", data, new ApiClient.ApiCallback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject result) {
                    try {
                        String token = result.getString("token");
                        String userId = result.getString("userId");
                        String username = result.getString("username");
                        String phone = result.optString("phone", "");
                        String email = result.optString("email", "");
                        boolean isVip = result.optInt("vipLevel", 0) > 0; // 如果vipLevel > 0，则为VIP
                        long vipExpiry = result.optLong("vipExpiry", 0);
                        
                        // 保存用户信息
                        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                        prefs.edit()
                            .putString(KEY_USERNAME, username)
                            .putString(KEY_USER_ID, userId)
                            .putString(KEY_PHONE, phone)
                            .putString(KEY_EMAIL, email)
                            .putLong(KEY_VIP_EXPIRY, isVip ? vipExpiry : 0)
                            .putBoolean(KEY_IS_LOGGED_IN, true)
                            .apply();
                        
                        // 保存认证token
                        apiClient.saveAuthToken(token);
                        
                        Log.d(TAG, "用户登录成功: " + username);
                        callback.onSuccess();
                    } catch (JSONException e) {
                        Log.e(TAG, "解析登录响应失败", e);
                        callback.onError("登录失败: 响应格式错误");
                    }
                }
                
                @Override
                public void onError(String error) {
                    Log.e(TAG, "API登录失败，回退到本地模拟模式: " + error);
                    // API失败时，回退到本地模拟登录
                    mockLogin(username, password, callback);
                }
            }, jsonStr -> {
                return new JSONObject(jsonStr);
            });
        } catch (JSONException e) {
            Log.e(TAG, "构建登录请求失败，回退到本地模拟模式", e);
            mockLogin(username, password, callback);
        }
    }
    
    /**
     * 本地模拟登录（开发模式）
     */
    private void mockLogin(String username, String password, LoginCallback callback) {
        // 模拟网络延迟
        new Thread(() -> {
            try {
                Thread.sleep(500); // 模拟网络延迟
            } catch (InterruptedException e) {
                // 忽略
            }
            
            // 检查本地存储的用户数据
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String savedPassword = prefs.getString("mock_password_" + username, null);
            
            if (savedPassword != null && savedPassword.equals(password)) {
                // 登录成功
                String userId = prefs.getString("mock_userId_" + username, "user_" + username.hashCode());
                String phone = prefs.getString("mock_phone_" + username, "");
                String email = prefs.getString("mock_email_" + username, "");
                
                prefs.edit()
                    .putString(KEY_USERNAME, username)
                    .putString(KEY_USER_ID, userId)
                    .putString(KEY_PHONE, phone)
                    .putString(KEY_EMAIL, email)
                    .putLong(KEY_VIP_EXPIRY, 0)
                    .putBoolean(KEY_IS_LOGGED_IN, true)
                    .apply();
                
                // 生成模拟token
                ApiClient.getInstance(context).saveAuthToken("mock_token_" + System.currentTimeMillis());
                
                Log.d(TAG, "本地模拟登录成功: " + username + " (开发模式)");
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onSuccess();
                });
            } else {
                // 登录失败
                Log.d(TAG, "本地模拟登录失败: 用户名或密码错误");
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("用户名或密码错误");
                });
            }
        }).start();
    }
    
    /**
     * 用户登录（同步方法，用于兼容旧代码）
     */
    public boolean login(String username, String password) {
        final boolean[] result = {false};
        final String[] errorMsg = {null};
        
        login(username, password, new LoginCallback() {
            @Override
            public void onSuccess() {
                result[0] = true;
            }
            
            @Override
            public void onError(String error) {
                result[0] = false;
                errorMsg[0] = error;
            }
        });
        
        // 等待异步结果（最多等待3秒）
        long startTime = System.currentTimeMillis();
        while (!result[0] && errorMsg[0] == null && (System.currentTimeMillis() - startTime) < 3000) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                break;
            }
        }
        
        return result[0];
    }
    
    /**
     * 登录回调接口
     */
    public interface LoginCallback {
        void onSuccess();
        void onError(String error);
    }
    
    /**
     * 用户注册（真实API调用，失败时回退到本地模拟模式）
     */
    public void register(String username, String password, String phone, String email, RegisterCallback callback) {
        // 验证输入
        if (username == null || username.length() < 3) {
            callback.onError("用户名至少3个字符");
            return;
        }
        if (password == null || password.length() < 6) {
            callback.onError("密码至少6个字符");
            return;
        }
        if (phone == null || phone.length() < 11) {
            callback.onError("手机号格式不正确");
            return;
        }
        
        // 检查是否使用本地模拟模式
        ApiClient apiClient = ApiClient.getInstance(context);
        if (apiClient.isMockMode()) {
            // 使用本地模拟注册
            mockRegister(username, password, phone, email, callback);
            return;
        }
        
        // 尝试真实API调用
        try {
            JSONObject data = new JSONObject();
            data.put("username", username);
            data.put("password", password);
            data.put("phone", phone);
            if (email != null && !email.isEmpty()) {
                data.put("email", email);
            }
            
            apiClient.post("/auth/register", data, new ApiClient.ApiCallback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject result) {
                    try {
                        String token = result.getString("token");
                        String userId = result.getString("userId");
                        
                        // 保存用户信息（新注册用户默认不是VIP）
                        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                        prefs.edit()
                            .putString(KEY_USERNAME, username)
                            .putString(KEY_USER_ID, userId)
                            .putString(KEY_PHONE, phone)
                            .putString(KEY_EMAIL, email != null ? email : "")
                            .putLong(KEY_VIP_EXPIRY, 0)
                            .putBoolean(KEY_IS_LOGGED_IN, true)
                            .apply();
                        
                        // 保存认证token
                        apiClient.saveAuthToken(token);
                        
                        Log.d(TAG, "用户注册成功: " + username);
                        callback.onSuccess();
                    } catch (JSONException e) {
                        Log.e(TAG, "解析注册响应失败", e);
                        callback.onError("注册失败: 响应格式错误");
                    }
                }
                
                @Override
                public void onError(String error) {
                    Log.e(TAG, "API注册失败，回退到本地模拟模式: " + error);
                    // API失败时，回退到本地模拟注册
                    mockRegister(username, password, phone, email, callback);
                }
            }, jsonStr -> {
                return new JSONObject(jsonStr);
            });
        } catch (JSONException e) {
            Log.e(TAG, "构建注册请求失败，回退到本地模拟模式", e);
            mockRegister(username, password, phone, email, callback);
        }
    }
    
    /**
     * 本地模拟注册（开发模式）
     */
    private void mockRegister(String username, String password, String phone, String email, RegisterCallback callback) {
        // 模拟网络延迟
        new Thread(() -> {
            try {
                Thread.sleep(500); // 模拟网络延迟
            } catch (InterruptedException e) {
                // 忽略
            }
            
            // 检查用户名是否已存在
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String existingPassword = prefs.getString("mock_password_" + username, null);
            
            if (existingPassword != null) {
                // 用户名已存在
                Log.d(TAG, "本地模拟注册失败: 用户名已存在");
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("用户名已存在");
                });
                return;
            }
            
            // 注册成功，保存用户信息
            String userId = "user_" + username.hashCode() + "_" + System.currentTimeMillis();
            prefs.edit()
                .putString("mock_password_" + username, password)
                .putString("mock_userId_" + username, userId)
                .putString("mock_phone_" + username, phone)
                .putString("mock_email_" + username, email != null ? email : "")
                .putString(KEY_USERNAME, username)
                .putString(KEY_USER_ID, userId)
                .putString(KEY_PHONE, phone)
                .putString(KEY_EMAIL, email != null ? email : "")
                .putLong(KEY_VIP_EXPIRY, 0)
                .putBoolean(KEY_IS_LOGGED_IN, true)
                .apply();
            
            // 生成模拟token
            ApiClient.getInstance(context).saveAuthToken("mock_token_" + System.currentTimeMillis());
            
            Log.d(TAG, "本地模拟注册成功: " + username + " (开发模式)");
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                callback.onSuccess();
            });
        }).start();
    }
    
    /**
     * 用户注册（同步方法，用于兼容旧代码）
     */
    public boolean register(String username, String password, String phone, String email) {
        final boolean[] result = {false};
        
        register(username, password, phone, email, new RegisterCallback() {
            @Override
            public void onSuccess() {
                result[0] = true;
            }
            
            @Override
            public void onError(String error) {
                result[0] = false;
            }
        });
        
        // 等待异步结果
        long startTime = System.currentTimeMillis();
        while (!result[0] && (System.currentTimeMillis() - startTime) < 3000) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                break;
            }
        }
        
        return result[0];
    }
    
    /**
     * 注册回调接口
     */
    public interface RegisterCallback {
        void onSuccess();
        void onError(String error);
    }
    
    /**
     * 用户登出（真实API调用）
     */
    public void logout() {
        logout(null);
    }
    
    /**
     * 用户登出（带回调）
     */
    public void logout(LogoutCallback callback) {
        // 调用后端API登出
        ApiClient apiClient = ApiClient.getInstance(context);
        apiClient.post("/auth/logout", null, new ApiClient.ApiCallback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject result) {
                // 清除本地数据
                SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                prefs.edit()
                    .putBoolean(KEY_IS_LOGGED_IN, false)
                    .clear()
                    .apply();
                
                // 清除认证token
                apiClient.clearAuthToken();
                
                Log.d(TAG, "用户已登出");
                if (callback != null) {
                    callback.onSuccess();
                }
            }
            
            @Override
            public void onError(String error) {
                // 即使API失败，也清除本地数据
                SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                prefs.edit()
                    .putBoolean(KEY_IS_LOGGED_IN, false)
                    .clear()
                    .apply();
                apiClient.clearAuthToken();
                Log.d(TAG, "登出API失败，但已清除本地数据: " + error);
                if (callback != null) {
                    callback.onSuccess(); // 即使API失败，也认为登出成功（已清除本地数据）
                }
            }
        }, jsonStr -> {
            try {
                return new JSONObject(jsonStr);
            } catch (JSONException e) {
                return new JSONObject();
            }
        });
    }
    
    /**
     * 登出回调接口
     */
    public interface LogoutCallback {
        void onSuccess();
    }
    
    /**
     * 检查是否已登录
     */
    public boolean isLoggedIn() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }
    
    /**
     * 获取当前用户名
     */
    public String getUsername() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_USERNAME, "未登录");
    }
    
    /**
     * 获取用户ID
     */
    public String getUserId() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_USER_ID, "");
    }
    
    /**
     * 获取手机号
     */
    public String getPhone() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_PHONE, "");
    }
    
    /**
     * 获取邮箱
     */
    public String getEmail() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_EMAIL, "");
    }
    
    /**
     * 设置VIP状态
     */
    public void setVip(boolean isVip, long expiryTimestamp) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
            .putLong(KEY_VIP_EXPIRY, isVip ? expiryTimestamp : 0)
            .commit(); // 使用commit确保立即生效，避免延迟
    }
    
    /**
     * 检查是否为VIP用户
     */
    public boolean isVip() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long expiry = prefs.getLong(KEY_VIP_EXPIRY, 0);
        
        if (expiry == 0) {
            return false;
        }
        
        // 检查VIP是否过期
        if (System.currentTimeMillis() > expiry) {
            // VIP已过期，降级为普通用户
            setVip(false, 0);
            return false;
        }
        
        return true;
    }
    
    /**
     * 生成用户ID（简单实现）
     */
    private String generateUserId(String username) {
        return "user_" + username.hashCode() + "_" + System.currentTimeMillis();
    }
    
    /**
     * 更新用户信息
     */
    public void updateUserInfo(String phone, String email) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        if (phone != null) {
            editor.putString(KEY_PHONE, phone);
        }
        if (email != null) {
            editor.putString(KEY_EMAIL, email);
        }
        editor.apply();
    }
}
