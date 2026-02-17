package com.example.myqm;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * 呼吸灯效果辅助类
 * 用于创建视图的呼吸灯动画效果
 */
public class BreathingLightHelper {
    private ObjectAnimator breathingAnimator;
    private View targetView;
    
    /**
     * 启动呼吸灯效果
     * @param view 目标视图
     * @param minAlpha 最小透明度（0.0-1.0）
     * @param maxAlpha 最大透明度（0.0-1.0）
     * @param duration 动画持续时间（毫秒）
     */
    public void startBreathing(View view, float minAlpha, float maxAlpha, long duration) {
        if (view == null) {
            return;
        }
        
        // 停止之前的动画
        stopBreathing();
        
        this.targetView = view;
        
        // 创建透明度动画
        breathingAnimator = ObjectAnimator.ofFloat(view, "alpha", minAlpha, maxAlpha);
        breathingAnimator.setDuration(duration);
        breathingAnimator.setInterpolator(new LinearInterpolator());
        breathingAnimator.setRepeatCount(ValueAnimator.INFINITE);
        breathingAnimator.setRepeatMode(ValueAnimator.REVERSE);
        
        // 启动动画
        breathingAnimator.start();
    }
    
    /**
     * 启动呼吸灯效果（使用默认参数）
     * @param view 目标视图
     */
    public void startBreathing(View view) {
        startBreathing(view, 0.3f, 1.0f, 1000); // 默认：0.3-1.0透明度，1秒周期
    }
    
    /**
     * 停止呼吸灯效果
     */
    public void stopBreathing() {
        if (breathingAnimator != null && breathingAnimator.isRunning()) {
            breathingAnimator.cancel();
            breathingAnimator = null;
        }
        
        // 恢复视图透明度
        if (targetView != null) {
            targetView.setAlpha(1.0f);
            targetView = null;
        }
    }
    
    /**
     * 检查呼吸灯是否正在运行
     * @return 是否正在运行
     */
    public boolean isBreathing() {
        return breathingAnimator != null && breathingAnimator.isRunning();
    }
}
