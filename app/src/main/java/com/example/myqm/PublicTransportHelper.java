package com.example.myqm;

import android.content.Context;
import android.util.Log;

import org.json.JSONObject;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/**
 * 公共交通无障碍信息助手
 * 提供公交、地铁等公共交通的无障碍设施信息
 */
public class PublicTransportHelper {
    private static final String TAG = "PublicTransportHelper";
    private static PublicTransportHelper instance;
    private final Context context;
    
    private PublicTransportHelper(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static synchronized PublicTransportHelper getInstance(Context context) {
        if (instance == null) {
            instance = new PublicTransportHelper(context);
        }
        return instance;
    }
    
    /**
     * 公交站点无障碍信息
     */
    public static class BusStopInfo {
        public String stopId;
        public String stopName;
        public double latitude; // 纬度
        public double longitude; // 经度
        public double distance; // 距离（米）
        public boolean hasElevator; // 是否有电梯
        public boolean hasRamp; // 是否有坡道
        public boolean hasAudioAnnouncement; // 是否有语音播报
        public boolean hasBrailleSign; // 是否有盲文标识
        public String accessibilityLevel; // 无障碍等级：excellent, good, fair, poor
        
        public BusStopInfo(String stopId, String stopName) {
            this.stopId = stopId;
            this.stopName = stopName;
            this.latitude = 0;
            this.longitude = 0;
            this.distance = 0;
            this.hasElevator = false;
            this.hasRamp = false;
            this.hasAudioAnnouncement = false;
            this.hasBrailleSign = false;
            this.accessibilityLevel = "fair";
        }
    }
    
    /**
     * 地铁站无障碍信息
     */
    public static class MetroStationInfo {
        public String stationId;
        public String stationName;
        public String lineName; // 线路名称
        public double latitude; // 纬度
        public double longitude; // 经度
        public double distance; // 距离（米）
        public boolean hasElevator; // 是否有电梯
        public boolean hasEscalator; // 是否有扶梯
        public boolean hasRamp; // 是否有坡道
        public boolean hasAudioAnnouncement; // 是否有语音播报
        public boolean hasBrailleSign; // 是否有盲文标识
        public boolean hasTactileGuidance; // 是否有盲道
        public String accessibilityLevel; // 无障碍等级
        
        public MetroStationInfo(String stationId, String stationName, String lineName) {
            this.stationId = stationId;
            this.stationName = stationName;
            this.lineName = lineName;
            this.latitude = 0;
            this.longitude = 0;
            this.distance = 0;
            this.hasElevator = false;
            this.hasEscalator = false;
            this.hasRamp = false;
            this.hasAudioAnnouncement = false;
            this.hasBrailleSign = false;
            this.hasTactileGuidance = false;
            this.accessibilityLevel = "fair";
        }
    }
    
    /**
     * 查询公交站点无障碍信息
     */
    public BusStopInfo getBusStopAccessibilityInfo(String stopId) {
        // 实际应该调用后端API或本地数据库
        BusStopInfo info = new BusStopInfo(stopId, "示例站点");
        info.hasElevator = true;
        info.hasRamp = true;
        info.hasAudioAnnouncement = true;
        info.hasBrailleSign = true;
        info.accessibilityLevel = "excellent";
        
        Log.d(TAG, "查询公交站点无障碍信息: " + stopId);
        return info;
    }
    
    /**
     * 查询地铁站无障碍信息
     */
    public MetroStationInfo getMetroStationAccessibilityInfo(String stationId) {
        // 实际应该调用后端API或本地数据库
        MetroStationInfo info = new MetroStationInfo(stationId, "示例地铁站", "1号线");
        info.hasElevator = true;
        info.hasEscalator = true;
        info.hasRamp = true;
        info.hasAudioAnnouncement = true;
        info.hasBrailleSign = true;
        info.hasTactileGuidance = true;
        info.accessibilityLevel = "excellent";
        
        Log.d(TAG, "查询地铁站无障碍信息: " + stationId);
        return info;
    }
    
    /**
     * 搜索附近的无障碍公交站点（真实API调用 - 使用高德地图API）
     */
    public void searchNearbyAccessibleBusStops(double latitude, double longitude, double radiusKm, 
                                               BusStopCallback callback) {
        AmapApiHelper amapApi = AmapApiHelper.getInstance(context);
        int radiusMeters = (int)(radiusKm * 1000);
        
        amapApi.searchBusStops(latitude, longitude, radiusMeters, new AmapApiHelper.POICallback() {
            @Override
            public void onSuccess(List<AmapApiHelper.POIInfo> pois) {
                // 调用后端API获取无障碍信息
                List<BusStopInfo> stops = new ArrayList<>();
                
                for (AmapApiHelper.POIInfo poi : pois) {
                    BusStopInfo stop = new BusStopInfo(poi.id, poi.name);
                    stop.latitude = poi.latitude;
                    stop.longitude = poi.longitude;
                    stop.distance = poi.distance;
                    
                    // 从后端API获取详细的无障碍信息
                    getBusStopAccessibilityInfoAsync(poi.id, stop, new AccessibilityInfoCallback() {
                        @Override
                        public void onInfoLoaded(BusStopInfo stopInfo) {
                            stops.add(stopInfo);
                            if (stops.size() == pois.size()) {
                                callback.onSuccess(stops);
                            }
                        }
                        
                        @Override
                        public void onError(String error) {
                            // 即使获取详细信息失败，也添加基本信息
                            stops.add(stop);
                            if (stops.size() == pois.size()) {
                                callback.onSuccess(stops);
                            }
                        }
                    });
                }
                
                if (pois.isEmpty()) {
                    callback.onSuccess(stops);
                }
            }
            
            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }
    
    /**
     * 搜索附近的无障碍公交站点（同步方法）
     */
    public List<BusStopInfo> searchNearbyAccessibleBusStops(double latitude, double longitude, double radiusKm) {
        final List<BusStopInfo>[] result = new List[]{new ArrayList<>()};
        final String[] errorMsg = {null};
        
        searchNearbyAccessibleBusStops(latitude, longitude, radiusKm, new BusStopCallback() {
            @Override
            public void onSuccess(List<BusStopInfo> stops) {
                result[0] = stops;
            }
            
            @Override
            public void onError(String error) {
                errorMsg[0] = error;
            }
        });
        
        // 等待异步结果
        long startTime = System.currentTimeMillis();
        while (result[0].isEmpty() && errorMsg[0] == null && (System.currentTimeMillis() - startTime) < 5000) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                break;
            }
        }
        
        return result[0];
    }
    
    /**
     * 异步获取公交站点无障碍信息
     */
    private void getBusStopAccessibilityInfoAsync(String stopId, BusStopInfo stop, AccessibilityInfoCallback callback) {
        ApiClient apiClient = ApiClient.getInstance(context);
        apiClient.get("/public-transport/bus-stop/" + stopId + "/accessibility", 
            new ApiClient.ApiCallback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject result) {
                    try {
                        stop.hasElevator = result.optBoolean("hasElevator", false);
                        stop.hasRamp = result.optBoolean("hasRamp", false);
                        stop.hasAudioAnnouncement = result.optBoolean("hasAudioAnnouncement", false);
                        stop.hasBrailleSign = result.optBoolean("hasBrailleSign", false);
                        stop.accessibilityLevel = result.optString("accessibilityLevel", "fair");
                        callback.onInfoLoaded(stop);
                    } catch (Exception e) {
                        callback.onError(e.getMessage());
                    }
                }
                
                @Override
                public void onError(String error) {
                    callback.onError(error);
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
     * 公交站点回调接口
     */
    public interface BusStopCallback {
        void onSuccess(List<BusStopInfo> stops);
        void onError(String error);
    }
    
    /**
     * 无障碍信息回调接口
     */
    private interface AccessibilityInfoCallback {
        void onInfoLoaded(BusStopInfo stopInfo);
        void onError(String error);
    }
    
    /**
     * 搜索附近的无障碍地铁站
     */
    public List<MetroStationInfo> searchNearbyAccessibleMetroStations(double latitude, double longitude, double radiusKm) {
        List<MetroStationInfo> stations = new ArrayList<>();
        
        // 模拟数据（实际应该调用后端API）
        MetroStationInfo station1 = new MetroStationInfo("ms1", "友好路站", "1号线");
        station1.hasElevator = true;
        station1.hasEscalator = true;
        station1.hasAudioAnnouncement = true;
        station1.hasTactileGuidance = true;
        station1.accessibilityLevel = "excellent";
        stations.add(station1);
        
        MetroStationInfo station2 = new MetroStationInfo("ms2", "人民路站", "1号线");
        station2.hasElevator = true;
        station2.hasRamp = true;
        station2.hasAudioAnnouncement = true;
        station2.accessibilityLevel = "good";
        stations.add(station2);
        
        Log.d(TAG, "搜索附近无障碍地铁站: " + stations.size() + " 个");
        return stations;
    }
    
    /**
     * 获取公交线路无障碍信息
     */
    public String getBusLineAccessibilityInfo(String lineNumber) {
        // 实际应该调用后端API
        return "该线路配备语音播报系统和无障碍设施";
    }
    
    /**
     * 获取地铁线路无障碍信息
     */
    public String getMetroLineAccessibilityInfo(String lineNumber) {
        // 实际应该调用后端API
        return "该线路所有站点均配备无障碍设施和语音播报系统";
    }
}
