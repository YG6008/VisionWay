package com.example.myqm;

import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;


import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 路线管理工具类，负责路线规划和管理
 */
public class RouteManager {
    private static final String TAG = "RouteManager";
    // 高德地图API配置
    private static final String AMAP_API_BASE_URL = "https://restapi.amap.com/v3";
    private static final String AMAP_API_KEY = "c00f83edd378201f75452af6d28ea58c"; // 高德地图API密钥（Web服务）
    // 
    // 配置说明：
    // 1. 访问 https://lbs.amap.com/ 注册并登录高德开放平台账号
    // 2. 进入控制台 -> 应用管理 -> 创建新应用
    // 3. 在应用中添加"Web服务"类型的Key
    // 4. 将获取到的Key填入上面的 AMAP_API_KEY 变量中
    // 5. 确保已开通以下服务：
    //    - 地理编码API（用于地址转坐标）
    //    - 步行路线规划API
    // 参考文档：https://lbs.amap.com/api/webservice/gettingstarted

    private static RouteManager instance;
    private final Context context;
    private final ExecutorService executor;

    // 私有构造函数，实现单例模式
    private RouteManager(Context context) {
        this.context = context.getApplicationContext();
        this.executor = Executors.newCachedThreadPool();
    }

    /**
     * 获取RouteManager实例
     * @param context 上下文
     * @return RouteManager实例
     */
    public static synchronized RouteManager getInstance(Context context) {
        if (instance == null) {
            instance = new RouteManager(context);
        }
        return instance;
    }

    /**
     * 检查API密钥是否已配置
     * @return 是否已配置API密钥
     */
    public boolean isApiKeyConfigured() {
        return AMAP_API_KEY != null && !AMAP_API_KEY.trim().isEmpty();
    }

