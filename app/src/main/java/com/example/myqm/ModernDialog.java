package com.example.myqm;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import androidx.annotation.NonNull;

/**
 * 现代化弹窗工具类 - 替代Toast
 */
public class ModernDialog extends Dialog {
    private String message;
    private TextView messageTextView;
    private View dialogView;
    
    public ModernDialog(@NonNull Context context) {
        super(context);
    }
    
    public ModernDialog(@NonNull Context context, String message) {
        super(context);
        this.message = message;
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 设置无标题栏
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        
        // 创建自定义布局
        dialogView = View.inflate(getContext(), R.layout.dialog_modern, null);
        setContentView(dialogView);
        
        // 设置窗口属性
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.CENTER); // 居中显示
        }
        
        // 设置消息文本
        messageTextView = dialogView.findViewById(R.id.dialog_message);
        if (messageTextView != null && message != null) {
            messageTextView.setText(message);
        }
        
        // 只能通过点击外部区域关闭
        setCanceledOnTouchOutside(true);
        setCancelable(true);
    }
    
    @Override
    public void show() {
        super.show();
        
        // 添加进入动画（淡入效果）
        if (dialogView != null) {
            Animation fadeIn = AnimationUtils.loadAnimation(getContext(), android.R.anim.fade_in);
            dialogView.startAnimation(fadeIn);
        }
    }
    
    @Override
    public void dismiss() {
        // 添加退出动画（淡出效果）
        if (dialogView != null) {
            Animation fadeOut = AnimationUtils.loadAnimation(getContext(), android.R.anim.fade_out);
            dialogView.startAnimation(fadeOut);
            
            fadeOut.setAnimationListener(new Animation.AnimationListener() {
                @Override
                public void onAnimationStart(Animation animation) {}
                
                @Override
                public void onAnimationEnd(Animation animation) {
                    ModernDialog.super.dismiss();
                }
                
                @Override
                public void onAnimationRepeat(Animation animation) {}
            });
        } else {
            super.dismiss();
        }
    }
    
    /**
     * 显示弹窗（静态方法，方便调用）
     */
    public static void show(Context context, String message) {
        if (context == null) return;
        
        ModernDialog dialog = new ModernDialog(context, message);
        dialog.show();
    }
    
    /**
     * 显示弹窗（兼容旧代码）
     */
    public static void showShort(Context context, String message) {
        show(context, message);
    }
    
    /**
     * 显示弹窗（兼容旧代码）
     */
    public static void showLong(Context context, String message) {
        show(context, message);
    }
}

