package com.example.myqm;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/**
 * 震动工具类，统一管理震动反馈
 */
public class VibrationHelper {
    private Vibrator vibrator;
    private Context context;

    public VibrationHelper(Context context) {
        this.context = context.getApplicationContext();
        initVibrator(context);
    }

    /**
     * 初始化震动器
     */
    private void initVibrator(Context context) {
        if (context == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vibratorManager = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            if (vibratorManager != null) {
                vibrator = vibratorManager.getDefaultVibrator();
            }
        } else {
            vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        }
    }

    /**
     * 震动反馈（自动应用强度设置）
     * @param duration 震动持续时间（毫秒）
     */
    public void vibrate(long duration) {
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        try {
            // 获取强度倍数
            float intensityMultiplier = VibrationIntensityManager.getCurrentIntensityMultiplier(context);
            
            // 计算实际震动时长（根据强度调整）
            long actualDuration = (long) (duration * intensityMultiplier);
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // 根据强度调整振幅（强度越高振幅越大）
                int amplitude = (int) (VibrationEffect.DEFAULT_AMPLITUDE * intensityMultiplier);
                // 确保振幅在有效范围内（0-255）
                if (amplitude > 255) amplitude = 255;
                if (amplitude < 1) amplitude = 1;
                vibrator.vibrate(VibrationEffect.createOneShot(actualDuration, amplitude));
            } else {
                vibrator.vibrate(actualDuration);
            }
        } catch (Exception e) {
            // 忽略震动异常
        }
    }
}