    /**
     * 规划路线（使用高德地图API）
     * @param origin 起点地址
     * @param destination 终点地址
     * @param mode 交通方式 (walking-步行, driving-驾车, transit-公交)
     * @param callback 回调接口
     */
    public void planRoute(String origin, String destination, String mode, RouteCallback callback) {
        CompletableFuture.runAsync(() -> {
            try {
                // 检查API密钥是否已配置
                if (!isApiKeyConfigured()) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        callback.onRouteFailure("API密钥未配置，请先配置高德地图API密钥");
                    });
                    return;
                }

                // 第一步：地理编码 - 将地址转换为坐标
                Log.d(TAG, "开始地理编码，起点: " + origin + ", 终点: " + destination);
                
                String originCoords = geocodeAddress(origin);
                String destCoords = geocodeAddress(destination);

                if (originCoords == null || destCoords == null) {
                    String errorDetail = "";
                    if (originCoords == null) {
                        errorDetail += "起点[" + origin + "]解析失败；";
                    }
                    if (destCoords == null) {
                        errorDetail += "终点[" + destination + "]解析失败；";
                    }
                    
                    Log.e(TAG, "地理编码失败: " + errorDetail);
                    
                    final String finalError = errorDetail.isEmpty() ? 
                        "无法解析起点或终点地址，请检查地址是否正确" : 
                        "无法解析地址：" + errorDetail + "请尝试输入更详细的地址，如：乌鲁木齐市新疆师范大学";
                    
                    new Handler(Looper.getMainLooper()).post(() -> {
                        callback.onRouteFailure(finalError);
                    });
                    return;
                }
                
                Log.d(TAG, "地理编码成功，起点坐标: " + originCoords + ", 终点坐标: " + destCoords);

                // 第二步：根据交通方式选择API
                String apiPath;
                if ("walking".equals(mode) || mode == null || mode.isEmpty()) {
                    apiPath = "/direction/walking"; // 步行路线规划
                } else if ("driving".equals(mode)) {
                    apiPath = "/direction/driving"; // 驾车路线规划
                } else if ("transit".equals(mode)) {
                    apiPath = "/direction/transit/integrated"; // 公交路线规划
                } else {
                    apiPath = "/direction/walking"; // 默认步行
                }

                // 构建API请求URL
                String apiUrl = String.format("%s%s?origin=%s&destination=%s&key=%s",
                    AMAP_API_BASE_URL, apiPath, originCoords, destCoords, AMAP_API_KEY);

                // 发送HTTP请求
                String response = sendHttpRequest(apiUrl);
                if (response == null) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        callback.onRouteFailure("网络请求失败，请检查网络连接");
                    });
                    return;
                }

                // 解析响应
                JSONObject jsonResponse;
                try {
                    jsonResponse = new JSONObject(response);
                } catch (JSONException e) {
                    Log.e(TAG, "解析JSON响应失败: " + e.getMessage(), e);
                    new Handler(Looper.getMainLooper()).post(() -> {
                        callback.onRouteFailure("解析响应失败: " + e.getMessage());
                    });
                    return;
                }
                
                String status = jsonResponse.getString("status");
                
                if ("1".equals(status)) {
                    // 解析路线信息
                    JSONObject route = jsonResponse.getJSONObject("route");
                    JSONArray paths = route.getJSONArray("paths");
                    
                    if (paths.length() == 0) {
                        new Handler(Looper.getMainLooper()).post(() -> {
                            callback.onRouteFailure("未找到可用路线");
                        });
                        return;
                    }

                    // 解析多条路线（最多2条）
                    List<Route> routes = new ArrayList<>();
                    int maxRoutes = Math.min(paths.length(), 2); // 最多返回2条路线
                    
                    for (int i = 0; i < maxRoutes; i++) {
                        JSONObject path = paths.getJSONObject(i);
                        
                        // 解析距离和时间
                        String distanceText = path.getString("distance") + "米";
                        String durationText = path.getString("duration") + "秒";
                        
                        // 转换时间格式
                        int durationSeconds = Integer.parseInt(path.getString("duration"));
                        int minutes = durationSeconds / 60;
                        durationText = minutes + "分钟";
                        
                        // 转换距离格式
                        int distanceMeters = Integer.parseInt(path.getString("distance"));
                        String distanceFormatted;
                        if (distanceMeters >= 1000) {
                            distanceFormatted = String.format("%.1f公里", distanceMeters / 1000.0);
                        } else {
                            distanceFormatted = distanceMeters + "米";
                        }
                        
                        // 解析步骤
                        JSONArray steps = path.getJSONArray("steps");
                        List<RouteStep> routeSteps = new ArrayList<>();
                        
                        StringBuilder routeDescription = new StringBuilder();
                        
                        for (int j = 0; j < steps.length(); j++) {
                            JSONObject step = steps.getJSONObject(j);
                            String instruction = step.optString("instruction", "");
                            String stepDistance = step.optString("distance", "0") + "米";
                            String stepDuration = step.optString("duration", "0") + "秒";
                            
                            // 提取坐标
                            String polyline = step.optString("polyline", "");
                            String[] coords = polyline.split(";");
                            
                            double startLat = 0, startLng = 0, endLat = 0, endLng = 0;
                            if (coords.length > 0) {
                                String[] startCoord = coords[0].split(",");
                                if (startCoord.length >= 2) {
                                    startLng = Double.parseDouble(startCoord[0]);
                                    startLat = Double.parseDouble(startCoord[1]);
                                }
                                if (coords.length > 1) {
                                    String[] endCoord = coords[coords.length - 1].split(",");
                                    if (endCoord.length >= 2) {
                                        endLng = Double.parseDouble(endCoord[0]);
                                        endLat = Double.parseDouble(endCoord[1]);
                                    }
                                }
                            }
                            
                            RouteStep routeStep = new RouteStep(
                                instruction,
                                startLat,
                                startLng,
                                endLat,
                                endLng,
                                stepDistance,
                                stepDuration,
                                polyline
                            );
                            
                            routeSteps.add(routeStep);
                            
                            // 构建路线描述（保留完整格式，只清理HTML标签）
                            if (j < 3) { // 只取前3个步骤用于显示
                                if (routeDescription.length() > 0) {
                                    routeDescription.append(" → ");
                                }
                                // 只清理HTML标签，保留完整格式（"沿"、"向"、"行驶"、"米"等）
                                String cleanInstruction = instruction.replaceAll("<[^>]+>", "").trim();
                                routeDescription.append(cleanInstruction);
                            }
                        }
                        
                        // 创建路线对象
                        Route routeInfo = new Route(
                            path.optString("polyline", ""),
                            distanceFormatted,
                            durationText,
                            routeSteps
                        );
                        
                        // 添加路线描述
                        routeInfo.setDescription(routeDescription.toString());
                        
                        routes.add(routeInfo);
                    }

                    // 在主线程中返回结果（返回多条路线）
                    final List<Route> finalRoutes = routes;
                    new Handler(Looper.getMainLooper()).post(() -> {
                        if (finalRoutes.size() > 0) {
                            callback.onRouteSuccess(finalRoutes.get(0)); // 返回第一条路线
                            // 如果有第二条路线，延迟一点返回，避免同时触发
                            if (finalRoutes.size() > 1) {
                                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                    callback.onRouteSuccess(finalRoutes.get(1)); // 返回第二条路线
                                }, 100); // 延迟100ms
                            }
                        } else {
                            callback.onRouteFailure("未找到可用路线");
                        }
                    });

                } else {
                    // 处理错误情况
                    String errorMessage = jsonResponse.optString("info", "未知错误");
                    final String finalError = errorMessage;

                    new Handler(Looper.getMainLooper()).post(() -> {
                        callback.onRouteFailure(finalError);
                    });
                }

            } catch (Exception e) {
                Log.e(TAG, "规划路线失败: " + e.getMessage(), e);
                new Handler(Looper.getMainLooper()).post(() -> {
                    callback.onRouteFailure("规划路线失败: " + e.getMessage());
                });
            }
        }, executor);
    }
    
    /**
     * 地理编码：将地址转换为坐标
     * @param address 地址
     * @return 坐标字符串，格式为 "经度,纬度"
     */
    private String geocodeAddress(String address) {
        if (address == null || address.trim().isEmpty()) {
            Log.e(TAG, "地址为空");
            return null;
        }
        
        // 清理地址，移除多余的空格
        String cleanAddress = address.trim();
        
        // 处理省份名称（如果是单独的省份名，需要添加"省"字）
        if (cleanAddress.equals("河南") || cleanAddress.equals("河北") || cleanAddress.equals("湖南") || 
            cleanAddress.equals("湖北") || cleanAddress.equals("广东") || cleanAddress.equals("广西") ||
            cleanAddress.equals("山东") || cleanAddress.equals("山西") || cleanAddress.equals("江西") ||
            cleanAddress.equals("江苏") || cleanAddress.equals("浙江") || cleanAddress.equals("安徽") ||
            cleanAddress.equals("福建") || cleanAddress.equals("四川") || cleanAddress.equals("贵州") ||
            cleanAddress.equals("云南") || cleanAddress.equals("陕西") || cleanAddress.equals("甘肃") ||
            cleanAddress.equals("青海") || cleanAddress.equals("新疆") || cleanAddress.equals("西藏") ||
            cleanAddress.equals("内蒙古") || cleanAddress.equals("黑龙江") || cleanAddress.equals("吉林") ||
            cleanAddress.equals("辽宁") || cleanAddress.equals("海南") || cleanAddress.equals("宁夏") ||
            cleanAddress.equals("北京") || cleanAddress.equals("上海") || cleanAddress.equals("天津") ||
            cleanAddress.equals("重庆")) {
            // 如果是单独的省份名，添加"省"或"市"或"自治区"
            if (cleanAddress.equals("北京") || cleanAddress.equals("上海") || cleanAddress.equals("天津") || cleanAddress.equals("重庆")) {
                cleanAddress = cleanAddress + "市";
            } else if (cleanAddress.equals("新疆") || cleanAddress.equals("西藏") || cleanAddress.equals("内蒙古") || cleanAddress.equals("广西") || cleanAddress.equals("宁夏")) {
                cleanAddress = cleanAddress + "维吾尔自治区"; // 简化处理，实际应该根据省份判断
            } else {
                cleanAddress = cleanAddress + "省";
            }
            Log.d(TAG, "检测到省份名称，转换为: " + cleanAddress);
        }
        
        // 尝试多种地址格式
        String[] addressVariants = {
            cleanAddress,  // 原始地址（已处理省份）
            "乌鲁木齐市" + cleanAddress.replace("新疆维吾尔自治区乌鲁木齐市", "").replace("乌鲁木齐市", ""),  // 添加乌鲁木齐市（仅当不是省份时）
            "新疆维吾尔自治区乌鲁木齐市" + cleanAddress.replace("新疆维吾尔自治区乌鲁木齐市", "").replace("乌鲁木齐市", "")  // 完整地址
        };
        
        for (String fullAddress : addressVariants) {
            try {
                // 移除重复的城市信息
                fullAddress = fullAddress.replace("乌鲁木齐市乌鲁木齐市", "乌鲁木齐市");
                fullAddress = fullAddress.replace("新疆维吾尔自治区新疆维吾尔自治区", "新疆维吾尔自治区");
                
                // 如果地址包含省份信息，不使用city参数，让API自动识别
                String apiUrl;
                if (fullAddress.contains("省") || fullAddress.contains("自治区") || fullAddress.contains("市") && 
                    (fullAddress.contains("北京") || fullAddress.contains("上海") || fullAddress.contains("天津") || fullAddress.contains("重庆"))) {
                    // 包含省份信息，不使用city参数
                    apiUrl = String.format("%s/geocode/geo?address=%s&key=%s",
                        AMAP_API_BASE_URL, java.net.URLEncoder.encode(fullAddress, "UTF-8"), AMAP_API_KEY);
                } else {
                    // 不包含省份信息，使用city参数限制在乌鲁木齐市
                    apiUrl = String.format("%s/geocode/geo?address=%s&key=%s&city=乌鲁木齐市",
                        AMAP_API_BASE_URL, java.net.URLEncoder.encode(fullAddress, "UTF-8"), AMAP_API_KEY);
                }
                
                Log.d(TAG, "地理编码尝试地址: " + fullAddress);
                Log.d(TAG, "地理编码请求URL: " + apiUrl);
                
                String response = sendHttpRequest(apiUrl);
                if (response == null) {
                    Log.w(TAG, "地理编码HTTP请求返回null，尝试下一个地址格式");
                    continue;
                }
                
                Log.d(TAG, "地理编码响应: " + response);
                
                JSONObject jsonResponse = new JSONObject(response);
                String status = jsonResponse.getString("status");
                String info = jsonResponse.optString("info", "");
                int count = jsonResponse.optInt("count", 0);
                
                Log.d(TAG, "地理编码状态: " + status + ", 信息: " + info + ", 结果数量: " + count);
                
                if ("1".equals(status) && count > 0) {
                    JSONArray geocodes = jsonResponse.getJSONArray("geocodes");
                    if (geocodes.length() > 0) {
                        JSONObject geocode = geocodes.getJSONObject(0);
                        String location = geocode.getString("location");
                        String formattedAddress = geocode.optString("formatted_address", "");
                        String level = geocode.optString("level", "");
                        
                        Log.d(TAG, "地理编码成功: " + formattedAddress + " (级别: " + level + ") -> " + location);
                        // location格式为 "经度,纬度"，直接返回
                        return location;
                    } else {
                        Log.w(TAG, "地理编码返回的geocodes数组为空，尝试下一个地址格式");
                    }
                } else {
                    Log.w(TAG, "地理编码失败，状态码: " + status + ", 错误信息: " + info + ", 尝试下一个地址格式");
                    // 如果是API密钥问题，直接返回
                    if ("INVALID_USER_KEY".equals(status) || "DAILY_QUERY_OVER_LIMIT".equals(status)) {
                        Log.e(TAG, "API密钥问题: " + info);
                        return null;
                    }
                }
            } catch (JSONException e) {
                Log.e(TAG, "解析地理编码响应JSON失败: " + e.getMessage(), e);
                continue;
            } catch (Exception e) {
                Log.e(TAG, "地理编码异常: " + e.getMessage(), e);
                continue;
            }
        }
        
        Log.e(TAG, "所有地址格式都失败，无法解析地址: " + cleanAddress);
        return null;
    }
    
    /**
     * 发送HTTP GET请求
     * @param urlString 请求URL
     * @return 响应字符串
     */
    private String sendHttpRequest(String urlString) {
        HttpURLConnection connection = null;
        BufferedReader reader = null;
        StringBuilder response = new StringBuilder();

        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000); // 10秒超时
            connection.setReadTimeout(10000);
            connection.connect();

            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"));
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                return response.toString();
            } else {
                Log.e(TAG, "HTTP请求失败，响应码: " + responseCode);
                return null;
            }
        } catch (IOException e) {
            Log.e(TAG, "HTTP请求异常: " + e.getMessage(), e);
            return null;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    Log.e(TAG, "关闭Reader失败", e);
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * 获取当前位置
     * @return 当前位置的坐标字符串，格式为 "纬度,经度"
     */
    private String getCurrentLocation() {
        return null;
    }

    /**
     * 获取历史路线
     * @return 历史路线列表
     */
    public List<Route> getHistoricalRoutes() {
        List<Route> routes = new ArrayList<>();

        // 这里可以从数据库或文件中加载历史路线
        // 示例：添加一条模拟的历史路线
        List<RouteStep> steps = new ArrayList<>();
        steps.add(new RouteStep(
            "从天安门出发",
            39.9042, 116.4074,
            39.9050, 116.4100,
            "500米",
            "5分钟",
            ""
        ));

        Route route = new Route(
            "sample_polyline",
            "1.2公里",
            "15分钟",
            steps
        );

        routes.add(route);

        return routes;
    }

    /**
     * 释放资源
     */
    public void release() {
        executor.shutdown();
    }

    /**
     * 规划最快路线（自动选择步行、公交、地铁中最快的）
     * @param origin 起点地址
     * @param destination 终点地址
     * @param callback 回调接口
     */
    public void planFastestRoute(String origin, String destination, RouteCallback callback) {
        CompletableFuture.runAsync(() -> {
            try {
                // 检查API密钥是否已配置
                if (!isApiKeyConfigured()) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        callback.onRouteFailure("API密钥未配置，请先配置高德地图API密钥");
                    });
                    return;
                }

                // 第一步：地理编码 - 将地址转换为坐标
                Log.d(TAG, "开始规划最快路线，起点: " + origin + ", 终点: " + destination);
                
                String originCoords = geocodeAddress(origin);
                String destCoords = geocodeAddress(destination);

                if (originCoords == null || destCoords == null) {
                    String errorDetail = "";
                    if (originCoords == null) {
                        errorDetail += "起点[" + origin + "]解析失败；";
                    }
                    if (destCoords == null) {
                        errorDetail += "终点[" + destination + "]解析失败；";
                    }
                    
                    Log.e(TAG, "地理编码失败: " + errorDetail);
                    
                    final String finalError = errorDetail.isEmpty() ? 
                        "无法解析起点或终点地址，请检查地址是否正确" : 
                        "无法解析地址：" + errorDetail + "请尝试输入更详细的地址，如：乌鲁木齐市新疆师范大学";
                    
                    new Handler(Looper.getMainLooper()).post(() -> {
                        callback.onRouteFailure(finalError);
                    });
                    return;
                }
                
                Log.d(TAG, "地理编码成功，起点坐标: " + originCoords + ", 终点坐标: " + destCoords);

                // 第二步：同时请求多种交通方式
                List<RouteWithMode> allRoutes = new ArrayList<>();
                
                // 请求步行路线
                Route walkingRoute = requestRoute(originCoords, destCoords, "walking");
                if (walkingRoute != null) {
                    allRoutes.add(new RouteWithMode(walkingRoute, "walking", "步行"));
                }
                
                // 请求公交路线
                Log.d(TAG, "开始请求公交路线...");
                Route transitRoute = requestRoute(originCoords, destCoords, "transit");
                if (transitRoute != null) {
                    Log.d(TAG, "公交路线请求成功，用时: " + transitRoute.getDuration());
                    allRoutes.add(new RouteWithMode(transitRoute, "transit", "公交"));
                } else {
                    Log.w(TAG, "公交路线请求失败或未找到路线");
                }
                
                // 如果没有任何路线，返回错误
                if (allRoutes.isEmpty()) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        callback.onRouteFailure("未找到可用路线");
                    });
                    return;
                }
                
                // 第三步：按时间排序所有路线
                allRoutes.sort(new Comparator<RouteWithMode>() {
                    @Override
                    public int compare(RouteWithMode a, RouteWithMode b) {
                        int durationA = parseDurationToMinutes(a.route.getDuration());
                        int durationB = parseDurationToMinutes(b.route.getDuration());
                        return Integer.compare(durationA, durationB);
                    }
                });
                
                // 设置所有路线的类型标识
                for (RouteWithMode routeWithMode : allRoutes) {
                    routeWithMode.route.setMode(routeWithMode.mode);
                    routeWithMode.route.setModeName(routeWithMode.modeName);
                }
                
                // 返回所有路线（按时间从快到慢）
                // 第一条：最快的路线
                if (allRoutes.size() > 0) {
                    final Route finalFastestRoute = allRoutes.get(0).route;
                    Log.d(TAG, "最快路线: " + allRoutes.get(0).modeName + ", 用时: " + 
                          parseDurationToMinutes(allRoutes.get(0).route.getDuration()) + "分钟");
                    new Handler(Looper.getMainLooper()).post(() -> {
                        callback.onRouteSuccess(finalFastestRoute);
                    });
                }
                
                // 第二条：第二快的路线（如果有）
                if (allRoutes.size() > 1) {
                    final Route finalSecondRoute = allRoutes.get(1).route;
                    Log.d(TAG, "第二快路线: " + allRoutes.get(1).modeName + ", 用时: " + 
                          parseDurationToMinutes(allRoutes.get(1).route.getDuration()) + "分钟");
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        callback.onRouteSuccess(finalSecondRoute);
                    }, 200);
                }

            } catch (Exception e) {
                Log.e(TAG, "规划最快路线失败: " + e.getMessage(), e);
                new Handler(Looper.getMainLooper()).post(() -> {
                    callback.onRouteFailure("规划路线失败: " + e.getMessage());
                });
            }
        }, executor);
    }
    
    /**
     * 请求单条路线（内部方法）
     */
    private Route requestRoute(String originCoords, String destCoords, String mode) {
        try {
            // 根据交通方式选择API
            String apiPath;
            if ("walking".equals(mode)) {
                apiPath = "/direction/walking"; // 步行路线规划
            } else if ("driving".equals(mode)) {
                apiPath = "/direction/driving"; // 驾车路线规划
            } else if ("transit".equals(mode)) {
                apiPath = "/direction/transit/integrated"; // 公交路线规划
            } else {
                return null;
            }

            // 构建API请求URL
            String apiUrl = String.format("%s%s?origin=%s&destination=%s&key=%s",
                AMAP_API_BASE_URL, apiPath, originCoords, destCoords, AMAP_API_KEY);

            Log.d(TAG, "请求路线 (" + mode + "): " + apiUrl);

            // 发送HTTP请求
            String response = sendHttpRequest(apiUrl);
            if (response == null) {
                Log.w(TAG, "路线请求返回null (" + mode + ")");
                return null;
            }
            
            Log.d(TAG, "路线请求响应 (" + mode + "): " + (response.length() > 200 ? response.substring(0, 200) + "..." : response));

            // 解析响应
            JSONObject jsonResponse = new JSONObject(response);
            String status = jsonResponse.getString("status");
            
            if (!"1".equals(status)) {
                String errorInfo = jsonResponse.optString("info", "");
                Log.w(TAG, "请求路线失败 (" + mode + "): " + errorInfo);
                return null;
            }
            
            // 解析路线信息（公交路线和步行/驾车路线的响应格式不同）
            JSONObject route = jsonResponse.getJSONObject("route");
            JSONObject path;
            JSONArray steps;
            
            if ("transit".equals(mode)) {
                // 公交路线：使用transits数组
                JSONArray transits = route.optJSONArray("transits");
                if (transits == null || transits.length() == 0) {
                    Log.w(TAG, "公交路线transits数组为空");
                    return null;
                }
                path = transits.getJSONObject(0);
                // 公交路线的步骤在segments数组中
                steps = path.optJSONArray("segments");
                Log.d(TAG, "公交路线segments数量: " + (steps != null ? steps.length() : 0));
            } else {
                // 步行/驾车路线：使用paths数组
                JSONArray paths = route.getJSONArray("paths");
                if (paths.length() == 0) {
                    return null;
                }
                path = paths.getJSONObject(0);
                steps = path.getJSONArray("steps");
            }
            
            if (steps == null || steps.length() == 0) {
                return null;
            }
            
            // 解析距离和时间
            String distanceText = path.optString("distance", "0");
            String durationText = path.optString("duration", "0");
            
            // 转换时间格式
            int durationSeconds = Integer.parseInt(durationText);
            int minutes = durationSeconds / 60;
            durationText = minutes + "分钟";
            
            // 转换距离格式
            int distanceMeters = Integer.parseInt(distanceText);
            String distanceFormatted;
            if (distanceMeters >= 1000) {
                distanceFormatted = String.format("%.1f公里", distanceMeters / 1000.0);
            } else {
                distanceFormatted = distanceMeters + "米";
            }
            
            // 解析步骤
            List<RouteStep> routeSteps = new ArrayList<>();
            StringBuilder routeDescription = new StringBuilder();
            
            for (int j = 0; j < steps.length() && j < 10; j++) { // 最多处理10个步骤
                JSONObject step = steps.getJSONObject(j);
                String instruction = "";
                String stepDistance = "0米";
                String stepDuration = "0秒";
                
                if ("transit".equals(mode)) {
                    // 公交路线：segments包含walking、bus、subway等类型
                    if (step.has("walking")) {
                        JSONObject walking = step.getJSONObject("walking");
                        instruction = "步行" + walking.optString("distance", "0") + "米";
                        stepDistance = walking.optString("distance", "0") + "米";
                        stepDuration = walking.optString("duration", "0") + "秒";
                    } else if (step.has("bus")) {
                        JSONObject bus = step.getJSONObject("bus");
                        JSONArray buslines = bus.optJSONArray("buslines");
                        if (buslines != null && buslines.length() > 0) {
                            JSONObject busline = buslines.getJSONObject(0);
                            String busName = busline.optString("name", "");
                            String departureStop = busline.optString("departure_stop", "").replaceAll("<[^>]+>", "");
                            String arrivalStop = busline.optString("arrival_stop", "").replaceAll("<[^>]+>", "");
                            
                            // 构建更详细的公交信息
                            if (!busName.isEmpty()) {
                                if (!departureStop.isEmpty() && !arrivalStop.isEmpty()) {
                                    instruction = "乘坐" + busName + "（" + departureStop + "→" + arrivalStop + "）";
                                } else if (!departureStop.isEmpty()) {
                                    instruction = "乘坐" + busName + "（从" + departureStop + "站）";
                                } else {
                                    instruction = "乘坐" + busName;
                                }
                            } else {
                                instruction = "乘坐公交车";
                            }
                            stepDistance = bus.optString("distance", "0") + "米";
                            stepDuration = bus.optString("duration", "0") + "秒";
                        }
                    } else if (step.has("subway")) {
                        JSONObject subway = step.getJSONObject("subway");
                        JSONArray lines = subway.optJSONArray("lines");
                        if (lines != null && lines.length() > 0) {
                            JSONObject line = lines.getJSONObject(0);
                            String lineName = line.optString("name", "");
                            String departureStop = line.optString("departure_stop", "").replaceAll("<[^>]+>", "");
                            String arrivalStop = line.optString("arrival_stop", "").replaceAll("<[^>]+>", "");
                            
                            // 构建更详细的地铁信息
                            if (!lineName.isEmpty()) {
                                if (!departureStop.isEmpty() && !arrivalStop.isEmpty()) {
                                    instruction = "乘坐" + lineName + "（" + departureStop + "→" + arrivalStop + "）";
                                } else if (!departureStop.isEmpty()) {
                                    instruction = "乘坐" + lineName + "（从" + departureStop + "站）";
                                } else {
                                    instruction = "乘坐" + lineName;
                                }
                            } else {
                                instruction = "乘坐地铁";
                            }
                            stepDistance = subway.optString("distance", "0") + "米";
                            stepDuration = subway.optString("duration", "0") + "秒";
                        }
                    }
                } else {
                    // 步行/驾车路线：直接使用instruction字段
                    instruction = step.optString("instruction", "");
                    stepDistance = step.optString("distance", "0") + "米";
                    stepDuration = step.optString("duration", "0") + "秒";
                }
                
                // 提取坐标
                String polyline = step.optString("polyline", "");
                if (polyline.isEmpty() && "transit".equals(mode)) {
                    // 公交路线可能没有polyline，尝试从entrance/exit获取
                    JSONObject entrance = step.optJSONObject("entrance");
                    JSONObject exit = step.optJSONObject("exit");
                    if (entrance != null && exit != null) {
                        String entranceLoc = entrance.optString("location", "");
                        String exitLoc = exit.optString("location", "");
                        if (!entranceLoc.isEmpty() && !exitLoc.isEmpty()) {
                            polyline = entranceLoc + ";" + exitLoc;
                        }
                    }
                }
                
                String[] coords = polyline.split(";");
                
                double startLat = 0, startLng = 0, endLat = 0, endLng = 0;
                if (coords.length > 0 && !coords[0].isEmpty()) {
                    String[] startCoord = coords[0].split(",");
                    if (startCoord.length >= 2) {
                        try {
                            startLng = Double.parseDouble(startCoord[0]);
                            startLat = Double.parseDouble(startCoord[1]);
                        } catch (NumberFormatException e) {
                            // 忽略解析错误
                        }
                    }
                    if (coords.length > 1 && !coords[coords.length - 1].isEmpty()) {
                        String[] endCoord = coords[coords.length - 1].split(",");
                        if (endCoord.length >= 2) {
                            try {
                                endLng = Double.parseDouble(endCoord[0]);
                                endLat = Double.parseDouble(endCoord[1]);
                            } catch (NumberFormatException e) {
                                // 忽略解析错误
                            }
                        }
                    }
                }
                
                RouteStep routeStep = new RouteStep(
                    instruction,
                    startLat,
                    startLng,
                    endLat,
                    endLng,
                    stepDistance,
                    stepDuration,
                    polyline
                );
                
                routeSteps.add(routeStep);
            }
            
            // 构建路线描述（对于公交路线，优先显示公交/地铁信息）
            int displayedSteps = 0;
            int maxDisplaySteps = 5; // 最多显示5个步骤
            
            if ("transit".equals(mode)) {
                // 公交路线：优先显示公交/地铁信息，适当显示关键步行段
                int transitStepCount = 0;
                boolean hasTransitInfo = false;
                boolean isFirstWalking = true; // 标记是否是起点到公交站的第一段步行
                
                for (int j = 0; j < routeSteps.size() && transitStepCount < maxDisplaySteps; j++) {
                    RouteStep step = routeSteps.get(j);
                    String stepInstruction = step.getInstructions();
                    
                    if (stepInstruction == null || stepInstruction.isEmpty()) {
                        continue;
                    }
                    
                    // 检查是否是公交/地铁信息
                    boolean isTransit = stepInstruction.contains("乘坐") || 
                                       stepInstruction.contains("公交") || 
                                       stepInstruction.contains("地铁") ||
                                       stepInstruction.contains("号线");
                    
                    if (isTransit) {
                        // 显示公交/地铁信息
                        hasTransitInfo = true;
                        if (routeDescription.length() > 0) {
                            routeDescription.append(" → ");
                        }
                        routeDescription.append(stepInstruction);
                        transitStepCount++;
                        displayedSteps++;
                        isFirstWalking = false; // 遇到公交/地铁后，后续步行段不再标记为第一段
                    } else if (stepInstruction.startsWith("步行")) {
                        // 如果是第一段步行（起点到公交站），可以显示
                        if (isFirstWalking && !hasTransitInfo) {
                            if (routeDescription.length() > 0) {
                                routeDescription.append(" → ");
                            }
                            // 简化步行描述：只显示距离
                            String distance = stepInstruction.replace("步行", "").replace("米", "").trim();
                            routeDescription.append("步行" + distance + "米到公交站");
                            transitStepCount++;
                            displayedSteps++;
                            isFirstWalking = false;
                        }
                        // 其他步行段（换乘之间的步行）也显示，但简化
                        else if (hasTransitInfo && transitStepCount < maxDisplaySteps - 1) {
                            // 换乘之间的步行，简化显示
                            String distance = stepInstruction.replace("步行", "").replace("米", "").trim();
                            if (routeDescription.length() > 0) {
                                routeDescription.append(" → ");
                            }
                            routeDescription.append("步行" + distance + "米换乘");
                            transitStepCount++;
                            displayedSteps++;
                        }
                    }
                }
                
                // 如果没有任何公交/地铁信息，显示所有步骤（这种情况不应该发生）
                if (!hasTransitInfo && routeDescription.length() == 0) {
                    for (int j = 0; j < Math.min(routeSteps.size(), maxDisplaySteps); j++) {
                        if (j > 0) {
                            routeDescription.append(" → ");
                        }
                        String cleanInstruction = routeSteps.get(j).getInstructions()
                            .replaceAll("<[^>]+>", "").trim();
                        routeDescription.append(cleanInstruction);
                        displayedSteps++;
                    }
                }
            } else {
                // 步行/驾车路线：优化显示格式，每行一个步骤，更清晰
                for (int j = 0; j < Math.min(routeSteps.size(), maxDisplaySteps); j++) {
                    if (j > 0) {
                        routeDescription.append(" → ");
                    }
                    String cleanInstruction = routeSteps.get(j).getInstructions()
                        .replaceAll("<[^>]+>", "").trim();
                    
                    // 优化格式：确保格式完整
                    // 如果指令中没有"沿"，尝试添加
                    if (!cleanInstruction.contains("沿") && !cleanInstruction.contains("向")) {
                        // 提取方向信息
                        String[] directions = {"东北", "东南", "西北", "西南", "东", "南", "西", "北"};
                        for (String dir : directions) {
                            if (cleanInstruction.contains(dir)) {
                                cleanInstruction = "沿" + dir + "方向" + cleanInstruction.replace(dir, "").trim();
                                break;
                            }
                        }
                    }
                    
                    routeDescription.append(cleanInstruction);
                    displayedSteps++;
                }
            }
            
            // 如果还有更多步骤，添加省略号
            if (routeSteps.size() > displayedSteps) {
                routeDescription.append("...");
            }
            
            // 创建路线对象
            Route routeInfo = new Route(
                path.optString("polyline", ""),
                distanceFormatted,
                durationText,
                routeSteps
            );
            
            // 添加路线描述
            routeInfo.setDescription(routeDescription.toString());
            
            return routeInfo;
            
        } catch (Exception e) {
            Log.e(TAG, "请求路线失败 (" + mode + "): " + e.getMessage());
            return null;
        }
    }
    
    /**
     * 将时间字符串转换为分钟数
     */
    private int parseDurationToMinutes(String duration) {
        if (duration == null || duration.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        
        try {
            // 移除"分钟"、"秒"等后缀
            String cleanDuration = duration.replace("分钟", "").replace("秒", "").trim();
            
            // 如果是秒数，转换为分钟
            if (duration.contains("秒")) {
                int seconds = Integer.parseInt(cleanDuration);
                return seconds / 60;
            } else {
                // 直接是分钟
                return Integer.parseInt(cleanDuration);
            }
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }
    
    /**
     * 路线和交通方式的包装类
     */
    private static class RouteWithMode {
        Route route;
        String mode;
        String modeName;
        
        RouteWithMode(Route route, String mode, String modeName) {
            this.route = route;
            this.mode = mode;
            this.modeName = modeName;
        }
    }
    
    /**
     * 路线回调接口
     */
    public interface RouteCallback {
        void onRouteSuccess(Route route);
        void onRouteFailure(String error);
    }

    /**
     * 路线步骤类
     */
    public static class RouteStep {
        private String instructions;
        private double startLat;
        private double startLng;
        private double endLat;
        private double endLng;
        private String distance;
        private String duration;
        private String points;

        public RouteStep(String instructions, double startLat, double startLng, 
                         double endLat, double endLng, String distance, String duration, String points) {
            this.instructions = instructions;
            this.startLat = startLat;
            this.startLng = startLng;
            this.endLat = endLat;
            this.endLng = endLng;
            this.distance = distance;
            this.duration = duration;
            this.points = points;
        }

        // Getters
        public String getInstructions() { return instructions; }
        public double getStartLat() { return startLat; }
        public double getStartLng() { return startLng; }
        public double getEndLat() { return endLat; }
        public double getEndLng() { return endLng; }
        public String getDistance() { return distance; }
        public String getDuration() { return duration; }
        public String getPoints() { return points; }
    }

    /**
     * 路线类
     */
    public static class Route {
        private String polyline;
        private String distance;
        private String duration;
        private List<RouteStep> steps;
        private String description; // 路线描述
        private String mode; // 交通方式 (walking, transit, driving)
        private String modeName; // 交通方式名称 (步行, 公交, 驾车)

        public Route(String polyline, String distance, String duration, List<RouteStep> steps) {
            this.polyline = polyline;
            this.distance = distance;
            this.duration = duration;
            this.steps = steps;
        }

        // Getters
        public String getPolyline() { return polyline; }
        public String getDistance() { return distance; }
        public String getDuration() { return duration; }
        public List<RouteStep> getSteps() { return steps; }
        public String getDescription() { return description; }
        public String getMode() { return mode; }
        public String getModeName() { return modeName; }
        
        // Setters
        public void setDescription(String description) { this.description = description; }
        public void setMode(String mode) { this.mode = mode; }
        public void setModeName(String modeName) { this.modeName = modeName; }

        // 简化的toString方法，用于日志记录
        @Override
        public String toString() {
            return "Route{" +
                    "distance='" + distance + '\'' +
                    ", duration='" + duration + '\'' +
                    ", steps=" + steps.size() +
                    ", description='" + description + '\'' +
                    '}';
        }
    }

    /**
     * 取消令牌源类
     * 这是一个简化的实现，实际项目中应使用Google Play Services提供的CancellationTokenSource
     */
    
}
