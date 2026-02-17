package com.example.myqm;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * API客户端 - 处理所有网络请求
 * 真实的后端API调用
 */
public class ApiClient {
    private static final String TAG = "ApiClient";
    
    // API基础URL - 请根据实际后端服务器地址修改
    // 如果没有服务器，设置为 null 或空字符串，将使用本地模拟模式
    private static final String BASE_URL = ""; // 设置为空字符串使用本地模拟模式
    
    // 开发模式：当BASE_URL为空时，使用本地模拟登录（仅用于开发测试）
    private static final boolean USE_MOCK_MODE = BASE_URL == null || BASE_URL.isEmpty();
    
    private static ApiClient instance;
    private final Context context;
    private final ExecutorService executor;
    
    private ApiClient(Context context) {
        this.context = context.getApplicationContext();
        this.executor = Executors.newCachedThreadPool();
    }
    
    public static synchronized ApiClient getInstance(Context context) {
        if (instance == null) {
            instance = new ApiClient(context);
        }
        return instance;
    }
    
    /**
     * 检查是否使用模拟模式（开发模式）
     */
    public boolean isMockMode() {
        return USE_MOCK_MODE;
    }
    
    /**
     * API响应回调接口
     */
    public interface ApiCallback<T> {
        void onSuccess(T result);
        void onError(String error);
    }
    
