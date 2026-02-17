package com.example.myqm;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.TextView;

/**
 * 字体大小管理器
 */
public class FontSizeManager {
    private static final String PREFS_NAME = "font_size_prefs";
    private static final String KEY_FONT_SIZE = "font_size";
    
    // 字体大小级别
    public static final int SIZE_SMALL = 0;    // 小
    public static final int SIZE_NORMAL = 1;   // 标准
    public static final int SIZE_LARGE = 2;    // 大
    
    /**
     * 获取当前字体大小级别
     */
    public static int getFontSize(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int size = prefs.getInt(KEY_FONT_SIZE, SIZE_NORMAL);
        // 如果之前选择的是特大（3），自动降级为大（2）
        if (size == 3) {
            size = SIZE_LARGE;
            setFontSize(context, size);
        }
        return size;
    }
    
    /**
     * 设置字体大小级别
     */
    public static void setFontSize(Context context, int size) {
        // 限制最大值为大（2），不允许特大（3）
        if (size > SIZE_LARGE) {
            size = SIZE_LARGE;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_FONT_SIZE, size).apply();
    }
    
    /**
     * 获取字体大小的显示文本
     */
    public static String getFontSizeText(Context context, String language) {
        int size = getFontSize(context);
        if (language == null || language.equals("简体中文")) {
            switch (size) {
                case SIZE_SMALL:
                    return "小";
                case SIZE_NORMAL:
                    return "标准";
                case SIZE_LARGE:
                    return "大";
                default:
                    return "标准";
            }
        } else if (language.equals("维吾尔语")) {
            switch (size) {
                case SIZE_SMALL:
                    return "كىچىك";
                case SIZE_NORMAL:
                    return "ئادەتتىكى";
                case SIZE_LARGE:
                    return "چوڭ";
                default:
                    return "ئادەتتىكى";
            }
        } else if (language.equals("哈萨克语")) {
            switch (size) {
                case SIZE_SMALL:
                    return "Кіші";
                case SIZE_NORMAL:
                    return "Қалыпты";
                case SIZE_LARGE:
                    return "Үлкен";
                default:
                    return "Қалыпты";
            }
        } else if (language.equals("蒙古语")) {
            switch (size) {
                case SIZE_SMALL:
                    return "Жижиг";
                case SIZE_NORMAL:
                    return "Хэвийн";
                case SIZE_LARGE:
                    return "Том";
                default:
                    return "Хэвийн";
            }
        } else if (language.equals("柯尔克孜语")) {
            switch (size) {
                case SIZE_SMALL:
                    return "Кичине";
                case SIZE_NORMAL:
                    return "Кадимки";
                case SIZE_LARGE:
                    return "Чоң";
                default:
                    return "Кадимки";
            }
        }
        return "标准";
    }
    
    /**
     * 获取字体大小的sp值
     */
    public static float getFontSizeSp(int size) {
        switch (size) {
            case SIZE_SMALL:
                return 14f;
            case SIZE_NORMAL:
                return 16f;
            case SIZE_LARGE:
                return 20f;
            default:
                return 16f;
        }
    }
    
    /**
     * 获取当前字体大小的sp值
     */
    public static float getCurrentFontSizeSp(Context context) {
        int size = getFontSize(context);
        return getFontSizeSp(size);
    }
    
    /**
     * 为TextView应用字体大小设置
     * @param textView 要应用字体大小的TextView
     * @param baseSizeSp 基础字体大小（sp），会根据字体大小设置进行缩放
     */
    public static void applyFontSize(TextView textView, float baseSizeSp) {
        if (textView == null) return;
        Context context = textView.getContext();
        float currentSizeSp = getCurrentFontSizeSp(context);
        // 计算缩放比例（相对于标准大小16sp）
        float scale = currentSizeSp / 16f;
        // 应用缩放后的字体大小
        textView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, baseSizeSp * scale);
    }
    
    /**
     * 为TextView应用字体大小设置（使用默认基础大小16sp）
     */
    public static void applyFontSize(TextView textView) {
        applyFontSize(textView, 16f);
    }
}
