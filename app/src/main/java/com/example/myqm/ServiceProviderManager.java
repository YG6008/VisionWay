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
 * 一对一服务人员匹配管理器
 * 实现寻找服务人员、佣金管理等功能
 */
public class ServiceProviderManager {
    private static final String TAG = "ServiceProviderManager";
    private static final String PREFS_NAME = "service_provider_prefs";
    private static final String KEY_COMMISSION_RATE = "commission_rate"; // 佣金比例（百分比）
    
    private static ServiceProviderManager instance;
    private final Context context;
    
    private ServiceProviderManager(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static synchronized ServiceProviderManager getInstance(Context context) {
        if (instance == null) {
            instance = new ServiceProviderManager(context);
        }
        return instance;
    }
    
    /**
     * 服务人员信息类
     */
    public static class ServiceProvider {
        public String id;
        public String name;
        public String phone;
        public String serviceType; // 服务类型：导航助手、陪同出行等
        public double rating; // 评分（0-5）
        public int completedOrders; // 完成订单数
        public double pricePerHour; // 每小时价格（元）
        public boolean isAvailable; // 是否可用
        public double distance; // 距离（公里）
        public String location; // 当前位置
        
        public ServiceProvider(String id, String name, String phone, String serviceType, double pricePerHour) {
            this.id = id;
            this.name = name;
            this.phone = phone;
            this.serviceType = serviceType;
            this.pricePerHour = pricePerHour;
            this.rating = 4.5;
            this.completedOrders = 0;
            this.isAvailable = true;
            this.distance = 0;
        }
    }
    
    /**
     * 订单信息类
     */
    public static class Order {
        public String id;
        public String providerId;
        public String providerName;
        public String userId;
        public String serviceType;
        public double price;
        public double commission; // 佣金
        public long startTime;
        public long endTime;
        public String status; // 状态：pending, in_progress, completed, cancelled
        
        public Order(String id, String providerId, String providerName, String userId, String serviceType, double price) {
            this.id = id;
            this.providerId = providerId;
            this.providerName = providerName;
            this.userId = userId;
            this.serviceType = serviceType;
            this.price = price;
            this.commission = calculateCommission(price);
            this.startTime = System.currentTimeMillis();
            this.status = "pending";
        }
    }
    
    /**
     * 搜索附近的服务人员（真实API调用）
     */
    public void searchNearbyProviders(String serviceType, double latitude, double longitude, 
                                       ProviderSearchCallback callback) {
        try {
            JSONObject data = new JSONObject();
            data.put("latitude", latitude);
            data.put("longitude", longitude);
            if (serviceType != null && !serviceType.isEmpty()) {
                data.put("serviceType", serviceType);
            }
            
            ApiClient apiClient = ApiClient.getInstance(context);
            apiClient.post("/service-providers/search", data, new ApiClient.ApiCallback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject result) {
                    try {
                        List<ServiceProvider> providers = new ArrayList<>();
                        JSONArray providersArray = result.getJSONArray("providers");
                        
                        for (int i = 0; i < providersArray.length(); i++) {
                            JSONObject providerJson = providersArray.getJSONObject(i);
                            ServiceProvider provider = new ServiceProvider(
                                providerJson.getString("id"),
                                providerJson.getString("name"),
                                providerJson.getString("phone"),
                                providerJson.getString("serviceType"),
                                providerJson.getDouble("pricePerHour")
                            );
                            provider.rating = providerJson.optDouble("rating", 4.5);
                            provider.completedOrders = providerJson.optInt("completedOrders", 0);
                            provider.isAvailable = providerJson.optBoolean("isAvailable", true);
                            provider.distance = providerJson.optDouble("distance", 0);
                            provider.location = providerJson.optString("location", "");
                            providers.add(provider);
                        }
                        
                        callback.onSuccess(providers);
                    } catch (JSONException e) {
                        Log.e(TAG, "解析服务人员列表失败", e);
                        callback.onError("解析数据失败");
                    }
                }
                
                @Override
                public void onError(String error) {
                    callback.onError(error);
                }
            }, jsonStr -> {
                return new JSONObject(jsonStr);
            });
        } catch (JSONException e) {
            Log.e(TAG, "构建搜索请求失败", e);
            callback.onError("请求格式错误");
        }
    }
    
    /**
     * 搜索附近的服务人员（同步方法，用于兼容旧代码）
     */
    public List<ServiceProvider> searchNearbyProviders(String serviceType, double latitude, double longitude) {
        final List<ServiceProvider>[] result = new List[]{new ArrayList<>()};
        final String[] errorMsg = {null};
        
        searchNearbyProviders(serviceType, latitude, longitude, new ProviderSearchCallback() {
            @Override
            public void onSuccess(List<ServiceProvider> providers) {
                result[0] = providers;
            }
            
            @Override
            public void onError(String error) {
                errorMsg[0] = error;
            }
        });
        
        // 等待异步结果
        long startTime = System.currentTimeMillis();
        while (result[0].isEmpty() && errorMsg[0] == null && (System.currentTimeMillis() - startTime) < 3000) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                break;
            }
        }
        
        return result[0];
    }
    
    /**
     * 服务人员搜索回调接口
     */
    public interface ProviderSearchCallback {
        void onSuccess(List<ServiceProvider> providers);
        void onError(String error);
    }
    
    /**
     * 创建订单
     */
    public Order createOrder(String providerId, String providerName, String userId, String serviceType, double price) {
        String orderId = generateOrderId();
        Order order = new Order(orderId, providerId, providerName, userId, serviceType, price);
        
        // 保存订单（实际应该调用后端API）
        saveOrder(order);
        
        Log.d(TAG, "创建订单: " + orderId + ", 佣金: " + order.commission);
        return order;
    }
    
    /**
     * 完成订单
     */
    public void completeOrder(String orderId) {
        Order order = getOrder(orderId);
        if (order != null) {
            order.status = "completed";
            order.endTime = System.currentTimeMillis();
            saveOrder(order);
            Log.d(TAG, "订单完成: " + orderId + ", 佣金: " + order.commission);
        }
    }
    
    /**
     * 取消订单
     */
    public void cancelOrder(String orderId) {
        Order order = getOrder(orderId);
        if (order != null) {
            order.status = "cancelled";
            saveOrder(order);
            Log.d(TAG, "订单取消: " + orderId);
        }
    }
    
    /**
     * 获取订单列表
     */
    public List<Order> getOrders(String userId) {
        // 实际应该从服务器获取
        List<Order> orders = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        // 这里简化处理，实际应该从数据库或服务器获取
        return orders;
    }
    
    /**
     * 计算佣金
     */
    private static double calculateCommission(double price) {
        double commissionRate = 0.15; // 默认佣金比例15%
        return price * commissionRate;
    }
    
    /**
     * 获取佣金比例
     */
    public double getCommissionRate() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return Double.longBitsToDouble(prefs.getLong(KEY_COMMISSION_RATE, Double.doubleToLongBits(0.15)));
    }
    
    /**
     * 设置佣金比例
     */
    public void setCommissionRate(double rate) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putLong(KEY_COMMISSION_RATE, Double.doubleToLongBits(rate)).apply();
    }
    
    /**
     * 保存订单
     */
    private void saveOrder(Order order) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
            .putString("order_" + order.id + "_providerId", order.providerId)
            .putString("order_" + order.id + "_status", order.status)
            .putLong("order_" + order.id + "_startTime", order.startTime)
            .putLong("order_" + order.id + "_endTime", order.endTime)
            .putLong("order_" + order.id + "_price", Double.doubleToLongBits(order.price))
            .putLong("order_" + order.id + "_commission", Double.doubleToLongBits(order.commission))
            .apply();
    }
    
    /**
     * 获取订单
     */
    private Order getOrder(String orderId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String providerId = prefs.getString("order_" + orderId + "_providerId", null);
        if (providerId == null) {
            return null;
        }
        
        // 简化实现，实际应该从数据库获取完整信息
        return null;
    }
    
    /**
     * 生成订单ID
     */
    private String generateOrderId() {
        return "order_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 10000);
    }
}