    /**
     * 执行GET请求
     */
    public <T> void get(String endpoint, ApiCallback<T> callback, ResponseParser<T> parser) {
        // 如果是模拟模式，直接返回错误，让调用方使用本地模拟数据
        if (USE_MOCK_MODE) {
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                callback.onError("模拟模式：请使用本地数据");
            });
            return;
        }
        
        CompletableFuture.runAsync(() -> {
            try {
                String urlStr = BASE_URL + endpoint;
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("Content-Type", "application/json");
                
                // 添加认证token（如果已登录）
                String token = getAuthToken();
                if (token != null) {
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                }
                
                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();
                    
                    T result = parser.parse(response.toString());
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        callback.onSuccess(result);
                    });
                } else {
                    // 服务器返回错误状态码，尝试读取具体错误信息
                    final String error = readErrorResponse(conn, responseCode);
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        callback.onError(error);
                    });
                }
                conn.disconnect();
            } catch (java.net.SocketTimeoutException e) {
                Log.e(TAG, "GET请求超时: " + endpoint, e);
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("请求超时，请检查网络连接");
                });
            } catch (java.net.UnknownHostException e) {
                Log.e(TAG, "GET请求域名解析失败: " + endpoint, e);
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("无法连接到服务器，请检查网络设置");
                });
            } catch (java.net.ConnectException e) {
                Log.e(TAG, "GET请求连接失败: " + endpoint, e);
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("连接服务器失败，请检查网络连接");
                });
            } catch (Exception e) {
                Log.e(TAG, "GET请求失败: " + endpoint, e);
                final String errorMsg = (e.getMessage() == null || e.getMessage().isEmpty()) ? "未知错误" : e.getMessage();
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("网络错误: " + errorMsg);
                });
            }
        }, executor);
    }
    
    /**
     * 执行POST请求
     */
    public <T> void post(String endpoint, JSONObject data, ApiCallback<T> callback, ResponseParser<T> parser) {
        // 如果是模拟模式，直接返回错误，让调用方使用本地模拟数据
        if (USE_MOCK_MODE) {
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                callback.onError("模拟模式：请使用本地数据");
            });
            return;
        }
        
        CompletableFuture.runAsync(() -> {
            try {
                String urlStr = BASE_URL + endpoint;
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                
                // 添加认证token
                String token = getAuthToken();
                if (token != null) {
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                }
                
                // 写入请求体
                if (data != null) {
                    OutputStream os = conn.getOutputStream();
                    os.write(data.toString().getBytes(StandardCharsets.UTF_8));
                    os.flush();
                    os.close();
                }
                
                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                    BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();
                    
                    T result = parser.parse(response.toString());
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        callback.onSuccess(result);
                    });
                } else {
                    // 服务器返回错误状态码，尝试读取具体错误信息
                    final String error = readErrorResponse(conn, responseCode);
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        callback.onError(error);
                    });
                }
                conn.disconnect();
            } catch (java.net.SocketTimeoutException e) {
                Log.e(TAG, "POST请求超时: " + endpoint, e);
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("请求超时，请检查网络连接");
                });
            } catch (java.net.UnknownHostException e) {
                Log.e(TAG, "POST请求域名解析失败: " + endpoint, e);
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("无法连接到服务器，请检查网络设置");
                });
            } catch (java.net.ConnectException e) {
                Log.e(TAG, "POST请求连接失败: " + endpoint, e);
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("连接服务器失败，请检查网络连接");
                });
            } catch (Exception e) {
                Log.e(TAG, "POST请求失败: " + endpoint, e);
                final String errorMsg = (e.getMessage() == null || e.getMessage().isEmpty()) ? "未知错误" : e.getMessage();
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("网络错误: " + errorMsg);
                });
            }
        }, executor);
    }
    
    /**
     * 读取错误响应
     */
    private String readErrorResponse(HttpURLConnection conn, int responseCode) {
        try {
            // 尝试读取错误响应体
            if (conn.getErrorStream() != null) {
                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();
                
                String responseStr = response.toString();
                if (responseStr != null && !responseStr.isEmpty()) {
                    try {
                        // 尝试解析JSON格式的错误响应
                        JSONObject json = new JSONObject(responseStr);
                        // 优先使用message字段，其次使用error字段，最后使用msg字段
                        String errorMsg = json.optString("message", "");
                        if (errorMsg.isEmpty()) {
                            errorMsg = json.optString("error", "");
                        }
                        if (errorMsg.isEmpty()) {
                            errorMsg = json.optString("msg", "");
                        }
                        if (!errorMsg.isEmpty()) {
                            return errorMsg;
                        }
                        // 如果没有message字段，返回整个响应
                        return responseStr;
                    } catch (JSONException e) {
                        // 不是JSON格式，直接返回响应内容
                        return responseStr;
                    }
                }
            }
        } catch (IOException e) {
            Log.e(TAG, "读取错误响应失败", e);
        }
        
        // 如果无法读取错误响应，根据HTTP状态码返回常见错误信息
        switch (responseCode) {
            case HttpURLConnection.HTTP_BAD_REQUEST: // 400
                return "请求参数错误";
            case HttpURLConnection.HTTP_UNAUTHORIZED: // 401
                return "用户名或密码错误";
            case HttpURLConnection.HTTP_FORBIDDEN: // 403
                return "没有权限访问";
            case HttpURLConnection.HTTP_NOT_FOUND: // 404
                return "请求的资源不存在";
            case HttpURLConnection.HTTP_CONFLICT: // 409
                return "用户名已存在";
            case HttpURLConnection.HTTP_INTERNAL_ERROR: // 500
                return "服务器内部错误";
            case HttpURLConnection.HTTP_BAD_GATEWAY: // 502
                return "服务器网关错误";
            case HttpURLConnection.HTTP_UNAVAILABLE: // 503
                return "服务暂时不可用";
            default:
                return "请求失败 (错误代码: " + responseCode + ")";
        }
    }
    
    /**
     * 获取认证token
     */
    private String getAuthToken() {
        android.content.SharedPreferences prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE);
        return prefs.getString("auth_token", null);
    }
    
    /**
     * 保存认证token
     */
    public void saveAuthToken(String token) {
        android.content.SharedPreferences prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE);
        prefs.edit().putString("auth_token", token).apply();
    }
    
    /**
     * 清除认证token
     */
    public void clearAuthToken() {
        android.content.SharedPreferences prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE);
        prefs.edit().remove("auth_token").apply();
    }
    
    /**
     * 响应解析器接口
     */
    public interface ResponseParser<T> {
        T parse(String json) throws JSONException;
    }
}
