package com.example.myqm;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * 个人资料编辑界面
 */
public class UserProfileActivity extends AppCompatActivity {
    private static final int REQUEST_CODE_PICK_IMAGE = 1001;
    private static final int REQUEST_CODE_TAKE_PHOTO = 1002;
    
    private ImageView ivAvatar;
    private EditText etUsername;
    private TextView tvPhone;
    private EditText etEmail;
    private TextView tvVip;
    private TextView tvBack;
    private Button btnSave;
    private UserManager userManager;
    private VibrationHelper vibrationHelper;
    private String currentAvatarPath;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_profile);
        
        // 设置状态栏适配
        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets status = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(0, status.top, 0, 0);
            return insets;
        });
        
        // 初始化
        userManager = UserManager.getInstance(this);
        vibrationHelper = new VibrationHelper(this);
        
        // 初始化视图
        initViews();
        
        // 加载用户信息
        loadUserInfo();
        
        // 设置点击事件
        setupClickListeners();
        
        // 应用字体大小到所有TextView（延迟执行，确保视图已完全创建）
        root.post(() -> {
            FontSizeHelper.applyFontSizeToActivity(this);
        });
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
    private ImageView ivVip;
    
    private void initViews() {
        ivAvatar = findViewById(R.id.iv_avatar);
        etUsername = findViewById(R.id.et_username);
        tvPhone = findViewById(R.id.tv_phone);
        etEmail = findViewById(R.id.et_email);
        tvVip = findViewById(R.id.tv_vip);
        ivVip = findViewById(R.id.iv_vip);
        tvBack = findViewById(R.id.tv_back);
        btnSave = findViewById(R.id.btn_save);
        
        // 加载头像
        loadAvatar();
    }
    
    /**
     * 加载头像
     */
    private void loadAvatar() {
        // 从SharedPreferences读取头像路径
        android.content.SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        String avatarPath = prefs.getString("avatar_path", null);
        
        if (avatarPath != null && new File(avatarPath).exists()) {
            Bitmap bitmap = BitmapFactory.decodeFile(avatarPath);
            if (bitmap != null) {
                ivAvatar.setImageBitmap(bitmap);
                currentAvatarPath = avatarPath;
            }
        } else {
            // 使用默认头像
            ivAvatar.setImageResource(R.drawable.my_tx);
        }
    }
    
    /**
     * 加载用户信息
     */
    private void loadUserInfo() {
        String username = userManager.getUsername();
        String phone = userManager.getPhone();
        String email = userManager.getEmail();
        boolean isVip = userManager.isVip();
        
        String usernameText = username != null && !username.equals("未登录") ? username : "";
        String phoneText = phone != null && !phone.isEmpty() ? phone : "未绑定";
        String emailText = email != null && !email.isEmpty() ? email : "";
        
        etUsername.setText(usernameText);
        tvPhone.setText(phoneText);
        etEmail.setText(emailText);
        
        // 如果是VIP，显示"您已是VIP会员"文本，否则显示"普通用户"
        if (isVip) {
            // 显示文本"您已是VIP会员"
            if (tvVip != null) {
                tvVip.setText("您已是VIP会员");
                tvVip.setVisibility(View.VISIBLE);
            }
            // 隐藏图片
            if (ivVip != null) {
                ivVip.setVisibility(View.GONE);
            }
        } else {
            if (tvVip != null) {
                tvVip.setText("普通用户");
                tvVip.setVisibility(View.VISIBLE);
            }
            if (ivVip != null) {
                ivVip.setVisibility(View.GONE);
            }
        }
    }
    
    /**
     * 设置点击事件
     */
    private void setupClickListeners() {
        // 返回按钮
        tvBack.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            finish();
        });
        
        // 头像点击
        ivAvatar.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            showAvatarSelectionDialog();
        });
        
        // 保存按钮
        btnSave.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            saveUserInfo();
        });
    }
    
    /**
     * 显示头像选择对话框
     */
    private void showAvatarSelectionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("选择头像");
        String[] options = {"从相册选择", "拍照", "取消"};
        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0:
                    // 从相册选择
                    pickImageFromGallery();
                    break;
                case 1:
                    // 拍照
                    takePhoto();
                    break;
            }
        });
        builder.show();
    }
    
    /**
     * 从相册选择图片
     */
    private void pickImageFromGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQUEST_CODE_PICK_IMAGE);
    }
    
    /**
     * 拍照
     */
    private void takePhoto() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(intent, REQUEST_CODE_TAKE_PHOTO);
        } else {
            ModernDialog.showShort(this, "无法打开相机");
        }
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (resultCode != RESULT_OK) {
            return;
        }
        
        Bitmap bitmap = null;
        
        if (requestCode == REQUEST_CODE_PICK_IMAGE && data != null) {
            // 从相册选择
            Uri uri = data.getData();
            try {
                InputStream inputStream = getContentResolver().openInputStream(uri);
                bitmap = BitmapFactory.decodeStream(inputStream);
                inputStream.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else if (requestCode == REQUEST_CODE_TAKE_PHOTO && data != null) {
            // 拍照
            Bundle extras = data.getExtras();
            if (extras != null) {
                bitmap = (Bitmap) extras.get("data");
            }
        }
        
        if (bitmap != null) {
            // 保存头像
            saveAvatar(bitmap);
            // 显示头像
            ivAvatar.setImageBitmap(bitmap);
        }
    }
    
    /**
     * 保存头像到本地
     */
    private void saveAvatar(Bitmap bitmap) {
        try {
            File avatarDir = new File(getFilesDir(), "avatars");
            if (!avatarDir.exists()) {
                avatarDir.mkdirs();
            }
            
            File avatarFile = new File(avatarDir, "avatar_" + userManager.getUserId() + ".jpg");
            FileOutputStream fos = new FileOutputStream(avatarFile);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.close();
            
            currentAvatarPath = avatarFile.getAbsolutePath();
            
            // 保存路径到SharedPreferences
            android.content.SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
            prefs.edit().putString("avatar_path", currentAvatarPath).apply();
            
            ModernDialog.showShort(this, "头像已保存");
        } catch (IOException e) {
            e.printStackTrace();
            ModernDialog.showShort(this, "保存头像失败");
        }
    }
    
    /**
     * 保存用户信息
     */
    private void saveUserInfo() {
        String username = etUsername.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        
        // 验证输入
        if (username.isEmpty()) {
            etUsername.setError("请输入用户名");
            etUsername.requestFocus();
            return;
        }
        
        if (username.length() < 3) {
            etUsername.setError("用户名至少3个字符");
            etUsername.requestFocus();
            return;
        }
        
        // 手机号不可更改，从UserManager获取
        String phone = userManager.getPhone();
        
        // 显示加载状态
        btnSave.setEnabled(false);
        btnSave.setText("保存中...");
        
        // 更新用户信息
        userManager.updateUserInfo(phone, email);
        
        // 更新用户名（需要保存到SharedPreferences）
        android.content.SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        prefs.edit().putString("username", username).apply();
        
        // 保存头像路径（如果有）
        if (currentAvatarPath != null) {
            prefs.edit().putString("avatar_path", currentAvatarPath).apply();
        }
        
        runOnUiThread(() -> {
            btnSave.setEnabled(true);
            btnSave.setText("保存");
            ModernDialog.showShort(this, "保存成功");
            finish();
        });
    }
    
}
