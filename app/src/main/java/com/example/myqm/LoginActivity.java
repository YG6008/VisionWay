package com.example.myqm;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * 登录界面Activity
 * 模仿支付宝登录界面风格
 */
public class LoginActivity extends AppCompatActivity {
    private EditText etUsername;
    private EditText etPassword;
    private Button btnLogin;
    private Button btnQuickLogin;
    private TextView tvRegister;
    private TextView tvForgetPassword;
    private TextView tvFeedback;
    private UserManager userManager;
    private VibrationHelper vibrationHelper;
    
    // 快捷登录测试账号
    private static final String QUICK_LOGIN_USERNAME = "test";
    private static final String QUICK_LOGIN_PASSWORD = "123456";
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 检查是否已登录
        userManager = UserManager.getInstance(this);
        if (userManager.isLoggedIn()) {
            // 已登录，直接跳转到主界面
            startMainActivity();
            return;
        }
        
        setContentView(R.layout.activity_login);
        
        // 设置状态栏为透明，让蓝色渐变背景显示
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        
        // 设置状态栏文字为白色
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets status = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(0, 0, 0, 0);
            return insets;
        });
        
        // 初始化视图
        initViews();
        
        // 初始化震动器
        vibrationHelper = new VibrationHelper(this);
        
        // 设置点击事件
        setupClickListeners();
        
        // 应用字体大小到所有TextView
        FontSizeHelper.applyFontSizeToActivity(this);
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // 应用字体大小到所有TextView
        FontSizeHelper.applyFontSizeToActivity(this);
    }
    
    /**
     * 初始化视图
     */
    private void initViews() {
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        btnQuickLogin = findViewById(R.id.btn_quick_login);
        tvRegister = findViewById(R.id.tv_register);
        tvForgetPassword = findViewById(R.id.tv_forget_password);
        tvFeedback = findViewById(R.id.tv_feedback);
        
        // 设置密码输入框类型
        etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    }
    
    /**
     * 设置点击事件
     */
    private void setupClickListeners() {
        // 登录按钮
        btnLogin.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            performLogin();
        });
        
        // 注册按钮
        tvRegister.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            showRegisterDialog();
        });
        
        // 忘记密码
        tvForgetPassword.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            ModernDialog.showShort(this, "忘记密码功能开发中");
        });
        
        // 快捷登录按钮
        btnQuickLogin.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            performQuickLogin();
        });
        
        // 反馈链接
        if (tvFeedback != null) {
            tvFeedback.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                ModernDialog.showShort(this, "反馈功能开发中");
            });
        }
    }
    
    /**
     * 快捷登录（使用测试账号）
     */
    private void performQuickLogin() {
        // 自动填充测试账号
        etUsername.setText(QUICK_LOGIN_USERNAME);
        etPassword.setText(QUICK_LOGIN_PASSWORD);
        
        // 显示加载状态
        btnQuickLogin.setEnabled(false);
        btnQuickLogin.setText("登录中...");
        btnLogin.setEnabled(false);
        
        // 调用登录API
        userManager.login(QUICK_LOGIN_USERNAME, QUICK_LOGIN_PASSWORD, new UserManager.LoginCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    btnQuickLogin.setEnabled(true);
                    btnQuickLogin.setText("快捷登录（测试）");
                    btnLogin.setEnabled(true);
                    ModernDialog.showShort(LoginActivity.this, "快捷登录成功");
                    startMainActivity();
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    btnQuickLogin.setEnabled(true);
                    btnQuickLogin.setText("快捷登录（测试）");
                    btnLogin.setEnabled(true);
                    // 如果账号不存在，先注册再登录
                    if (error.contains("用户名或密码错误") || error.contains("不存在")) {
                        registerAndLogin();
                    } else {
                        ModernDialog.showShort(LoginActivity.this, "快捷登录失败: " + error);
                    }
                });
            }
        });
    }
    
    /**
     * 注册测试账号并登录
     */
    private void registerAndLogin() {
        userManager.register(QUICK_LOGIN_USERNAME, QUICK_LOGIN_PASSWORD, "13800138000", "", new UserManager.RegisterCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    ModernDialog.showShort(LoginActivity.this, "测试账号已创建，正在登录...");
                    // 注册成功后自动登录
                    performQuickLogin();
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    ModernDialog.showShort(LoginActivity.this, "创建测试账号失败: " + error);
                });
            }
        });
    }
    
    /**
     * 执行登录
     */
    private void performLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        
        // 验证输入
        if (username.isEmpty()) {
            etUsername.setError("请输入用户名");
            etUsername.requestFocus();
            return;
        }
        
        if (password.isEmpty()) {
            etPassword.setError("请输入密码");
            etPassword.requestFocus();
            return;
        }
        
        if (password.length() < 6) {
            etPassword.setError("密码至少6位");
            etPassword.requestFocus();
            return;
        }
        
        // 显示加载状态
        btnLogin.setEnabled(false);
        btnLogin.setText("登录中...");
        
        // 调用登录API
        userManager.login(username, password, new UserManager.LoginCallback() {
            @Override
            public void onSuccess() {
                runOnUiThread(() -> {
                    btnLogin.setEnabled(true);
                    btnLogin.setText("登录");
                    ModernDialog.showShort(LoginActivity.this, "登录成功");
                    startMainActivity();
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    btnLogin.setEnabled(true);
                    btnLogin.setText("登录");
                    ModernDialog.showShort(LoginActivity.this, "登录失败: " + error);
                });
            }
        });
    }
    
    /**
     * 显示注册对话框
     */
    private void showRegisterDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("注册账号");
        
        android.widget.EditText usernameInput = new android.widget.EditText(this);
        usernameInput.setHint("用户名（至少3位）");
        android.widget.EditText passwordInput = new android.widget.EditText(this);
        passwordInput.setHint("密码（至少6位）");
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        android.widget.EditText phoneInput = new android.widget.EditText(this);
        phoneInput.setHint("手机号");
        phoneInput.setInputType(InputType.TYPE_CLASS_PHONE);
        
        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);
        layout.addView(usernameInput);
        layout.addView(passwordInput);
        layout.addView(phoneInput);
        
        builder.setView(layout);
        builder.setPositiveButton("注册", (dialog, which) -> {
            String username = usernameInput.getText().toString().trim();
            String password = passwordInput.getText().toString().trim();
            String phone = phoneInput.getText().toString().trim();
            
            if (username.isEmpty() || password.isEmpty() || phone.isEmpty()) {
                ModernDialog.showShort(this, "请填写完整信息");
                return;
            }
            
            // 调用注册API
            userManager.register(username, password, phone, "", new UserManager.RegisterCallback() {
                @Override
                public void onSuccess() {
                    runOnUiThread(() -> {
                        ModernDialog.showShort(LoginActivity.this, "注册成功，请登录");
                        etUsername.setText(username);
                    });
                }
                
                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        ModernDialog.showShort(LoginActivity.this, "注册失败: " + error);
                    });
                }
            });
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }
    
    /**
     * 跳转到主界面
     */
    private void startMainActivity() {
        Intent intent = new Intent(LoginActivity.this, Main.class);
        startActivity(intent);
        finish();
    }
    
    @Override
    public void onBackPressed() {
        // 禁用返回键，必须登录才能使用
        // super.onBackPressed();
    }
}
