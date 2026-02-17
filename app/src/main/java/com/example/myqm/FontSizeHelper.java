package com.example.myqm;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

/**
 * 字体大小辅助类 - 用于在所有页面应用字体大小设置
 */
public class FontSizeHelper {
    
    /**
     * 在Activity中应用字体大小到所有TextView
     */
    public static void applyFontSizeToActivity(Activity activity) {
        if (activity == null) return;
        View rootView = activity.getWindow().getDecorView().findViewById(android.R.id.content);
        if (rootView != null) {
            applyFontSizeToView(rootView);
        }
    }
    
    /**
     * 在Fragment中应用字体大小到所有TextView
     */
    public static void applyFontSizeToFragment(Fragment fragment) {
        if (fragment == null || fragment.getView() == null) return;
        applyFontSizeToView(fragment.getView());
    }
    
    private static final String TAG_ORIGINAL_FONT_SIZE = "original_font_size";
    
    /**
     * 递归遍历View树，为所有TextView和Button应用字体大小
     * 注意：Button继承自TextView，所以instanceof TextView会匹配到Button
     * 性能优化：缓存Context和Resources，减少重复调用
     */
    public static void applyFontSizeToView(View view) {
        if (view == null) return;
        // 性能优化：在顶层缓存Context和scaledDensity，避免重复获取
        Context context = view.getContext();
        float scaledDensity = context.getResources().getDisplayMetrics().scaledDensity;
        applyFontSizeToViewInternal(view, scaledDensity);
    }
    
    /**
     * 内部递归方法，使用缓存的scaledDensity
     */
    private static void applyFontSizeToViewInternal(View view, float scaledDensity) {
        if (view == null) return;
        
        // Button也继承自TextView，所以instanceof TextView会匹配到Button
        if (view instanceof TextView) {
            TextView textView = (TextView) view;
            
            // 获取或保存原始字体大小
            Object originalSizeTag = textView.getTag();
            float originalSizeSp;
            
            // 检查Tag中是否已保存原始大小（使用Float对象作为Tag）
            if (originalSizeTag instanceof Float) {
                // 已保存过原始大小，直接使用
                originalSizeSp = (Float) originalSizeTag;
            } else {
                // 第一次应用，保存原始大小
                float currentSizePx = textView.getTextSize();
                // 性能优化：使用传入的scaledDensity，避免重复获取
                originalSizeSp = currentSizePx / scaledDensity;
                // 使用Tag存储原始大小（使用Float对象）
                // 注意：这会覆盖原有的Tag，但为了简化实现，我们假设TextView没有其他重要的Tag
                textView.setTag(originalSizeSp);
            }
            
            // 应用字体大小设置
            FontSizeManager.applyFontSize(textView, originalSizeSp);
        }
        
        // 继续遍历子View（无论是否是TextView）
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            int childCount = viewGroup.getChildCount();
            // 性能优化：缓存childCount，避免重复调用
            for (int i = 0; i < childCount; i++) {
                applyFontSizeToViewInternal(viewGroup.getChildAt(i), scaledDensity);
            }
        }
    }
    
    /**
     * 将px转换为sp
     */
    private static float pxToSp(Context context, float px) {
        float scaledDensity = context.getResources().getDisplayMetrics().scaledDensity;
        return px / scaledDensity;
    }
    
    /**
     * 为单个TextView应用字体大小（保持相对大小）
     * @param textView TextView
     * @param baseSizeSp 基础字体大小（sp），如果为0则使用当前字体大小
     */
    public static void applyFontSizeToTextView(TextView textView, float baseSizeSp) {
        if (textView == null) return;
        
        if (baseSizeSp <= 0) {
            // 如果没有指定基础大小，使用当前字体大小
            float currentSizePx = textView.getTextSize();
            baseSizeSp = pxToSp(textView.getContext(), currentSizePx);
        }
        
        FontSizeManager.applyFontSize(textView, baseSizeSp);
    }
}
