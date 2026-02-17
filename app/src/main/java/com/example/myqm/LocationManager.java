package com.example.myqm;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/**
 * 位置管理工具类，负责获取和处理位置信息
 */
public class LocationManager {
    private static final String TAG = "LocationManager";
    private static final long MIN_DISTANCE_CHANGE_FOR_UPDATES = 10; // 最小更新距离，单位：米
    private static final long MIN_TIME_BETWEEN_UPDATES = 1000 * 10; // 最小更新时间，单位：毫秒
    // 高德地图API Key
    private static final String AMAP_API_KEY = "84a3fff0f23877094118d6db9c5da8d1";
    private static final String AMAP_REGEO_URL = "https://restapi.amap.com/v3/geocode/regeo";

    private static LocationManager instance;
    private final android.location.LocationManager locationManager;
    private final Context context;
    private final ScheduledExecutorService scheduler;
    private Location currentLocation;
    private LocationListener locationListener;
    private boolean isLocationEnabled = false;

    // 私有构造函数，实现单例模式
    private LocationManager(Context context) {
        this.context = context.getApplicationContext();
        this.locationManager = (android.location.LocationManager) 
            this.context.getSystemService(Context.LOCATION_SERVICE);
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    /**
     * 获取LocationManager实例
     * @param context 上下文
     * @return LocationManager实例
     */
    public static synchronized LocationManager getInstance(Context context) {
        if (instance == null) {
            instance = new LocationManager(context);
        }
        return instance;
    }

    /**
     * 检查是否已获取位置权限
     * @return 是否有权限
     */
    public boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) 
            == PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) 
            == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * 开始获取位置信息
     * @param listener 位置更新监听器
     * @return 是否成功启动位置更新
     */
    public boolean startLocationUpdates(LocationListener listener) {
        if (!hasLocationPermission()) {
            Log.e(TAG, "没有位置权限");
            return false;
        }

        if (locationManager == null) {
            Log.e(TAG, "位置服务不可用");
            return false;
        }

        // 检查GPS和网络是否可用
        boolean isGpsEnabled = locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER);
        boolean isNetworkEnabled = locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER);

        if (!isGpsEnabled && !isNetworkEnabled) {
            Log.e(TAG, "GPS和网络均不可用");
            return false;
        }

        this.locationListener = listener;
        
        // 创建包装器来保存位置并转发回调
        LocationListener wrappedListener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (listener != null) {
                    listener.onLocationChanged(location);
                }
                if (location != null) {
                    currentLocation = location;
                }
            }
            
            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
                if (listener != null) {
                    listener.onStatusChanged(provider, status, extras);
                }
            }
            
            @Override
            public void onProviderEnabled(String provider) {
                if (listener != null) {
                    listener.onProviderEnabled(provider);
                }
            }
            
            @Override
            public void onProviderDisabled(String provider) {
                if (listener != null) {
                    listener.onProviderDisabled(provider);
                }
            }
        };

        try {
            // 优先使用GPS，如果不可用则使用网络
            if (isGpsEnabled) {
                locationManager.requestLocationUpdates(
                    android.location.LocationManager.GPS_PROVIDER,
                    MIN_TIME_BETWEEN_UPDATES,
                    MIN_DISTANCE_CHANGE_FOR_UPDATES,
                    wrappedListener,
                    Looper.getMainLooper()
                );
                Log.d(TAG, "已使用GPS提供商请求位置更新");
            } else if (isNetworkEnabled) {
                locationManager.requestLocationUpdates(
                    android.location.LocationManager.NETWORK_PROVIDER,
                    MIN_TIME_BETWEEN_UPDATES,
                    MIN_DISTANCE_CHANGE_FOR_UPDATES,
                    wrappedListener,
                    Looper.getMainLooper()
                );
                Log.d(TAG, "已使用网络提供商请求位置更新");
            }

            // 获取最后一次已知的位置
            android.location.Location lastKnown = null;
            if (isGpsEnabled) {
                lastKnown = locationManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER);
            } else if (isNetworkEnabled) {
                lastKnown = locationManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER);
            }
            currentLocation = lastKnown;

            isLocationEnabled = true;
            return true;

        } catch (SecurityException e) {
            Log.e(TAG, "获取位置更新失败: " + e.getMessage());
            return false;
        }
    }

    /**
     * 停止获取位置更新
     */
    public void stopLocationUpdates() {
        if (locationListener != null && locationManager != null) {
            try {
                locationManager.removeUpdates(locationListener);
                Log.d(TAG, "已停止位置更新");
            } catch (SecurityException e) {
                Log.e(TAG, "停止位置更新失败: " + e.getMessage());
            }
        }
        isLocationEnabled = false;
        locationListener = null;
    }

    /**
     * 获取当前位置
     * @return 当前位置，如果无法获取则返回null
     */
    public Location getCurrentLocation() {
        if (currentLocation == null && locationManager != null && hasLocationPermission()) {
            try {
                // 尝试获取最后一次已知的位置
                Location lastKnownLocation = null;

                if (locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)) {
                    lastKnownLocation = locationManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER);
                }

                if (lastKnownLocation == null && locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)) {
                    lastKnownLocation = locationManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER);
                }

                if (lastKnownLocation != null) {
                    currentLocation = lastKnownLocation;
                    Log.d(TAG, "获取到最后一次已知位置");
                }
            } catch (SecurityException e) {
                Log.e(TAG, "获取最后一次已知位置失败: " + e.getMessage());
            }
        }

        return currentLocation;
    }

    /**
     * 获取当前位置的地址描述（同步方法，使用Geocoder）
     * @return 地址描述，如果无法获取则返回null
     */
    public String getCurrentAddress() {
        Location location = getCurrentLocation();
        // #region agent log
        // 性能优化：文件I/O移到后台线程
        final Location finalLocation = location;
        scheduler.execute(() -> {
            try {
                java.io.File logFile = new java.io.File(context.getFilesDir(), "debug.log");
                java.io.FileWriter fw = new java.io.FileWriter(logFile, true);
                fw.write(java.util.UUID.randomUUID().toString().substring(0, 8) + "|" + System.currentTimeMillis() + "|LocationManager.java:getCurrentAddress|location info|{\"locationNull\":" + (finalLocation == null) + ",\"lat\":" + (finalLocation != null ? finalLocation.getLatitude() : 0) + ",\"lng\":" + (finalLocation != null ? finalLocation.getLongitude() : 0) + ",\"provider\":\"" + (finalLocation != null ? finalLocation.getProvider() : "null") + "\"}|hypothesisId:A,B\n");
                fw.close();
            } catch (Exception e) {}
        });
        // #endregion
        if (location == null) {
            return null;
        }

        // 优先使用高德地图API获取地址（在中国更准确）
        // 性能优化：减少等待时间，避免长时间阻塞主线程
        String amapAddress = null;
        try {
            // 在后台线程中调用高德地图API
            java.util.concurrent.Future<String> future = scheduler.submit(() -> {
                return getAddressFromAmap(location.getLongitude(), location.getLatitude());
            });
            // 性能优化：减少等待时间从3秒到1秒，减少主线程阻塞
            amapAddress = future.get(1, TimeUnit.SECONDS);
        } catch (java.util.concurrent.TimeoutException e) {
            // 超时后不等待，直接返回null，让调用方使用Geocoder
            Log.d(TAG, "高德地图API调用超时，将使用Geocoder");
        } catch (Exception e) {
            Log.d(TAG, "高德地图API调用异常（将使用Geocoder）: " + e.getMessage());
        }
        
        // #region agent log
        // 性能优化：文件I/O移到后台线程
        final String finalAmapAddress = amapAddress;
        scheduler.execute(() -> {
            try {
                java.io.File logFile = new java.io.File(context.getFilesDir(), "debug.log");
                java.io.FileWriter fw = new java.io.FileWriter(logFile, true);
                fw.write(java.util.UUID.randomUUID().toString().substring(0, 8) + "|" + System.currentTimeMillis() + "|LocationManager.java:getCurrentAddress|amap result|{\"amapAddress\":\"" + (finalAmapAddress != null ? finalAmapAddress : "null") + "\"}|hypothesisId:A\n");
                fw.close();
            } catch (Exception e) {}
        });
        // #endregion
        
        if (amapAddress != null && !amapAddress.isEmpty()) {
            return amapAddress;
        }

        // 如果高德地图API失败，回退到Android Geocoder
        Geocoder geocoder = new Geocoder(context, Locale.SIMPLIFIED_CHINESE);
        try {
            List<Address> addresses = geocoder.getFromLocation(
                location.getLatitude(), location.getLongitude(), 1);
            // #region agent log
            // 性能优化：文件I/O移到后台线程
            final List<Address> finalAddresses = addresses;
            scheduler.execute(() -> {
                try {
                    java.io.File logFile = new java.io.File(context.getFilesDir(), "debug.log");
                    java.io.FileWriter fw = new java.io.FileWriter(logFile, true);
                    fw.write(java.util.UUID.randomUUID().toString().substring(0, 8) + "|" + System.currentTimeMillis() + "|LocationManager.java:getCurrentAddress|geocoder result|{\"addressesSize\":" + (finalAddresses != null ? finalAddresses.size() : 0) + "}|hypothesisId:C\n");
                    fw.close();
                } catch (Exception e) {}
            });
            // #endregion

            if (addresses != null && addresses.size() > 0) {
                Address address = addresses.get(0);
                String result = formatStreetLine(address);
                
                // 如果formatStreetLine返回null，尝试使用locality（城市）作为后备
                if (result == null) {
                    String locality = address.getLocality();
                    if (locality != null && !locality.isEmpty()) {
                        result = locality;
                    }
                }
                // #region agent log
                // 性能优化：文件I/O移到后台线程
                final String finalResult = result;
                scheduler.execute(() -> {
                    try {
                        java.io.File logFile = new java.io.File(context.getFilesDir(), "debug.log");
                        java.io.FileWriter fw = new java.io.FileWriter(logFile, true);
                        fw.write(java.util.UUID.randomUUID().toString().substring(0, 8) + "|" + System.currentTimeMillis() + "|LocationManager.java:getCurrentAddress|final result|{\"finalAddress\":\"" + (finalResult != null ? finalResult : "null") + "\"}|hypothesisId:D\n");
                        fw.close();
                    } catch (Exception e) {}
                });
                // #endregion
                
                return result;
            }
        } catch (IOException e) {
            Log.e(TAG, "获取地址失败: " + e.getMessage());
        }

        return null;
    }

    /**
     * 使用高德地图API进行逆地理编码
     * @param longitude 经度
     * @param latitude 纬度
     * @return 地址描述（街道+门牌号），如果失败则返回null
     */
    private String getAddressFromAmap(double longitude, double latitude) {
        // 检查API Key是否配置
        if (AMAP_API_KEY == null || AMAP_API_KEY.equals("YOUR_AMAP_API_KEY")) {
            Log.w(TAG, "高德地图API Key未配置，跳过高德地图API调用");
            return null;
        }

        try {
            // 构建请求URL
            String urlStr = AMAP_REGEO_URL + "?key=" + AMAP_API_KEY 
                + "&location=" + longitude + "," + latitude 
                + "&output=json&radius=1000&extensions=base";
            
            Log.d(TAG, "高德地图API请求URL: " + urlStr);
            
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            
            int responseCode = conn.getResponseCode();
            Log.d(TAG, "高德地图API响应码: " + responseCode);
            
            if (responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), "UTF-8"));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();
                
                String responseStr = response.toString();
                Log.d(TAG, "高德地图API响应: " + responseStr);
                
                // 解析JSON响应
                JSONObject jsonResponse = new JSONObject(responseStr);
                String status = jsonResponse.optString("status");
                String info = jsonResponse.optString("info", "");
                
                Log.d(TAG, "高德地图API状态: " + status + ", 信息: " + info);
                
                if ("1".equals(status)) {
                    JSONObject regeocode = jsonResponse.optJSONObject("regeocode");
                    if (regeocode != null) {
                        JSONObject addressComponent = regeocode.optJSONObject("addressComponent");
                        if (addressComponent != null) {
                            // 提取街道和门牌号
                            String street = addressComponent.optString("street", "");
                            String number = addressComponent.optString("number", "");
                            
                            // 处理空数组情况（高德地图返回"[]"表示空）
                            if ("[]".equals(street)) street = "";
                            if ("[]".equals(number)) number = "";
                            
                            Log.d(TAG, "高德地图地址解析 - 街道: " + street + ", 门牌号: " + number);
                            
                            StringBuilder address = new StringBuilder();
                            if (!street.isEmpty() && !street.equals("[]")) {
                                address.append(street);
                                if (!number.isEmpty() && !number.equals("[]")) {
                                    address.append(number);
                                }
                                Log.d(TAG, "高德地图返回地址: " + address.toString());
                                return address.toString();
                            }
                            
                            // 如果没有街道信息，尝试使用township（乡镇/街道）
                            String township = addressComponent.optString("township", "");
                            if ("[]".equals(township)) township = "";
                            if (!township.isEmpty() && !township.equals("[]")) {
                                Log.d(TAG, "高德地图返回乡镇: " + township);
                                return township;
                            }
                            
                            // 如果所有字段都为空，说明坐标不在中国境内，返回null
                            Log.d(TAG, "高德地图返回的地址字段为空，可能不在中国境内");
                        }
                    }
                } else {
                    Log.e(TAG, "高德地图API调用失败 - 状态: " + status + ", 信息: " + info);
                }
            } else {
                // 读取错误响应
                BufferedReader errorReader = new BufferedReader(
                    new InputStreamReader(conn.getErrorStream(), "UTF-8"));
                StringBuilder errorResponse = new StringBuilder();
                String errorLine;
                while ((errorLine = errorReader.readLine()) != null) {
                    errorResponse.append(errorLine);
                }
                errorReader.close();
                Log.e(TAG, "高德地图API HTTP错误响应: " + errorResponse.toString());
            }
            conn.disconnect();
        } catch (Exception e) {
            Log.e(TAG, "调用高德地图API失败", e);
            e.printStackTrace();
        }
        
        return null;
    }

    /**
     * 仅返回街道路名与门牌号，忽略省、市、县等行政区划
     */
    private String formatStreetLine(Address address) {
        String thoroughfare = address.getThoroughfare(); // 路名，如"友好北路"
        String subThoroughfare = address.getSubThoroughfare(); // 门牌号
        String feature = address.getFeatureName(); // 位置名（小区/建筑）

        // 优先尝试获取中文地址：路名+门牌号
        StringBuilder sb = new StringBuilder();
        if (thoroughfare != null && !thoroughfare.isEmpty()) {
            sb.append(thoroughfare);
            if (subThoroughfare != null && !subThoroughfare.isEmpty()) {
                sb.append(subThoroughfare);
            }
            String result = normalizeChinese(sb.toString());
            if (result != null) return result;
        }
        
        // 如果路名+门牌号不可用，尝试使用位置名（feature）
        if (feature != null && !feature.isEmpty()) {
            String result = normalizeChinese(feature);
            if (result != null) return result;
        }
        
        // 如果中文地址都不可用，尝试返回英文路名+门牌号（至少显示街道信息）
        if (thoroughfare != null && !thoroughfare.isEmpty()) {
            StringBuilder enSb = new StringBuilder();
            enSb.append(thoroughfare);
            if (subThoroughfare != null && !subThoroughfare.isEmpty()) {
                enSb.append(" ").append(subThoroughfare);
            }
            return enSb.toString();
        }
        
        // 如果路名也不可用，尝试返回位置名（feature）
        if (feature != null && !feature.isEmpty()) {
            return feature;
        }
        
        // 最后才使用完整地址行，但只返回第一行（通常包含街道信息）
        // 不返回完整地址行，因为那包含省市区信息
        return null;
    }

    private String normalizeChinese(String s) {
        if (s == null) return null;
        // 有中文汉字则直接返回
        if (s.matches(".*[\\p{IsHan}].*")) return s;
        // 非中文则视为不可用
        return null;
    }

    /**
     * 模拟位置更新（用于测试）
     * @param latitude 纬度
     * @param longitude 经度
     */
    public void simulateLocationUpdate(final double latitude, final double longitude) {
        scheduler.schedule(() -> {
            if (locationListener != null) {
                Location mockLocation = new Location("mock_provider");
                mockLocation.setLatitude(latitude);
                mockLocation.setLongitude(longitude);
                mockLocation.setTime(System.currentTimeMillis());

                currentLocation = mockLocation;
                locationListener.onLocationChanged(mockLocation);
            }
        }, 2, TimeUnit.SECONDS);
    }

    /**
     * 释放资源
     */
    public void release() {
        stopLocationUpdates();
        scheduler.shutdown();
    }

    /**
     * 检查位置服务是否已启用
     * @return 是否已启用
     */
    public boolean isLocationEnabled() {
        return isLocationEnabled;
    }
}
