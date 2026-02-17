package com.example.myqm;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AI对话管理器
 * 集成硅基流动（SiliconFlow）API，使用DeepSeek-V3.2模型
 */
public class AiChatManager {
    private static AiChatManager instance;
    private Context context;
    private ExecutorService executor;
    
    // AI服务配置 - 硅基流动（SiliconFlow）DeepSeek-V3.2
    private String aiApiUrl = "https://api.siliconflow.cn/v1/chat/completions"; // 硅基流动API地址
    private String apiKey = "sk-gdtshxehjezaxdglajllwdmvaeafhkngyuipgkipaxkpfrpy"; // 硅基流动API密钥
    private String model = "deepseek-ai/DeepSeek-V3.2"; // 模型名称（硅基流动格式）
    
    // 对话历史
    private List<AiChatMessage> conversationHistory;
    
    // 位置信息
    private LocationManager locationManager;
    private double currentLatitude = 0.0;
    private double currentLongitude = 0.0;
    private String currentAddress = null;
    
    public interface AiResponseCallback {
        void onResponse(String response);
        void onError(String error);
    }
    
    private AiChatManager(Context context) {
        this.context = context.getApplicationContext();
        this.conversationHistory = new ArrayList<>();
        this.executor = Executors.newCachedThreadPool();
    }
    
    public static synchronized AiChatManager getInstance(Context context) {
        if (instance == null) {
            instance = new AiChatManager(context);
        }
        return instance;
    }
    
    /**
     * 设置AI API配置
     */
    public void setAiApiConfig(String apiUrl, String apiKey) {
        this.aiApiUrl = apiUrl;
        this.apiKey = apiKey;
    }
    
    /**
     * 发送消息给AI并获取回复
     */
    public void sendMessage(String userMessage, AiResponseCallback callback) {
        if (userMessage == null || userMessage.trim().isEmpty()) {
            if (callback != null) {
                callback.onError("消息内容不能为空");
            }
            return;
        }
        
        AiChatMessage userMsg = new AiChatMessage(AiChatMessage.TYPE_USER, userMessage);
        conversationHistory.add(userMsg);
        
        if (aiApiUrl == null || aiApiUrl.isEmpty()) {
            executor.execute(() -> {
                try {
                    // 模拟网络延迟
                    Thread.sleep(1000);
                    
                    // 生成模拟回复
                    String mockResponse = generateMockResponse(userMessage);
                    
                    // 添加AI回复到历史记录
                    AiChatMessage aiMsg = new AiChatMessage(AiChatMessage.TYPE_AI, mockResponse);
                    conversationHistory.add(aiMsg);
                    
                    if (callback != null) {
                        callback.onResponse(mockResponse);
                    }
                } catch (InterruptedException e) {
                    if (callback != null) {
                        callback.onError("请求被中断");
                    }
                }
            });
            return;
        }
        
        executor.execute(() -> {
            try {
                JSONObject requestBody = new JSONObject();
                requestBody.put("model", model);
                
                // 构建messages数组（OpenAI兼容格式）
                JSONArray messagesArray = new JSONArray();
                
                // 添加系统提示词（视途AI特供版）
                JSONObject systemMessage = new JSONObject();
                systemMessage.put("role", "system");
                
                // 构建系统提示词，包含位置信息
                StringBuilder systemContent = new StringBuilder();
                systemContent.append("你是视途AI特供版，专为视障用户设计的智能导航助手。");
                systemContent.append("\n\n【重要原则】");
                systemContent.append("\n1. 回答必须简洁明了，只说重点，避免冗长描述");
                systemContent.append("\n2. 路线规划直接给出起点、终点、出行方式和关键步骤");
                systemContent.append("\n3. 环境描述只提重要地标和注意事项，不要详细描述");
                systemContent.append("\n4. 每条回复控制在3-5句话内，便于语音播报");
                systemContent.append("\n5. 避免客套话和重复信息，直接回答用户问题");
                systemContent.append("\n\n【主要功能】");
                systemContent.append("\n- 路线规划：起点→终点，出行方式，关键步骤");
                systemContent.append("\n- 位置查询：直接给出地址和坐标");
                systemContent.append("\n- 导航指引：简洁的方向和距离提示");
                systemContent.append("\n\n【出行提示要求】");
                systemContent.append("\n在提供路线规划时，必须包含1-2条实用的出行提示，例如：");
                systemContent.append("\n- 步行路线：提醒注意人行道、盲道、过街天桥/地下通道、台阶等");
                systemContent.append("\n- 公交路线：提醒提前到站、注意报站、准备零钱或刷卡、下车按铃等");
                systemContent.append("\n- 地铁路线：提醒无障碍电梯位置、注意换乘站、车厢位置等");
                systemContent.append("\n- 打车路线：提醒上下车地点、注意安全、确认车牌等");
                systemContent.append("\n- 天气/时间：如遇恶劣天气或夜间出行，提醒注意安全");
                systemContent.append("\n提示要简洁实用，针对视障用户的特殊需求。");
                
                // 如果已知用户位置，添加到系统提示词中
                if (currentAddress != null && !currentAddress.isEmpty() && 
                    currentLatitude != 0.0 && currentLongitude != 0.0) {
                    systemContent.append("\n\n【当前位置】");
                    systemContent.append("\n地址：").append(currentAddress);
                    systemContent.append("\n坐标：").append(String.format("%.6f", currentLatitude))
                                  .append(", ").append(String.format("%.6f", currentLongitude));
                    systemContent.append("\n说明：用户询问路线时，如提到\"当前位置\"、\"现在的位置\"、\"从这里\"，使用此位置作为起点；未指定起点时默认使用此位置。");
                }
                
                systemMessage.put("content", systemContent.toString());
                messagesArray.put(systemMessage);
                
                // 添加历史对话上下文
                if (conversationHistory.size() > 1) {
                    for (int i = 0; i < conversationHistory.size() - 1; i++) {
                        AiChatMessage msg = conversationHistory.get(i);
                        JSONObject messageItem = new JSONObject();
                        messageItem.put("role", msg.getType() == AiChatMessage.TYPE_USER ? "user" : "assistant");
                        messageItem.put("content", msg.getContent());
                        messagesArray.put(messageItem);
                    }
                }
                
                // 添加当前用户消息
                JSONObject currentMessage = new JSONObject();
                currentMessage.put("role", "user");
                currentMessage.put("content", userMessage);
                messagesArray.put(currentMessage);
                
                requestBody.put("messages", messagesArray);
                
                requestBody.put("temperature", 0.7);
                requestBody.put("max_tokens", 2048);
                
                URL url = new URL(aiApiUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Authorization", "Bearer " + apiKey.trim());
                connection.setConnectTimeout(30000);
                connection.setReadTimeout(60000);
                connection.setDoOutput(true);
                
                OutputStream os = connection.getOutputStream();
                os.write(requestBody.toString().getBytes(StandardCharsets.UTF_8));
                os.flush();
                os.close();
                
                int responseCode = connection.getResponseCode();
                
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();
                    
                    String responseBody = response.toString();
                    JSONObject jsonResponse = new JSONObject(responseBody);
                    JSONArray choices = jsonResponse.optJSONArray("choices");
                    if (choices != null && choices.length() > 0) {
                        JSONObject choice = choices.getJSONObject(0);
                        JSONObject message = choice.optJSONObject("message");
                        if (message != null) {
                            String aiResponse = message.optString("content", "抱歉，我无法理解您的问题");
                            
                            // 添加AI回复到历史记录
                            AiChatMessage aiMsg = new AiChatMessage(AiChatMessage.TYPE_AI, aiResponse);
                            conversationHistory.add(aiMsg);
                            
                            if (callback != null) {
                                callback.onResponse(aiResponse);
                            }
                        } else {
                            throw new Exception("响应格式错误：缺少message字段");
                        }
                    } else {
                        throw new Exception("响应格式错误：缺少choices数组");
                    }
                } else {
                    // 读取错误响应
                    BufferedReader errorReader = null;
                    StringBuilder errorResponse = new StringBuilder();
                    try {
                        if (connection.getErrorStream() != null) {
                            errorReader = new BufferedReader(
                                    new InputStreamReader(connection.getErrorStream(), StandardCharsets.UTF_8));
                            String errorLine;
                            while ((errorLine = errorReader.readLine()) != null) {
                                errorResponse.append(errorLine);
                            }
                        }
                    } catch (Exception e) {
                        // 忽略读取错误
                    } finally {
                        if (errorReader != null) {
                            try {
                                errorReader.close();
                            } catch (Exception e) {
                                // 忽略关闭错误
                            }
                        }
                    }
                    
                    String errorMsg = "AI服务错误: " + responseCode;
                    if (errorResponse.length() > 0) {
                        errorMsg += " - " + errorResponse.toString();
                        try {
                            JSONObject errorJson = new JSONObject(errorResponse.toString());
                            JSONObject errorObj = errorJson.optJSONObject("error");
                            if (errorObj != null) {
                                String errorMessage = errorObj.optString("message", "");
                                if (responseCode == 401) {
                                    errorMsg = "API认证失败（401）：" + errorMessage + "\n请检查API密钥是否正确或是否已过期";
                                }
                            }
                        } catch (Exception e) {
                            // 忽略解析错误
                        }
                    }
                    if (callback != null) {
                        callback.onError(errorMsg);
                    }
                }
                
                connection.disconnect();
                
            } catch (Exception e) {
                if (callback != null) {
                    callback.onError("网络错误: " + e.getMessage());
                }
            }
        });
    }
    
