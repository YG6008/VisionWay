package com.example.myqm;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 自动朗读管理器
 */
public class AutoReadManager {
    private static final String PREFS_NAME = "auto_read_prefs";
    private static final String KEY_AUTO_READ_ENABLED = "auto_read_enabled";
    
    /**
     * 检查是否启用自动朗读
     */
    public static boolean isAutoReadEnabled(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_AUTO_READ_ENABLED, true); // 默认启用
    }
    
    /**
     * 设置自动朗读状态
     */
    public static void setAutoReadEnabled(Context context, boolean enabled) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_AUTO_READ_ENABLED, enabled).apply();
    }
}
