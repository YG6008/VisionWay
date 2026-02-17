package com.example.myqm;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

public class Kpdh extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        View rootView = getLayoutInflater().inflate(LayoutResourceManager.getKpdhLayout(this), null);
        setContentView(rootView);
        
        // 应用字体大小到所有TextView（延迟执行，确保视图已完全创建）
        rootView.post(() -> {
            FontSizeHelper.applyFontSizeToActivity(this);
        });

        // 设置延迟，模拟加载时间
        new Handler().postDelayed(() -> {
            // 检查是否已登录
            UserManager userManager = UserManager.getInstance(this);
            Intent intent;
            
            if (userManager.isLoggedIn()) {
                // 已登录，跳转到主界面
                intent = new Intent(Kpdh.this, Main.class);
            } else {
                // 未登录，跳转到登录界面
                intent = new Intent(Kpdh.this, LoginActivity.class);
            }
            
            startActivity(intent);
            finish(); // 结束启动活动
        }, 2000); // 2秒延迟
    }
}
