package com.example.myqm;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

/**
 * 账号安全界面
 */
public class AccountSecurityActivity extends AppCompatActivity {
    private TextView tvBack;
    private TextView tvPhone;
    private TextView tvWechat;
    private TextView tvDeleteAccount;
    private TextView tvFamilyContacts;
    private View llPhone;
    private View llWechat;
    private View llChangePassword;
    private View llFamilyContacts;
    private UserManager userManager;
    private VibrationHelper vibrationHelper;
    
    private static final String PREFS_NAME = "account_security_prefs";
    private static final String KEY_FAMILY_CONTACT_1 = "family_contact_1";
    private static final String KEY_FAMILY_CONTACT_2 = "family_contact_2";
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account_security);
        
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
    private void initViews() {
        tvBack = findViewById(R.id.tv_back);
        tvPhone = findViewById(R.id.tv_phone);
        tvWechat = findViewById(R.id.tv_wechat);
        tvDeleteAccount = findViewById(R.id.tv_delete_account);
        tvFamilyContacts = findViewById(R.id.tv_family_contacts);
        llPhone = findViewById(R.id.ll_phone);
        llWechat = findViewById(R.id.ll_wechat);
        llChangePassword = findViewById(R.id.ll_change_password);
        llFamilyContacts = findViewById(R.id.ll_family_contacts);
    }
    
    /**
     * 加载用户信息
     */
    private void loadUserInfo() {
        String phone = userManager.getPhone();
        if (phone != null && !phone.isEmpty() && phone.length() >= 11) {
            // 显示部分隐藏的手机号
            String maskedPhone = phone.substring(0, 3) + "****" + phone.substring(7);
            tvPhone.setText(maskedPhone);
        } else {
            tvPhone.setText("未绑定");
        }
        
        // 微信绑定状态（暂时未实现）
        tvWechat.setText("未绑定");
        
        // 加载亲情号信息
        loadFamilyContacts();
    }
    
    /**
     * 加载亲情号信息
     */
    private void loadFamilyContacts() {
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String contact1 = prefs.getString(KEY_FAMILY_CONTACT_1, "");
        String contact2 = prefs.getString(KEY_FAMILY_CONTACT_2, "");
        
        if (!contact1.isEmpty() || !contact2.isEmpty()) {
            StringBuilder displayText = new StringBuilder();
            if (!contact1.isEmpty()) {
                displayText.append(contact1);
            }
            if (!contact2.isEmpty()) {
                if (displayText.length() > 0) {
                    displayText.append("、");
                }
                displayText.append(contact2);
            }
            tvFamilyContacts.setText(displayText.toString());
            tvFamilyContacts.setTextColor(getResources().getColor(R.color.white, null));
        } else {
            tvFamilyContacts.setText("未设置");
            tvFamilyContacts.setTextColor(0xFF999999); // 灰色 #999999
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
        
        // 手机号点击
        if (llPhone != null) {
            llPhone.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                showBindingDialog("绑定手机号", "此功能暂未开放");
            });
        }
        
        // 微信点击
        if (llWechat != null) {
            llWechat.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                showBindingDialog("绑定微信", "此功能暂未开放");
            });
        }
        
        // 修改密码点击
        if (llChangePassword != null) {
            llChangePassword.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                showChangePasswordDialog();
            });
        }
        
        // 亲情号点击
        if (llFamilyContacts != null) {
            llFamilyContacts.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                showFamilyContactsDialog();
            });
        }
        
        // 删除账号
        tvDeleteAccount.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            showDeleteAccountDialog();
        });
    }
    
    /**
     * 显示绑定对话框（通用方法，避免代码重复）
     */
    private void showBindingDialog(String title, String message) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setCancelable(true);
        
        // 加载自定义布局
        android.view.View dialogView = android.view.LayoutInflater.from(this)
                .inflate(R.layout.dialog_message, null);
        builder.setView(dialogView);
        
        // 创建对话框
        AlertDialog dialog = builder.create();
        
        // 设置对话框背景透明，显示圆角
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
        // 设置标题和消息
        android.widget.TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        android.widget.TextView tvMessage = dialogView.findViewById(R.id.tv_message);
        tvTitle.setText(title);
        tvMessage.setText(message);
        
        // 获取按钮
        android.widget.TextView btnConfirm = dialogView.findViewById(R.id.btn_confirm);
        
        // 确定按钮点击事件
        btnConfirm.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            dialog.dismiss();
        });
        
        // 显示对话框
        dialog.show();
    }
    
    /**
     * 显示修改密码对话框
     */
    private void showChangePasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setCancelable(true);
        
        // 加载自定义布局
        android.view.View dialogView = android.view.LayoutInflater.from(this)
                .inflate(R.layout.dialog_message, null);
        builder.setView(dialogView);
        
        // 创建对话框
        AlertDialog dialog = builder.create();
        
        // 设置对话框背景透明，显示圆角
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
        // 设置标题和消息
        android.widget.TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        android.widget.TextView tvMessage = dialogView.findViewById(R.id.tv_message);
        tvTitle.setText("修改密码");
        tvMessage.setText("此功能暂未开放");
        
        // 获取按钮
        android.widget.TextView btnConfirm = dialogView.findViewById(R.id.btn_confirm);
        
        // 确定按钮点击事件
        btnConfirm.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            dialog.dismiss();
        });
        
        // 显示对话框
        dialog.show();
    }
    
    /**
     * 显示亲情号设置对话框
     */
    private void showFamilyContactsDialog() {
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String contact1 = prefs.getString(KEY_FAMILY_CONTACT_1, "");
        String contact2 = prefs.getString(KEY_FAMILY_CONTACT_2, "");
        
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setCancelable(true);
        
        // 加载自定义布局
        android.view.View dialogView = android.view.LayoutInflater.from(this)
                .inflate(R.layout.dialog_family_contacts, null);
        builder.setView(dialogView);
        
        // 创建对话框
        AlertDialog dialog = builder.create();
        
        // 设置对话框背景透明，显示圆角
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
        // 获取输入框
        android.widget.EditText etContact1 = dialogView.findViewById(R.id.et_contact1);
        android.widget.EditText etContact2 = dialogView.findViewById(R.id.et_contact2);
        
        // 设置已有值
        if (!contact1.isEmpty()) {
            etContact1.setText(contact1);
        }
        if (!contact2.isEmpty()) {
            etContact2.setText(contact2);
        }
        
        // 获取按钮
        android.widget.TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        android.widget.TextView btnSave = dialogView.findViewById(R.id.btn_save);
        
        // 取消按钮点击事件
        btnCancel.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            dialog.dismiss();
        });
        
        // 保存按钮点击事件
        btnSave.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            
            String phone1 = etContact1.getText().toString().trim();
            String phone2 = etContact2.getText().toString().trim();
            
            // 验证手机号格式（11位数字）
            if (!phone1.isEmpty() && phone1.length() != 11) {
                ModernDialog.showShort(this, "亲情号1格式不正确");
                return;
            }
            if (!phone2.isEmpty() && phone2.length() != 11) {
                ModernDialog.showShort(this, "亲情号2格式不正确");
                return;
            }
            
            // 保存亲情号
            prefs.edit()
                .putString(KEY_FAMILY_CONTACT_1, phone1)
                .putString(KEY_FAMILY_CONTACT_2, phone2)
                .apply();
            
            // 自动添加亲情号到家庭成员
            FamilySyncManager familySyncManager = FamilySyncManager.getInstance(AccountSecurityActivity.this);
            
            // 添加亲情号1（妈妈）
            if (!phone1.isEmpty() && phone1.length() == 11) {
                List<FamilySyncManager.FamilyMember> existingMembers = familySyncManager.getFamilyMembers();
                boolean exists = false;
                for (FamilySyncManager.FamilyMember member : existingMembers) {
                    if (member.phone.equals(phone1)) {
                        exists = true;
                        break;
                    }
                }
                if (!exists) {
                    familySyncManager.addFamilyMember("妈妈", phone1, "妈妈");
                }
            }
            
            // 添加亲情号2（爸爸）
            if (!phone2.isEmpty() && phone2.length() == 11) {
                List<FamilySyncManager.FamilyMember> existingMembers = familySyncManager.getFamilyMembers();
                boolean exists = false;
                for (FamilySyncManager.FamilyMember member : existingMembers) {
                    if (member.phone.equals(phone2)) {
                        exists = true;
                        break;
                    }
                }
                if (!exists) {
                    familySyncManager.addFamilyMember("爸爸", phone2, "爸爸");
                }
            }
            
            // 更新显示
            loadFamilyContacts();
            ModernDialog.showShort(this, "保存成功");
            dialog.dismiss();
        });
        
        // 显示对话框
        dialog.show();
    }
    
    /**
     * 显示删除账号对话框
     */
    private void showDeleteAccountDialog() {
        // 创建自定义对话框
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setCancelable(true);
        
        // 加载自定义布局
        android.view.View dialogView = android.view.LayoutInflater.from(this)
                .inflate(R.layout.dialog_confirm, null);
        builder.setView(dialogView);
        
        // 创建对话框
        AlertDialog dialog = builder.create();
        
        // 设置对话框背景透明，显示圆角
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
        // 设置标题和消息
        android.widget.TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        android.widget.TextView tvMessage = dialogView.findViewById(R.id.tv_message);
        tvTitle.setText("删除账号");
        tvMessage.setText("确定要删除账号吗？\n此操作不可恢复！");
        
        // 获取按钮
        android.widget.TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        android.widget.TextView btnConfirm = dialogView.findViewById(R.id.btn_confirm);
        
        // 取消按钮点击事件
        btnCancel.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            dialog.dismiss();
        });
        
        // 确定按钮点击事件
        btnConfirm.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            dialog.dismiss();
            // 执行删除账号操作
            userManager.logout(() -> {
                ModernDialog.showShort(this, "账号已删除");
                // 跳转到登录页面
                Intent intent = new Intent(AccountSecurityActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        });
        
        // 显示对话框
        dialog.show();
    }
}
