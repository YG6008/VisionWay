package com.example.myqm;

import android.content.Context;
import android.location.Location;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.List;

/**
 * 实时语音导航助手
 * 在导航过程中提供语音播报（类似高德地图）
 */
public class VoiceNavigationHelper {
    private static final String TAG = "VoiceNavigationHelper";
    private static VoiceNavigationHelper instance;
    private final Context context;
    private TtsHelper ttsHelper;
    private boolean isNavigating = false;
    private RouteManager.Route currentRoute;
    private int currentStepIndex = 0; // 当前步骤索引
    private long lastAnnouncementTime = 0; // 上次播报时间
    private static final long MIN_ANNOUNCEMENT_INTERVAL = 3000; // 最小播报间隔3秒
    private static final double TURN_DISTANCE_THRESHOLD = 50.0; // 转弯提醒距离阈值（米）
    private static final double DEVIATION_THRESHOLD = 30.0; // 偏航检测阈值（米）
    private Handler handler;
    private Location lastValidLocation; // 上次有效位置（用于偏航检测）
    
    private VoiceNavigationHelper(Context context) {
        this.context = context.getApplicationContext();
        this.ttsHelper = TtsHelper.getInstance(context);
        this.handler = new Handler(Looper.getMainLooper());
    }
    
    public static synchronized VoiceNavigationHelper getInstance(Context context) {
        if (instance == null) {
            instance = new VoiceNavigationHelper(context);
        }
        return instance;
    }
    
    /**
     * 开始导航（不播报距离和时间，由调用者播报）
     */
    public void startNavigation(RouteManager.Route route) {
        if (isNavigating) {
            Log.w(TAG, "导航已在进行中，停止当前导航");
            stopNavigation();
        }
        
        if (route == null || route.getSteps() == null || route.getSteps().isEmpty()) {
            Log.e(TAG, "路线数据无效，无法开始导航");
            return;
        }
        
        isNavigating = true;
        currentRoute = route;
        currentStepIndex = 0;
        lastAnnouncementTime = 0;
        
        Log.d(TAG, "开始导航，路线步骤数: " + route.getSteps().size());
    }
    
    /**
     * 停止导航
     */
    public void stopNavigation() {
        if (!isNavigating) {
            return;
        }
        
        isNavigating = false;
        currentRoute = null;
        currentStepIndex = 0;
        lastValidLocation = null;
        handler.removeCallbacksAndMessages(null);
        ttsHelper.stop();
        
        Log.d(TAG, "停止导航");
    }
    
    /**
     * 更新导航位置（实时语音提醒）
     * 当用户位置变化时调用，根据距离和位置智能播报（参考高德地图）
     */
    public void updateNavigation(Location currentLocation) {
        if (!isNavigating || currentRoute == null || currentLocation == null) {
            return;
        }
        
        List<RouteManager.RouteStep> steps = currentRoute.getSteps();
        if (steps == null || steps.isEmpty()) {
            return;
        }
        
        // 防止频繁播报
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastAnnouncementTime < MIN_ANNOUNCEMENT_INTERVAL) {
            return;
        }
        
        // 偏航检测（参考高德地图）
        if (lastValidLocation != null) {
            double deviation = checkRouteDeviation(currentLocation, steps);
            if (deviation > DEVIATION_THRESHOLD) {
                // 检测到偏航，播报偏航提示
                announceRouteDeviation();
                lastAnnouncementTime = currentTime;
                lastValidLocation = currentLocation;
                return;
            }
        }
        lastValidLocation = currentLocation;
        
