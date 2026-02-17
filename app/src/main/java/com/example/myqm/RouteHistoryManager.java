package com.example.myqm;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 历史路线记录管理器
 * 管理用户的导航历史记录
 */
public class RouteHistoryManager {
    private static final String TAG = "RouteHistoryManager";
    private static final String PREFS_NAME = "route_history_prefs";
    private static final String KEY_HISTORY = "history";
    private static final int MAX_HISTORY_COUNT = 50; // 最大保存记录数
    
    private static RouteHistoryManager instance;
    private final Context context;
    
    private RouteHistoryManager(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static synchronized RouteHistoryManager getInstance(Context context) {
        if (instance == null) {
            instance = new RouteHistoryManager(context);
        }
        return instance;
    }
    
    /**
     * 历史路线记录
     */
    public static class RouteHistory {
        public String id;
        public String startAddress;
        public String endAddress;
        public double startLatitude;
        public double startLongitude;
        public double endLatitude;
        public double endLongitude;
        public String routeMode; // 路线模式：walking, driving, transit
        public double distance; // 距离（米）
        public long duration; // 耗时（秒）
        public long timestamp; // 时间戳
        public boolean isCompleted; // 是否完成
        
        public RouteHistory(String id, String startAddress, String endAddress) {
            this.id = id;
            this.startAddress = startAddress;
            this.endAddress = endAddress;
            this.timestamp = System.currentTimeMillis();
            this.isCompleted = false;
        }
        
        public JSONObject toJson() throws JSONException {
            JSONObject json = new JSONObject();
            json.put("id", id);
            json.put("startAddress", startAddress);
            json.put("endAddress", endAddress);
            json.put("startLatitude", startLatitude);
            json.put("startLongitude", startLongitude);
            json.put("endLatitude", endLatitude);
            json.put("endLongitude", endLongitude);
            json.put("routeMode", routeMode);
            json.put("distance", distance);
            json.put("duration", duration);
            json.put("timestamp", timestamp);
            json.put("isCompleted", isCompleted);
            return json;
        }
        
        public static RouteHistory fromJson(JSONObject json) throws JSONException {
            RouteHistory history = new RouteHistory(
                json.getString("id"),
                json.getString("startAddress"),
                json.getString("endAddress")
            );
            history.startLatitude = json.optDouble("startLatitude", 0);
            history.startLongitude = json.optDouble("startLongitude", 0);
            history.endLatitude = json.optDouble("endLatitude", 0);
            history.endLongitude = json.optDouble("endLongitude", 0);
            history.routeMode = json.optString("routeMode", "walking");
            history.distance = json.optDouble("distance", 0);
            history.duration = json.optLong("duration", 0);
            history.timestamp = json.optLong("timestamp", System.currentTimeMillis());
            history.isCompleted = json.optBoolean("isCompleted", false);
            return history;
        }
    }
    
    /**
     * 添加历史记录
     */
    public void addHistory(String startAddress, String endAddress, double startLat, double startLng,
                          double endLat, double endLng, String routeMode, double distance, long duration) {
        String id = generateHistoryId();
        RouteHistory history = new RouteHistory(id, startAddress, endAddress);
        history.startLatitude = startLat;
        history.startLongitude = startLng;
        history.endLatitude = endLat;
        history.endLongitude = endLng;
        history.routeMode = routeMode;
        history.distance = distance;
        history.duration = duration;
        history.isCompleted = true;
        
        List<RouteHistory> histories = getAllHistories();
        histories.add(0, history); // 添加到开头
        
        // 限制最大记录数
        if (histories.size() > MAX_HISTORY_COUNT) {
            histories = histories.subList(0, MAX_HISTORY_COUNT);
        }
        
        saveHistories(histories);
        Log.d(TAG, "添加历史记录: " + startAddress + " -> " + endAddress);
    }
    
    /**
     * 获取所有历史记录
     */
    public List<RouteHistory> getAllHistories() {
        List<RouteHistory> histories = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String historyJson = prefs.getString(KEY_HISTORY, "[]");
        
        try {
            JSONArray jsonArray = new JSONArray(historyJson);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject json = jsonArray.getJSONObject(i);
                histories.add(RouteHistory.fromJson(json));
            }
        } catch (JSONException e) {
            Log.e(TAG, "解析历史记录失败", e);
        }
        
        return histories;
    }
    
    /**
     * 删除历史记录
     */
    public boolean deleteHistory(String id) {
        List<RouteHistory> histories = getAllHistories();
        boolean removed = histories.removeIf(history -> history.id.equals(id));
        
        if (removed) {
            saveHistories(histories);
            Log.d(TAG, "删除历史记录: " + id);
        }
        
        return removed;
    }
    
    /**
     * 清空所有历史记录
     */
    public void clearAllHistories() {
        saveHistories(new ArrayList<>());
        Log.d(TAG, "清空所有历史记录");
    }
    
    /**
     * 根据起点或终点搜索历史记录
     */
    public List<RouteHistory> searchHistories(String keyword) {
        List<RouteHistory> allHistories = getAllHistories();
        List<RouteHistory> results = new ArrayList<>();
        
        keyword = keyword.toLowerCase();
        for (RouteHistory history : allHistories) {
            if (history.startAddress.toLowerCase().contains(keyword) ||
                history.endAddress.toLowerCase().contains(keyword)) {
                results.add(history);
            }
        }
        
        return results;
    }
    
    /**
     * 保存历史记录列表
     */
    private void saveHistories(List<RouteHistory> histories) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONArray jsonArray = new JSONArray();
        
        try {
            for (RouteHistory history : histories) {
                jsonArray.put(history.toJson());
            }
        } catch (JSONException e) {
            Log.e(TAG, "保存历史记录失败", e);
            return;
        }
        
        prefs.edit().putString(KEY_HISTORY, jsonArray.toString()).apply();
    }
    
    /**
     * 生成历史记录ID
     */
    private String generateHistoryId() {
        return "history_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 10000);
    }
}
