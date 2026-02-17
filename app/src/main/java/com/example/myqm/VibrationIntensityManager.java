package com.example.myqm;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 震动强度管理器
 */
public class VibrationIntensityManager {
    private static final String PREFS_NAME = "vibration_intensity_prefs";
    private static final String KEY_INTENSITY = "vibration_intensity";
    
    // 震动强度级别
    public static final String INTENSITY_WEAK = "weak";      // 弱
    public static final String INTENSITY_NORMAL = "normal";  // 标准
    public static final String INTENSITY_STRONG = "strong";  // 强
    
    /**
     * 获取当前震动强度级别
     */
    public static String getIntensity(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_INTENSITY, INTENSITY_NORMAL); // 默认标准
    }
    
    /**
     * 设置震动强度级别
     */
    public static void setIntensity(Context context, String intensity) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_INTENSITY, intensity).apply();
    }
    
    /**
     * 获取震动强度的显示文本（根据当前语言）
     */
    public static String getIntensityDisplayText(Context context, String intensity) {
        String currentLang = LayoutResourceManager.getCurrentLanguage(context);
        
        switch (intensity) {
            case INTENSITY_WEAK:
                return getWeakText(currentLang);
            case INTENSITY_NORMAL:
                return getNormalText(currentLang);
            case INTENSITY_STRONG:
                return getStrongText(currentLang);
            default:
                return getNormalText(currentLang);
        }
    }
    
    /**
     * 获取"弱"的文本（根据语言）
     */
    private static String getWeakText(String language) {
        switch (language) {
            case LayoutResourceManager.LANG_UY:
                return "ئاجىز";
            case LayoutResourceManager.LANG_KK:
                return "Әлсіз";
            case LayoutResourceManager.LANG_MN:
                return "Сулаб";
            case LayoutResourceManager.LANG_KY:
                return "Алсыз";
            case LayoutResourceManager.LANG_ZH:
            default:
                return "弱";
        }
    }
    
    /**
     * 获取"标准"的文本（根据语言）
     */
    private static String getNormalText(String language) {
        switch (language) {
            case LayoutResourceManager.LANG_UY:
                return "ئۆلچەملىك";
            case LayoutResourceManager.LANG_KK:
                return "Қалыпты";
            case LayoutResourceManager.LANG_MN:
                return "Хэвийн";
            case LayoutResourceManager.LANG_KY:
                return "Кадимки";
            case LayoutResourceManager.LANG_ZH:
            default:
                return "标准";
        }
    }
    
    /**
     * 获取"强"的文本（根据语言）
     */
    private static String getStrongText(String language) {
        switch (language) {
            case LayoutResourceManager.LANG_UY:
                return "كۈچلۈك";
            case LayoutResourceManager.LANG_KK:
                return "Күшті";
            case LayoutResourceManager.LANG_MN:
                return "Хүчтэй";
            case LayoutResourceManager.LANG_KY:
                return "Күчтүү";
            case LayoutResourceManager.LANG_ZH:
            default:
                return "强";
        }
    }
    
    /**
     * 获取震动强度的数值（用于实际震动）
     * @return 震动强度倍数（1.0 = 标准，0.5 = 弱，1.5 = 强）
     */
    public static float getIntensityMultiplier(String intensity) {
        switch (intensity) {
            case INTENSITY_WEAK:
                return 0.5f;
            case INTENSITY_NORMAL:
                return 1.0f;
            case INTENSITY_STRONG:
                return 1.5f;
            default:
                return 1.0f;
        }
    }
    
    /**
     * 获取当前震动强度的数值
     */
    public static float getCurrentIntensityMultiplier(Context context) {
        String intensity = getIntensity(context);
        return getIntensityMultiplier(intensity);
    }
}
