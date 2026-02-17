package com.example.myqm;

/**
 * AI对话消息数据模型
 */
public class AiChatMessage {
    public static final int TYPE_USER = 0;  // 用户消息
    public static final int TYPE_AI = 1;    // AI消息
    
    private int type;           // 消息类型
    private String content;     // 消息内容
    private long timestamp;     // 时间戳
    
    public AiChatMessage(int type, String content) {
        this.type = type;
        this.content = content;
        this.timestamp = System.currentTimeMillis();
    }
    
    public int getType() {
        return type;
    }
    
    public void setType(int type) {
        this.type = type;
    }
    
    public String getContent() {
        return content;
    }
    
    public void setContent(String content) {
        this.content = content;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
