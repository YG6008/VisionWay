package com.example.myqm;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 收藏地点管理器
 * 管理用户收藏的常用地点
 */
public class FavoriteLocationManager {
    private static final String TAG = "FavoriteLocationManager";
    private static final String PREFS_NAME = "favorite_location_prefs";
    private static final String KEY_FAVORITES = "favorites";
    
    private static FavoriteLocationManager instance;
    private final Context context;
    
    private FavoriteLocationManager(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static synchronized FavoriteLocationManager getInstance(Context context) {
        if (instance == null) {
            instance = new FavoriteLocationManager(context);
        }
        return instance;
    }
    
    /**
     * 收藏地点信息
     */
    public static class FavoriteLocation {
        public String id;
        public String name;
        public String address;
        public double latitude;
        public double longitude;
        public String category; // 分类：家、公司、医院、商场等
        public long createTime;
        
        public FavoriteLocation(String id, String name, String address, double latitude, double longitude) {
            this.id = id;
            this.name = name;
            this.address = address;
            this.latitude = latitude;
            this.longitude = longitude;
            this.category = "其他";
            this.createTime = System.currentTimeMillis();
        }
        
        public JSONObject toJson() throws JSONException {
            JSONObject json = new JSONObject();
            json.put("id", id);
            json.put("name", name);
            json.put("address", address);
            json.put("latitude", latitude);
            json.put("longitude", longitude);
            json.put("category", category);
            json.put("createTime", createTime);
            return json;
        }
        
        public static FavoriteLocation fromJson(JSONObject json) throws JSONException {
            FavoriteLocation location = new FavoriteLocation(
                json.getString("id"),
                json.getString("name"),
                json.getString("address"),
                json.getDouble("latitude"),
                json.getDouble("longitude")
            );
            location.category = json.optString("category", "其他");
            location.createTime = json.optLong("createTime", System.currentTimeMillis());
            return location;
        }
    }
    
    /**
     * 添加收藏地点
     */
    public boolean addFavoriteLocation(String name, String address, double latitude, double longitude, String category) {
        String id = generateLocationId(name, latitude, longitude);
        
        // 检查是否已存在
        if (isFavorite(id)) {
            Log.w(TAG, "地点已收藏: " + name);
            return false;
        }
        
        FavoriteLocation location = new FavoriteLocation(id, name, address, latitude, longitude);
        location.category = category != null ? category : "其他";
        
        List<FavoriteLocation> favorites = getAllFavorites();
        favorites.add(location);
        saveFavorites(favorites);
        
        Log.d(TAG, "添加收藏地点: " + name);
        return true;
    }
    
    /**
     * 移除收藏地点
     */
    public boolean removeFavoriteLocation(String id) {
        List<FavoriteLocation> favorites = getAllFavorites();
        boolean removed = favorites.removeIf(loc -> loc.id.equals(id));
        
        if (removed) {
            saveFavorites(favorites);
            Log.d(TAG, "移除收藏地点: " + id);
        }
        
        return removed;
    }
    
    /**
     * 获取所有收藏地点
     */
    public List<FavoriteLocation> getAllFavorites() {
        List<FavoriteLocation> favorites = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String favoritesJson = prefs.getString(KEY_FAVORITES, "[]");
        
        try {
            JSONArray jsonArray = new JSONArray(favoritesJson);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject json = jsonArray.getJSONObject(i);
                favorites.add(FavoriteLocation.fromJson(json));
            }
        } catch (JSONException e) {
            Log.e(TAG, "解析收藏地点失败", e);
        }
        
        return favorites;
    }
    
    /**
     * 根据分类获取收藏地点
     */
    public List<FavoriteLocation> getFavoritesByCategory(String category) {
        List<FavoriteLocation> allFavorites = getAllFavorites();
        List<FavoriteLocation> filtered = new ArrayList<>();
        
        for (FavoriteLocation location : allFavorites) {
            if (location.category.equals(category)) {
                filtered.add(location);
            }
        }
        
        return filtered;
    }
    
    /**
     * 检查地点是否已收藏
     */
    public boolean isFavorite(String id) {
        List<FavoriteLocation> favorites = getAllFavorites();
        for (FavoriteLocation location : favorites) {
            if (location.id.equals(id)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * 更新收藏地点信息
     */
    public boolean updateFavoriteLocation(String id, String name, String address, String category) {
        List<FavoriteLocation> favorites = getAllFavorites();
        
        for (FavoriteLocation location : favorites) {
            if (location.id.equals(id)) {
                if (name != null) location.name = name;
                if (address != null) location.address = address;
                if (category != null) location.category = category;
                
                saveFavorites(favorites);
                Log.d(TAG, "更新收藏地点: " + id);
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * 保存收藏地点列表
     */
    private void saveFavorites(List<FavoriteLocation> favorites) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        JSONArray jsonArray = new JSONArray();
        
        try {
            for (FavoriteLocation location : favorites) {
                jsonArray.put(location.toJson());
            }
        } catch (JSONException e) {
            Log.e(TAG, "保存收藏地点失败", e);
            return;
        }
        
        prefs.edit().putString(KEY_FAVORITES, jsonArray.toString()).apply();
    }
    
    /**
     * 生成地点ID
     */
    private String generateLocationId(String name, double latitude, double longitude) {
        return "fav_" + name.hashCode() + "_" + (int)(latitude * 1000) + "_" + (int)(longitude * 1000);
    }
}
