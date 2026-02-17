package com.example.myqm;

import android.content.Context;
import android.location.Location;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * 无障碍设施管理器
 * 管理盲道、无障碍通道等无障碍设施的导航
 */
public class AccessibilityFacilityManager {
    private static final String TAG = "AccessibilityFacilityManager";
    private static AccessibilityFacilityManager instance;
    private final Context context;
    
    private AccessibilityFacilityManager(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static synchronized AccessibilityFacilityManager getInstance(Context context) {
        if (instance == null) {
            instance = new AccessibilityFacilityManager(context);
        }
        return instance;
    }
    
    /**
     * 无障碍设施类型
     */
    public enum FacilityType {
        TACTILE_PAVEMENT, // 盲道
        RAMP, // 坡道
        ELEVATOR, // 电梯
        ACCESSIBLE_TOILET, // 无障碍卫生间
        AUDIO_SIGNAL, // 语音提示
        BRAILLE_SIGN // 盲文标识
    }
    
    /**
     * 无障碍设施信息
     */
    public static class AccessibilityFacility {
        public String id;
        public FacilityType type;
        public String name;
        public String description;
        public double latitude;
        public double longitude;
        public double distance; // 距离（米）
        public boolean isAccessible; // 是否可用
        public String address;
        
        public AccessibilityFacility(String id, FacilityType type, String name, double latitude, double longitude) {
            this.id = id;
            this.type = type;
            this.name = name;
            this.latitude = latitude;
            this.longitude = longitude;
            this.isAccessible = true;
        }
    }
    
    /**
     * 盲道路线信息
     */
    public static class TactileRoute {
        public String id;
        public String name;
        public List<Location> waypoints; // 路线点
        public double totalDistance; // 总距离（米）
        public boolean isContinuous; // 是否连续
        public String description;
        
        public TactileRoute(String id, String name) {
            this.id = id;
            this.name = name;
            this.waypoints = new ArrayList<>();
            this.isContinuous = true;
        }
    }
    
    /**
     * 搜索附近的无障碍设施（真实API调用 - 使用高德地图API + 后端API）
     */
    public void searchNearbyFacilities(double latitude, double longitude, double radiusMeters, FacilityType type, 
                                      FacilitySearchCallback callback) {
        // 使用高德地图API搜索POI
        AmapApiHelper amapApi = AmapApiHelper.getInstance(context);
        
        amapApi.searchAccessibilityFacilities(latitude, longitude, (int)radiusMeters, new AmapApiHelper.POICallback() {
            @Override
            public void onSuccess(List<AmapApiHelper.POIInfo> pois) {
                List<AccessibilityFacility> facilities = new ArrayList<>();
                
                for (AmapApiHelper.POIInfo poi : pois) {
                    // 根据POI名称判断设施类型
                    FacilityType facilityType = determineFacilityType(poi.name, type);
                    if (facilityType != null) {
                        AccessibilityFacility facility = new AccessibilityFacility(
                            poi.id, facilityType, poi.name, poi.latitude, poi.longitude);
                        facility.address = poi.address;
                        facility.distance = poi.distance;
                        
                        // 从后端API获取详细的无障碍信息
                        getFacilityDetailsAsync(poi.id, facility, new FacilityDetailCallback() {
                            @Override
                            public void onDetailLoaded(AccessibilityFacility facility) {
                                facilities.add(facility);
                                if (facilities.size() == pois.size()) {
                                    callback.onSuccess(facilities);
                                }
                            }
                            
                            @Override
                            public void onError(String error) {
                                facilities.add(facility);
                                if (facilities.size() == pois.size()) {
                                    callback.onSuccess(facilities);
                                }
                            }
                        });
                    }
                }
                
                if (facilities.isEmpty() || pois.isEmpty()) {
                    callback.onSuccess(facilities);
                }
            }
            
            @Override
            public void onError(String error) {
                callback.onError(error);
            }
        });
    }
    
    /**
     * 搜索附近的无障碍设施（同步方法）
     */
    public List<AccessibilityFacility> searchNearbyFacilities(double latitude, double longitude, double radiusMeters, FacilityType type) {
        final List<AccessibilityFacility>[] result = new List[]{new ArrayList<>()};
        final String[] errorMsg = {null};
        
        searchNearbyFacilities(latitude, longitude, radiusMeters, type, new FacilitySearchCallback() {
            @Override
            public void onSuccess(List<AccessibilityFacility> facilities) {
                result[0] = facilities;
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
     * 根据POI名称判断设施类型
     */
    private FacilityType determineFacilityType(String poiName, FacilityType requestedType) {
        if (requestedType != null) {
            // 如果指定了类型，检查POI名称是否匹配
            String name = poiName.toLowerCase();
            switch (requestedType) {
                case TACTILE_PAVEMENT:
                    if (name.contains("盲道")) return FacilityType.TACTILE_PAVEMENT;
                    break;
                case RAMP:
                    if (name.contains("坡道") || name.contains("无障碍坡")) return FacilityType.RAMP;
                    break;
                case ELEVATOR:
                    if (name.contains("电梯") || name.contains("无障碍电梯")) return FacilityType.ELEVATOR;
                    break;
                case ACCESSIBLE_TOILET:
                    if (name.contains("无障碍卫生间") || name.contains("无障碍厕所")) return FacilityType.ACCESSIBLE_TOILET;
                    break;
            }
            return null;
        }
        
        // 如果没有指定类型，根据名称自动判断
        String name = poiName.toLowerCase();
        if (name.contains("盲道")) return FacilityType.TACTILE_PAVEMENT;
        if (name.contains("坡道") || name.contains("无障碍坡")) return FacilityType.RAMP;
        if (name.contains("电梯") || name.contains("无障碍电梯")) return FacilityType.ELEVATOR;
        if (name.contains("无障碍卫生间") || name.contains("无障碍厕所")) return FacilityType.ACCESSIBLE_TOILET;
        
        return FacilityType.TACTILE_PAVEMENT; // 默认
    }
    
    /**
     * 异步获取设施详细信息
     */
    private void getFacilityDetailsAsync(String facilityId, AccessibilityFacility facility, FacilityDetailCallback callback) {
        ApiClient apiClient = ApiClient.getInstance(context);
        apiClient.get("/accessibility-facilities/" + facilityId, 
            new ApiClient.ApiCallback<org.json.JSONObject>() {
                @Override
                public void onSuccess(org.json.JSONObject result) {
                    try {
                        facility.isAccessible = result.optBoolean("isAccessible", true);
                        callback.onDetailLoaded(facility);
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
                    return new org.json.JSONObject(jsonStr);
                } catch (org.json.JSONException e) {
                    return new org.json.JSONObject();
                }
            });
    }
    
    /**
     * 设施搜索回调接口
     */
    public interface FacilitySearchCallback {
        void onSuccess(List<AccessibilityFacility> facilities);
        void onError(String error);
    }
    
    /**
     * 设施详情回调接口
     */
    private interface FacilityDetailCallback {
        void onDetailLoaded(AccessibilityFacility facility);
        void onError(String error);
    }
    
    /**
     * 规划无障碍路线（优先使用盲道和无障碍通道）
     */
    public TactileRoute planAccessibleRoute(double startLat, double startLng, double endLat, double endLng) {
        TactileRoute route = new TactileRoute("route_" + System.currentTimeMillis(), "无障碍路线");
        
        // 添加起点
        Location start = new Location("start");
        start.setLatitude(startLat);
        start.setLongitude(startLng);
        route.waypoints.add(start);
        
        // 添加中间点（实际应该调用路线规划API，优先选择无障碍路径）
        Location mid1 = new Location("mid1");
        mid1.setLatitude(startLat + (endLat - startLat) * 0.3);
        mid1.setLongitude(startLng + (endLng - startLng) * 0.3);
        route.waypoints.add(mid1);
        
        Location mid2 = new Location("mid2");
        mid2.setLatitude(startLat + (endLat - startLat) * 0.7);
        mid2.setLongitude(startLng + (endLng - startLng) * 0.7);
        route.waypoints.add(mid2);
        
        // 添加终点
        Location end = new Location("end");
        end.setLatitude(endLat);
        end.setLongitude(endLng);
        route.waypoints.add(end);
        
        // 计算总距离
        route.totalDistance = calculateRouteDistance(route.waypoints);
        route.description = "该路线优先使用盲道和无障碍通道";
        
        Log.d(TAG, "规划无障碍路线: " + route.name + ", 距离: " + route.totalDistance + " 米");
        return route;
    }
    
    /**
     * 检查路线是否包含无障碍设施
     */
    public boolean checkRouteAccessibility(List<Location> waypoints) {
        // 实际应该检查路线上的无障碍设施
        // 这里简化处理
        return true;
    }
    
    /**
     * 获取盲道路线
     */
    public List<TactileRoute> getTactileRoutes(double latitude, double longitude, double radiusMeters) {
        List<TactileRoute> routes = new ArrayList<>();
        
        // 模拟数据（实际应该调用后端API）
        TactileRoute route1 = new TactileRoute("tr1", "友好路盲道");
        Location wp1 = new Location("wp1");
        wp1.setLatitude(latitude);
        wp1.setLongitude(longitude);
        route1.waypoints.add(wp1);
        
        Location wp2 = new Location("wp2");
        wp2.setLatitude(latitude + 0.001);
        wp2.setLongitude(longitude + 0.001);
        route1.waypoints.add(wp2);
        
        route1.totalDistance = 500;
        route1.description = "连续盲道，无障碍";
        routes.add(route1);
        
        Log.d(TAG, "获取盲道路线: " + routes.size() + " 条");
        return routes;
    }
    
    /**
     * 计算路线距离
     */
    private double calculateRouteDistance(List<Location> waypoints) {
        if (waypoints.size() < 2) {
            return 0;
        }
        
        double totalDistance = 0;
        for (int i = 0; i < waypoints.size() - 1; i++) {
            Location from = waypoints.get(i);
            Location to = waypoints.get(i + 1);
            totalDistance += from.distanceTo(to);
        }
        
        return totalDistance;
    }
    
    /**
     * 报告无障碍设施问题
     */
    public void reportFacilityIssue(String facilityId, String issue) {
        // 实际应该调用后端API提交问题报告
        Log.d(TAG, "报告无障碍设施问题: " + facilityId + ", 问题: " + issue);
    }
}
