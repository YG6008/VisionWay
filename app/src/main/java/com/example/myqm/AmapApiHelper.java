package com.example.myqm;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 高德地图API助手
 * 使用高德地图API获取真实的POI、公交、地铁等数据
 */
public class AmapApiHelper {
    private static final String TAG = "AmapApiHelper";
    private static final String AMAP_API_KEY = "84a3fff0f23877094118d6db9c5da8d1"; // 高德地图API Key
    private static final String AMAP_BASE_URL = "https://restapi.amap.com/v3";
    
    private static AmapApiHelper instance;
    private final Context context;
    private final ExecutorService executor;
    
    private AmapApiHelper(Context context) {
        this.context = context.getApplicationContext();
        this.executor = Executors.newCachedThreadPool();
    }
    
    public static synchronized AmapApiHelper getInstance(Context context) {
        if (instance == null) {
            instance = new AmapApiHelper(context);
        }
        return instance;
    }
    
    /**
     * POI信息类
     */
    public static class POIInfo {
        public String id;
        public String name;
        public String address;
        public double latitude;
        public double longitude;
        public String type; // POI类型
        public double distance; // 距离（米）
        
        public POIInfo(String id, String name, String address, double latitude, double longitude) {
            this.id = id;
            this.name = name;
            this.address = address;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }
    
    /**
     * 搜索附近POI（真实API调用）
     */
    public void searchNearbyPOI(double latitude, double longitude, String keywords, int radius, 
                                POICallback callback) {
        CompletableFuture.runAsync(() -> {
            try {
                String urlStr = AMAP_BASE_URL + "/place/around" +
                    "?key=" + AMAP_API_KEY +
                    "&location=" + longitude + "," + latitude +
                    "&keywords=" + java.net.URLEncoder.encode(keywords, "UTF-8") +
                    "&radius=" + radius +
                    "&output=json";
                
                URL url = new URL(urlStr);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                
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
                    
                    List<POIInfo> pois = parsePOIResponse(response.toString());
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        callback.onSuccess(pois);
                    });
                } else {
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                        callback.onError("API请求失败: " + responseCode);
                    });
                }
                conn.disconnect();
            } catch (Exception e) {
                Log.e(TAG, "搜索POI失败", e);
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    callback.onError("网络错误: " + e.getMessage());
                });
            }
        }, executor);
    }
    
    /**
     * 搜索公交站点（真实API调用）
     */
    public void searchBusStops(double latitude, double longitude, int radius, POICallback callback) {
        searchNearbyPOI(latitude, longitude, "公交站", radius, callback);
    }
    
    /**
     * 搜索地铁站（真实API调用）
     */
    public void searchMetroStations(double latitude, double longitude, int radius, POICallback callback) {
        searchNearbyPOI(latitude, longitude, "地铁站", radius, callback);
    }
    
    /**
     * 搜索无障碍设施（真实API调用）
     */
    public void searchAccessibilityFacilities(double latitude, double longitude, int radius, POICallback callback) {
        // 搜索多个关键词
        String keywords = "无障碍|盲道|坡道|无障碍卫生间|无障碍电梯";
        searchNearbyPOI(latitude, longitude, keywords, radius, callback);
    }
    
    /**
     * 解析POI响应
     */
    private List<POIInfo> parsePOIResponse(String jsonStr) {
        List<POIInfo> pois = new ArrayList<>();
        try {
            JSONObject json = new JSONObject(jsonStr);
            String status = json.optString("status");
            if ("1".equals(status)) {
                JSONArray poisArray = json.optJSONArray("pois");
                if (poisArray != null) {
                    for (int i = 0; i < poisArray.length(); i++) {
                        JSONObject poiJson = poisArray.getJSONObject(i);
                        String id = poiJson.optString("id");
                        String name = poiJson.optString("name");
                        String address = poiJson.optString("address");
                        String location = poiJson.optString("location"); // "经度,纬度"
                        
                        if (location != null && location.contains(",")) {
                            String[] loc = location.split(",");
                            double longitude = Double.parseDouble(loc[0]);
                            double latitude = Double.parseDouble(loc[1]);
                            
                            POIInfo poi = new POIInfo(id, name, address, latitude, longitude);
                            String distance = poiJson.optString("distance");
                            if (!distance.isEmpty()) {
                                poi.distance = Double.parseDouble(distance);
                            }
                            pois.add(poi);
                        }
                    }
                }
            }
        } catch (JSONException e) {
            Log.e(TAG, "解析POI响应失败", e);
        }
        return pois;
    }
    
    /**
     * POI回调接口
     */
    public interface POICallback {
        void onSuccess(List<POIInfo> pois);
        void onError(String error);
    }
}