    /**
     * 生成模拟回复（用于测试，当没有配置API时）
     */
    private String generateMockResponse(String userMessage) {
        // 简单的关键词匹配回复
        String message = userMessage.toLowerCase();
        if (message.contains("你好") || message.contains("hello")) {
            return "您好！我是视途AI助手，很高兴为您服务。我可以帮助您进行导航、查询信息等。有什么可以帮您的吗？";
        } else if (message.contains("导航") || message.contains("路线")) {
            return "我可以帮您规划路线。请告诉我您的起点和终点，我会为您规划最佳的无障碍路线。";
        } else if (message.contains("天气")) {
            return "抱歉，我目前无法查询天气信息。建议您使用天气应用或询问其他助手。";
        } else {
            return "我理解您说的：" + userMessage + "。作为视途AI助手，我主要帮助您进行导航和出行相关的服务。如果您有其他问题，我会尽力帮助您。";
        }
    }
    
    /**
     * 清空对话历史
     */
    public void clearHistory() {
        conversationHistory.clear();
    }
    
    /**
     * 设置位置管理器
     */
    public void setLocationManager(LocationManager locationManager) {
        this.locationManager = locationManager;
    }
    
    /**
     * 更新位置上下文
     */
    public void updateLocationContext(double latitude, double longitude, String address) {
        this.currentLatitude = latitude;
        this.currentLongitude = longitude;
        this.currentAddress = address;
    }
    
    /**
     * 获取对话历史
     */
    public List<AiChatMessage> getHistory() {
        return new ArrayList<>(conversationHistory);
    }
    
    /**
     * 设置对话历史（用于恢复对话）
     */
    public void setHistory(List<AiChatMessage> history) {
        this.conversationHistory = new ArrayList<>(history);
    }
}