        // 找到当前应该执行的步骤
        int stepIndex = findCurrentStepIndex(currentLocation, steps);
        if (stepIndex >= 0 && stepIndex < steps.size()) {
            RouteManager.RouteStep currentStep = steps.get(stepIndex);
            
            // 计算到下一步的距离
            double distanceToNext = calculateDistanceToStep(currentLocation, currentStep);
            
            // 根据距离决定是否播报（参考高德地图的播报逻辑）
            if (distanceToNext <= TURN_DISTANCE_THRESHOLD && stepIndex != currentStepIndex) {
                // 更新当前步骤索引
                currentStepIndex = stepIndex;
                lastAnnouncementTime = currentTime;
                
                // 格式化并播报指令（类似高德地图）
                String instruction = formatInstruction(currentStep, distanceToNext);
                ttsHelper.speak(instruction);
                Log.d(TAG, "实时播报: " + instruction + " (距离: " + (int)distanceToNext + "米)");
            } else if (distanceToNext <= 10 && stepIndex == currentStepIndex) {
                // 非常接近转弯点，再次提醒
                String instruction = formatInstruction(currentStep, distanceToNext);
                ttsHelper.speak(instruction);
                lastAnnouncementTime = currentTime;
                Log.d(TAG, "接近转弯点提醒: " + instruction);
            }
        }
    }
    
    /**
     * 检查是否偏离路线（参考高德地图的偏航检测）
     */
    private double checkRouteDeviation(Location currentLocation, List<RouteManager.RouteStep> steps) {
        if (currentLocation == null || steps == null || steps.isEmpty()) {
            return 0.0;
        }
        
        // 找到最近的路线点
        double minDistance = Double.MAX_VALUE;
        for (RouteManager.RouteStep step : steps) {
            if (step.getEndLat() != 0 && step.getEndLng() != 0) {
                Location stepLocation = new Location("step");
                stepLocation.setLatitude(step.getEndLat());
                stepLocation.setLongitude(step.getEndLng());
                double distance = currentLocation.distanceTo(stepLocation);
                if (distance < minDistance) {
                    minDistance = distance;
                }
            }
        }
        
        return minDistance;
    }
    
    /**
     * 格式化导航指令（类似高德地图的格式）
     */
    private String formatInstruction(RouteManager.RouteStep step, double distance) {
        if (step == null) {
            return "";
        }
        
        String instruction = step.getInstructions();
        if (instruction == null || instruction.isEmpty()) {
            return "";
        }
        
        // 清理HTML标签，但保留"沿"、"向"、"行驶"等完整表述
        instruction = instruction.replaceAll("<[^>]+>", "").trim();
        
        // 获取步骤的距离信息
        String stepDistance = step.getDistance();
        if (stepDistance != null && !stepDistance.isEmpty()) {
            // 提取距离数值（去掉"米"）
            String distanceValue = stepDistance.replace("米", "").trim();
            
            // 检查指令是否已经包含完整格式
            // 如果已经包含"沿"和"方向"和距离，说明格式已经完整
            if (!(instruction.contains("沿") && instruction.contains("方向") && 
                  (instruction.contains(distanceValue) || instruction.contains("米")))) {
                // 提取方向信息（如"东北"、"东南"等）
                String direction = null;
                String[] directions = {"东北", "东南", "西北", "西南", "东", "南", "西", "北"};
                for (String dir : directions) {
                    if (instruction.contains(dir)) {
                        direction = dir;
                        break;
                    }
                }
                
                // 提取动作和转向信息
                String action = instruction.contains("步行") ? "步行" : 
                               (instruction.contains("行驶") ? "行驶" : "步行");
                
                String turn = "";
                if (instruction.contains("右转")) {
                    turn = "右转";
                } else if (instruction.contains("左转")) {
                    turn = "左转";
                } else if (instruction.contains("直行")) {
                    turn = "直行";
                } else if (instruction.contains("左前方")) {
                    turn = "左前方";
                } else if (instruction.contains("右前方")) {
                    turn = "右前方";
                } else {
                    // 尝试从原始指令中提取转向信息
                    String remaining = instruction;
                    if (direction != null) {
                        remaining = remaining.replace(direction, "");
                    }
                    remaining = remaining.replace("沿", "").replace("向", "").replace("方向", "")
                                         .replace("步行", "").replace("行驶", "").replace(distanceValue, "")
                                         .replace("米", "").trim();
                    if (!remaining.isEmpty()) {
                        turn = remaining;
                    }
                }
                
                // 构建完整格式：沿XX方向步行XX米XX转
                StringBuilder result = new StringBuilder();
                if (direction != null) {
                    result.append("沿").append(direction).append("方向");
                } else {
                    result.append("沿");
                }
                
                result.append(action).append(distanceValue).append("米");
                
                if (!turn.isEmpty()) {
                    result.append(turn);
                }
                
                instruction = result.toString();
            }
        }
        
        // 如果有实时距离信息，添加到指令中（参考高德地图的播报格式）
        if (distance > 0 && distance <= TURN_DISTANCE_THRESHOLD) {
            int distanceInt = (int) distance;
            if (distanceInt <= 10) {
                return "即将" + instruction;
            } else if (distanceInt <= 50) {
                return "前方" + distanceInt + "米，" + instruction;
            } else {
                return "前方" + distanceInt + "米，" + instruction;
            }
        }
        
        return instruction;
    }
    
    /**
     * 找到当前位置对应的步骤索引
     */
    private int findCurrentStepIndex(Location currentLocation, List<RouteManager.RouteStep> steps) {
        if (steps == null || steps.isEmpty() || currentLocation == null) {
            return -1;
        }
        
        // 简化实现：根据当前步骤索引和距离判断
        // 实际应该根据GPS坐标和路线polyline来判断
        if (currentStepIndex < steps.size()) {
            return currentStepIndex;
        }
        
        // 如果当前步骤已完成，返回下一个步骤
        if (currentStepIndex + 1 < steps.size()) {
            return currentStepIndex + 1;
        }
        
        return currentStepIndex;
    }
    
    /**
     * 计算到指定步骤的距离（简化实现）
     */
    private double calculateDistanceToStep(Location currentLocation, RouteManager.RouteStep step) {
        if (currentLocation == null || step == null) {
            return Double.MAX_VALUE;
        }
        
        // 如果有步骤的坐标信息，计算实际距离
        if (step.getEndLat() != 0 && step.getEndLng() != 0) {
            Location stepLocation = new Location("step");
            stepLocation.setLatitude(step.getEndLat());
            stepLocation.setLongitude(step.getEndLng());
            return currentLocation.distanceTo(stepLocation);
        }
        
        // 简化实现：根据步骤距离估算
        // 实际应该解析polyline计算精确距离
        String stepDistance = step.getDistance();
        if (stepDistance != null && stepDistance.contains("米")) {
            try {
                String distanceStr = stepDistance.replace("米", "").trim();
                double distance = Double.parseDouble(distanceStr);
                // 假设用户已经走了一半，返回剩余距离
                return distance / 2;
            } catch (NumberFormatException e) {
                // 忽略解析错误
            }
        }
        
        return 30.0; // 默认30米
    }
    
    /**
     * 播报导航指令（手动触发）
     */
    public void announceInstruction(String instruction) {
        if (isNavigating && instruction != null && !instruction.isEmpty()) {
            ttsHelper.speak(instruction);
            Log.d(TAG, "播报指令: " + instruction);
        }
    }
    
    /**
     * 播报距离信息
     */
    public void announceDistance(String distance, String direction) {
        if (isNavigating) {
            String message = "距离" + direction + distance;
            ttsHelper.speak(message);
            Log.d(TAG, "播报距离: " + message);
        }
    }
    
    /**
     * 播报到达提示
     */
    public void announceArrival(String destination) {
        if (isNavigating) {
            String message = "您已到达" + destination;
            ttsHelper.speak(message);
            stopNavigation();
            Log.d(TAG, "到达目的地: " + destination);
        }
    }
    
    /**
     * 播报偏离路线警告（参考高德地图）
     */
    public void announceRouteDeviation() {
        if (isNavigating) {
            ttsHelper.speak("您已偏离路线，请返回原路线");
            Log.d(TAG, "路线偏离警告");
        }
    }
    
    /**
     * 检查是否正在导航
     */
    public boolean isNavigating() {
        return isNavigating;
    }
    
    /**
     * 获取当前路线
     */
    public RouteManager.Route getCurrentRoute() {
        return currentRoute;
    }
    
    /**
     * 设置导航语音播报频率
     */
    public void setAnnouncementFrequency(int frequency) {
        // frequency: 0-关闭, 1-仅关键提示, 2-标准, 3-详细
        Log.d(TAG, "设置播报频率: " + frequency);
    }
}
