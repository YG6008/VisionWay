package com.example.myqm;

import android.content.Context;

/**
 * 布局资源管理器 - 根据选择的语言返回对应的布局资源ID
 * 通过切换XML文件来实现语言切换
 */
public class LayoutResourceManager {
    private static final String PREFS = "lang_prefs";
    private static final String KEY_LANGUAGE = "current_language";
    
    // 支持的语言
    public static final String LANG_ZH = "简体中文";
    public static final String LANG_UY = "维吾尔语";
    public static final String LANG_KK = "哈萨克语";
    public static final String LANG_MN = "蒙古语";
    public static final String LANG_KY = "柯尔克孜语";
    
    /**
     * 获取当前选择的语言
     */
    public static String getCurrentLanguage(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_LANGUAGE, LANG_ZH);
    }
    
    /**
     * 设置当前语言
     */
    public static void setCurrentLanguage(Context context, String language) {
        android.content.SharedPreferences.Editor editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        editor.putString(KEY_LANGUAGE, language);
        editor.commit(); // 使用commit而不是apply，确保立即保存
        android.util.Log.d("LayoutResourceManager", "设置语言: " + language);
    }
    
    /**
     * 根据语言获取布局资源ID
     */
    public static int getLayoutResource(Context context, String baseLayoutName) {
        String language = getCurrentLanguage(context);
        String layoutName = getLayoutNameForLanguage(baseLayoutName, language);
        
        android.util.Log.d("LayoutResourceManager", "获取布局 - 基础名称: " + baseLayoutName + ", 当前语言: " + language + ", 布局名称: " + layoutName);
        
        // 使用反射获取资源ID
        int layoutId = context.getResources().getIdentifier(
                layoutName,
                "layout",
                context.getPackageName()
        );
        
        // 如果找不到对应语言的布局，返回原始布局
        if (layoutId == 0) {
            android.util.Log.w("LayoutResourceManager", "找不到语言特定布局: " + layoutName + ", 尝试使用基础布局: " + baseLayoutName);
            layoutId = context.getResources().getIdentifier(
                    baseLayoutName,
                    "layout",
                    context.getPackageName()
            );
        }
        
        // 调试：确保布局ID有效
        if (layoutId == 0) {
            android.util.Log.e("LayoutResourceManager", "无法找到布局: " + layoutName + " 或 " + baseLayoutName);
        } else {
            android.util.Log.d("LayoutResourceManager", "成功加载布局: " + layoutName + " (ID: " + layoutId + ")");
        }
        
        return layoutId;
    }
    
    /**
     * 根据语言和基础布局名称生成布局文件名
     */
    private static String getLayoutNameForLanguage(String baseLayoutName, String language) {
        // 简体中文使用原始布局文件名
        if (LANG_ZH.equals(language)) {
            return baseLayoutName;
        }
        
        // 其他语言使用后缀
        String suffix = getLanguageSuffix(language);
        if (suffix == null) {
            return baseLayoutName;
        }
        
        return baseLayoutName + "_" + suffix;
    }
    
    /**
     * 获取语言后缀
     */
    private static String getLanguageSuffix(String language) {
        switch (language) {
            case LANG_UY:
                return "uy"; // 维吾尔语
            case LANG_KK:
                return "kk"; // 哈萨克语
            case LANG_MN:
                return "mn"; // 蒙古语
            case LANG_KY:
                return "ky"; // 柯尔克孜语
            default:
                return null;
        }
    }
    
    /**
     * 获取主界面布局 (main)
     */
    public static int getMainLayout(Context context) {
        return getLayoutResource(context, "main");
    }
    
    /**
     * 获取首页布局 (sy_new)
     */
    public static int getSyLayout(Context context) {
        return getLayoutResource(context, "sy_new");
    }
    
    /**
     * 获取一键呼叫菜单布局 (sy_yjhj)
     */
    public static int getSyYjhjLayout(Context context) {
        return getLayoutResource(context, "sy_yjhj");
    }
    
    /**
     * 获取语言设置布局 (yy_new)
     */
    public static int getYyLayout(Context context) {
        return getLayoutResource(context, "yy_new");
    }
    
    /**
     * 获取路线布局 (lx)
     */
    public static int getLxLayout(Context context) {
        return getLayoutResource(context, "lx");
    }
    
    /**
     * 获取我的布局 (wd)
     */
    public static int getWdLayout(Context context) {
        return getLayoutResource(context, "wd");
    }
    
    /**
     * 获取开屏动画布局 (kpdh)
     */
    public static int getKpdhLayout(Context context) {
        return getLayoutResource(context, "kpdh");
    }
    
    /**
     * 获取Spinner项布局 (spinner_item)
     */
    public static int getSpinnerItemLayout(Context context) {
        return getLayoutResource(context, "spinner_item");
    }
    
    /**
     * 获取Spinner下拉项布局 (spinner_dropdown_item)
     */
    public static int getSpinnerDropdownItemLayout(Context context) {
        return getLayoutResource(context, "spinner_dropdown_item");
    }
}

