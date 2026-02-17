package com.example.myqm;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/**
 * 基础Activity - 自动应用字体大小设置
 */
public class BaseActivity extends AppCompatActivity {
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // 应用字体大小到所有TextView
        FontSizeHelper.applyFontSizeToActivity(this);
    }
}
