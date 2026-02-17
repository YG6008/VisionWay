package com.example.myqm;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.TextView;

/**
 * 语言管理器
 */
public class LanguageManager {
    private static final String PREFS_NAME = "language_prefs";
    private static final String KEY_SAVE_PREFERENCE = "save_preference"; // 保存语言偏好开关
    
    /**
     * 获取语言的翻译文本
     */
    public static String getLanguageTranslation(String language) {
        // 语言名称的翻译映射
        switch (language) {
            case "简体中文":
                return "简体中文";
            case "维吾尔语":
                return "ئۇيغۇرچە";
            case "哈萨克语":
                return "Қазақша";
            case "蒙古语":
                return "Монгол хэл";
            case "柯尔克孜语":
                return "Қырғызча";
            default:
                return language;
        }
    }
    
    /**
     * 检查是否保存语言偏好
     */
    public static boolean isSavePreferenceEnabled(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_SAVE_PREFERENCE, false);
    }
    
    /**
     * 设置保存语言偏好状态
     */
    public static void setSavePreferenceEnabled(Context context, boolean enabled) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_SAVE_PREFERENCE, enabled).apply();
    }
    
    /**
     * 清空语言设置（如果未启用保存偏好）
     */
    public static void clearLanguageIfNotSaved(Context context) {
        if (!isSavePreferenceEnabled(context)) {
            // 如果未启用保存偏好，清空语言设置，恢复为简体中文
            LayoutResourceManager.setCurrentLanguage(context, "简体中文");
            android.util.Log.d("LanguageManager", "已清空语言设置（保存偏好未启用）");
        }
    }
}
