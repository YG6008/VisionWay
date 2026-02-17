package com.example.myqm;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 语音速度管理器
 */
public class VoiceSpeedManager {
    private static final String PREFS_NAME = "voice_speed_prefs";
    private static final String KEY_VOICE_SPEED = "voice_speed";
    
    // 语音速度级别
    public static final int SPEED_SLOW = 0;    // 慢速
    public static final int SPEED_NORMAL = 1; // 正常
    public static final int SPEED_FAST = 2;   // 快速
    
    /**
     * 获取当前语音速度级别
     */
    public static int getVoiceSpeed(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_VOICE_SPEED, SPEED_NORMAL);
    }
    
    /**
     * 设置语音速度级别
     */
    public static void setVoiceSpeed(Context context, int speed) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_VOICE_SPEED, speed).apply();
    }
    
    /**
     * 获取语音速度的显示文本
     */
    public static String getVoiceSpeedText(Context context, String language) {
        int speed = getVoiceSpeed(context);
        if (language == null || language.equals("简体中文")) {
            switch (speed) {
                case SPEED_SLOW:
                    return "慢速";
                case SPEED_NORMAL:
                    return "正常";
                case SPEED_FAST:
                    return "快速";
                default:
                    return "正常";
            }
        } else if (language.equals("维吾尔语")) {
            switch (speed) {
                case SPEED_SLOW:
                    return "ئاستا";
                case SPEED_NORMAL:
                    return "ئادەتتىكى";
                case SPEED_FAST:
                    return "تېز";
                default:
                    return "ئادەتتىكى";
            }
        } else if (language.equals("哈萨克语")) {
            switch (speed) {
                case SPEED_SLOW:
                    return "Баяу";
                case SPEED_NORMAL:
                    return "Қалыпты";
                case SPEED_FAST:
                    return "Жылдам";
                default:
                    return "Қалыпты";
            }
        } else if (language.equals("蒙古语")) {
            switch (speed) {
                case SPEED_SLOW:
                    return "Удаан";
                case SPEED_NORMAL:
                    return "Хэвийн";
                case SPEED_FAST:
                    return "Хурдан";
                default:
                    return "Хэвийн";
            }
        } else if (language.equals("柯尔克孜语")) {
            switch (speed) {
                case SPEED_SLOW:
                    return "Жай";
                case SPEED_NORMAL:
                    return "Кадимки";
                case SPEED_FAST:
                    return "Тез";
                default:
                    return "Кадимки";
            }
        }
        return "正常";
    }
    
    /**
     * 获取语音速度的数值（用于TTS）
     */
    public static float getVoiceSpeedValue(int speed) {
        switch (speed) {
            case SPEED_SLOW:
                return 0.7f;  // 慢速：70%
            case SPEED_NORMAL:
                return 1.0f;  // 正常：100%
            case SPEED_FAST:
                return 1.3f;  // 快速：130%
            default:
                return 1.0f;
        }
    }
    
    /**
     * 获取当前语音速度的数值
     */
    public static float getCurrentVoiceSpeedValue(Context context) {
        int speed = getVoiceSpeed(context);
        return getVoiceSpeedValue(speed);
    }
}
