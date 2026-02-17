package com.example.myqm;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import android.widget.Switch;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

/**
 * 家庭协同页面
 */
public class FamilySyncActivity extends AppCompatActivity {
    private TextView tvBack;
    private TextView tvAddMember;
    private TextView tvTest;
    private LinearLayout llMembers;
    private TextView tvEmpty;
    private Switch switchLocationSharing;
    private Switch switchRemoteAssistance;
    private Switch switchFrontCamera;
    private Switch switchBackCamera;
    private LinearLayout llLocationSharing;
    private LinearLayout llRemoteAssistance;
    private LinearLayout llFrontCamera;
    private LinearLayout llBackCamera;
    
    private FamilySyncManager familySyncManager;
    private VibrationHelper vibrationHelper;
    
    private static final String PREFS_NAME = "account_security_prefs";
    private static final String KEY_FAMILY_CONTACT_1 = "family_contact_1";
    private static final String KEY_FAMILY_CONTACT_2 = "family_contact_2";
    private static final String KEY_FRONT_CAMERA_ENABLED = "front_camera_enabled";
    private static final String KEY_BACK_CAMERA_ENABLED = "back_camera_enabled";
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_family_sync);
        
        // 设置状态栏适配
        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets status = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(0, status.top, 0, 0);
            return insets;
        });
        
        // 初始化
        familySyncManager = FamilySyncManager.getInstance(this);
        vibrationHelper = new VibrationHelper(this);
        
        // 初始化视图
        initViews();
        
        // 同步亲情号到家庭成员
        syncFamilyContactsToMembers();
        
        // 加载数据
        loadData();
        
        // 应用字体大小到所有TextView（延迟执行，确保视图已完全创建）
        root.post(() -> {
            FontSizeHelper.applyFontSizeToActivity(this);
        });
        
        // 设置点击事件
        setupClickListeners();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // 应用字体大小到所有TextView
        FontSizeHelper.applyFontSizeToActivity(this);
        // 每次页面恢复时刷新成员列表，确保显示最新数据
        loadFamilyMembers();
    }
    
    /**
     * 初始化视图
     */
    private void initViews() {
        tvBack = findViewById(R.id.tv_back);
        tvAddMember = findViewById(R.id.tv_add_member);
        tvTest = findViewById(R.id.tv_test);
        llMembers = findViewById(R.id.ll_members);
        tvEmpty = findViewById(R.id.tv_empty);
        switchLocationSharing = findViewById(R.id.switch_location_sharing);
        switchRemoteAssistance = findViewById(R.id.switch_remote_assistance);
        switchFrontCamera = findViewById(R.id.switch_front_camera);
        switchBackCamera = findViewById(R.id.switch_back_camera);
        llLocationSharing = findViewById(R.id.ll_location_sharing);
        llRemoteAssistance = findViewById(R.id.ll_remote_assistance);
        llFrontCamera = findViewById(R.id.ll_front_camera);
        llBackCamera = findViewById(R.id.ll_back_camera);
    }
    
    /**
     * 同步亲情号到家庭成员
     */
    private void syncFamilyContactsToMembers() {
        try {
            if (familySyncManager == null) {
                android.util.Log.e("FamilySyncActivity", "syncFamilyContactsToMembers: familySyncManager为null");
                return;
            }
            
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            if (prefs == null) {
                android.util.Log.e("FamilySyncActivity", "syncFamilyContactsToMembers: SharedPreferences为null");
                return;
            }
            
            String contact1 = prefs.getString(KEY_FAMILY_CONTACT_1, "");
            String contact2 = prefs.getString(KEY_FAMILY_CONTACT_2, "");
            
            // 如果设置了亲情号1（妈妈），自动添加为家庭成员
            if (contact1 != null && !contact1.isEmpty() && contact1.length() == 11) {
                // 检查是否已存在
                List<FamilySyncManager.FamilyMember> existingMembers = familySyncManager.getFamilyMembers();
                if (existingMembers != null) {
                    boolean exists = false;
                    for (FamilySyncManager.FamilyMember member : existingMembers) {
                        if (member != null && member.phone != null && member.phone.equals(contact1)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        familySyncManager.addFamilyMember("妈妈", contact1, "妈妈");
                    }
                }
            }
            
            // 如果设置了亲情号2（爸爸），自动添加为家庭成员
            if (contact2 != null && !contact2.isEmpty() && contact2.length() == 11) {
                // 检查是否已存在
                List<FamilySyncManager.FamilyMember> existingMembers = familySyncManager.getFamilyMembers();
                if (existingMembers != null) {
                    boolean exists = false;
                    for (FamilySyncManager.FamilyMember member : existingMembers) {
                        if (member != null && member.phone != null && member.phone.equals(contact2)) {
                            exists = true;
                            break;
                        }
                    }
                    if (!exists) {
                        familySyncManager.addFamilyMember("爸爸", contact2, "爸爸");
                    }
                }
            }
        } catch (Exception e) {
            android.util.Log.e("FamilySyncActivity", "syncFamilyContactsToMembers异常: " + e.getMessage(), e);
        }
    }
    
    /**
     * 加载数据
     */
    private void loadData() {
        try {
            if (familySyncManager == null) {
                android.util.Log.e("FamilySyncActivity", "loadData: familySyncManager为null");
                return;
            }
            
            // 加载家庭成员列表
            loadFamilyMembers();
            
            // 加载功能开关状态
            boolean remoteAssistanceEnabled = familySyncManager.isRemoteAssistanceEnabled();
            if (switchRemoteAssistance != null) {
                switchRemoteAssistance.setChecked(remoteAssistanceEnabled);
            }
            
            // 加载摄像头开关状态
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            if (prefs == null) {
                android.util.Log.e("FamilySyncActivity", "loadData: SharedPreferences为null");
                return;
            }
            
            boolean frontCameraEnabled = prefs.getBoolean(KEY_FRONT_CAMERA_ENABLED, false);
            boolean backCameraEnabled = prefs.getBoolean(KEY_BACK_CAMERA_ENABLED, false);
            
            // 如果远程协助已开启，自动开启"打开前摄像头"和"位置共享"
            if (remoteAssistanceEnabled) {
                if (switchFrontCamera != null) {
                    switchFrontCamera.setChecked(true);
                }
                if (switchLocationSharing != null) {
                    switchLocationSharing.setChecked(true);
                }
                familySyncManager.setLocationSharingEnabled(true);
                prefs.edit()
                    .putBoolean(KEY_FRONT_CAMERA_ENABLED, true)
                    .apply();
                // 打开后摄像头保持关闭状态
                if (switchBackCamera != null) {
                    switchBackCamera.setChecked(false);
                }
                prefs.edit()
                    .putBoolean(KEY_BACK_CAMERA_ENABLED, false)
                    .apply();
            } else {
                if (switchLocationSharing != null) {
                    switchLocationSharing.setChecked(familySyncManager.isLocationSharingEnabled());
                }
                if (switchFrontCamera != null) {
                    switchFrontCamera.setChecked(frontCameraEnabled);
                }
                if (switchBackCamera != null) {
                    switchBackCamera.setChecked(backCameraEnabled);
                }
            }
            
            // 根据远程协助状态更新其他开关的可用性
            updateOtherSwitchesAvailability(remoteAssistanceEnabled);
        } catch (Exception e) {
            android.util.Log.e("FamilySyncActivity", "loadData异常: " + e.getMessage(), e);
        }
    }
    
    /**
     * 加载家庭成员列表
     */
    private void loadFamilyMembers() {
        try {
            if (llMembers == null) {
                android.util.Log.e("FamilySyncActivity", "loadFamilyMembers: llMembers为null");
                return;
            }
            if (familySyncManager == null) {
                android.util.Log.e("FamilySyncActivity", "loadFamilyMembers: familySyncManager为null");
                return;
            }
            
            // 清空现有视图
            llMembers.removeAllViews();
            
            // 获取成员列表
            List<FamilySyncManager.FamilyMember> members = familySyncManager.getFamilyMembers();
            android.util.Log.d("FamilySyncActivity", "loadFamilyMembers: 获取到 " + (members != null ? members.size() : 0) + " 个成员");
            
            if (members == null || members.isEmpty()) {
                android.util.Log.d("FamilySyncActivity", "loadFamilyMembers: 成员列表为空，显示空状态");
                if (tvEmpty != null) {
                    tvEmpty.setVisibility(View.VISIBLE);
                }
            } else {
                android.util.Log.d("FamilySyncActivity", "loadFamilyMembers: 开始创建成员视图");
                if (tvEmpty != null) {
                    tvEmpty.setVisibility(View.GONE);
                }
                
                for (int i = 0; i < members.size(); i++) {
                    FamilySyncManager.FamilyMember member = members.get(i);
                    if (member == null) {
                        android.util.Log.w("FamilySyncActivity", "loadFamilyMembers: 成员 " + i + " 为null，跳过");
                        continue;
                    }
                    android.util.Log.d("FamilySyncActivity", "loadFamilyMembers: 创建成员视图 - " + member.name + " (" + member.phone + ")");
                    View memberView = createMemberView(member);
                    if (memberView != null) {
                        llMembers.addView(memberView);
                        android.util.Log.d("FamilySyncActivity", "loadFamilyMembers: 成员视图已添加");
                    } else {
                        android.util.Log.e("FamilySyncActivity", "loadFamilyMembers: 成员视图创建失败 - " + member.name);
                    }
                    
                    // 卡片之间不需要分隔线，卡片本身已经有间距和阴影效果
                }
                
                // 强制刷新布局
                llMembers.requestLayout();
                android.util.Log.d("FamilySyncActivity", "loadFamilyMembers: 完成，共显示 " + members.size() + " 个成员");
            }
        } catch (Exception e) {
            android.util.Log.e("FamilySyncActivity", "loadFamilyMembers异常: " + e.getMessage(), e);
            e.printStackTrace();
        }
    }
    
    /**
     * 创建成员视图（美观的卡片样式）
     */
    private View createMemberView(FamilySyncManager.FamilyMember member) {
        try {
            if (member == null) {
                android.util.Log.e("FamilySyncActivity", "createMemberView: member为null");
                return null;
            }
            
            // 创建外层卡片容器
            com.google.android.material.card.MaterialCardView cardView = new com.google.android.material.card.MaterialCardView(this);
            android.view.ViewGroup.LayoutParams cardLayoutParams = new android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            cardView.setLayoutParams(cardLayoutParams);
            cardView.setRadius(dpToPx(16));
            cardView.setCardElevation(dpToPx(4));
            cardView.setCardBackgroundColor(getResources().getColor(R.color.account_security_bg, null));
            cardView.setStrokeWidth(0);
            cardView.setUseCompatPadding(true);
            cardView.setPreventCornerOverlap(false);
            
            // 设置外边距
            android.view.ViewGroup.MarginLayoutParams cardParams = (android.view.ViewGroup.MarginLayoutParams) cardView.getLayoutParams();
            cardParams.setMargins(0, dpToPx(8), 0, dpToPx(8));
            cardView.setLayoutParams(cardParams);
            
            // 创建内部布局
            LinearLayout contentLayout = new LinearLayout(this);
            contentLayout.setOrientation(LinearLayout.HORIZONTAL);
            contentLayout.setGravity(android.view.Gravity.CENTER_VERTICAL);
            contentLayout.setPadding(dpToPx(16), dpToPx(20), dpToPx(16), dpToPx(20));
            
            LinearLayout.LayoutParams contentParams = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            contentLayout.setLayoutParams(contentParams);
            
            // 创建头像ImageView
            android.widget.ImageView ivAvatar = new android.widget.ImageView(this);
            LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(
                dpToPx(56), dpToPx(56));
            avatarParams.setMargins(0, 0, dpToPx(16), 0);
            ivAvatar.setLayoutParams(avatarParams);
            ivAvatar.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            
            // 根据关系设置不同的默认头像
            int avatarResId = R.drawable.ico; // 默认头像
            String relationship = member.relationship != null ? member.relationship : "其他";
            if (relationship.contains("爸爸") || relationship.contains("父亲")) {
                avatarResId = R.drawable.provider_avatar_1; // 使用第一个头像
            } else if (relationship.contains("妈妈") || relationship.contains("母亲")) {
                avatarResId = R.drawable.provider_avatar_2; // 使用第二个头像
            } else {
                avatarResId = R.drawable.provider_avatar_3; // 使用第三个头像
            }
            ivAvatar.setImageResource(avatarResId);
            
            // 设置头像为圆形（使用CardView包装）
            com.google.android.material.card.MaterialCardView avatarCard = new com.google.android.material.card.MaterialCardView(this);
            LinearLayout.LayoutParams avatarCardParams = new LinearLayout.LayoutParams(
                dpToPx(56), dpToPx(56));
            avatarCardParams.setMargins(0, 0, dpToPx(16), 0);
            avatarCard.setLayoutParams(avatarCardParams);
            avatarCard.setRadius(dpToPx(28)); // 圆形
            avatarCard.setCardElevation(0);
            avatarCard.setCardBackgroundColor(android.graphics.Color.TRANSPARENT);
            avatarCard.setStrokeWidth(dpToPx(2));
            avatarCard.setStrokeColor(getResources().getColor(R.color.profile_divider, null));
            avatarCard.addView(ivAvatar);
            
            contentLayout.addView(avatarCard);
            
            // 创建信息区域
            LinearLayout infoLayout = new LinearLayout(this);
            infoLayout.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(
                0, android.view.ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
            infoLayout.setLayoutParams(infoParams);
            
            // 姓名
            TextView tvName = new TextView(this);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
            String name = member.name != null ? member.name : "";
            tvName.setText(name);
            tvName.setTextColor(getResources().getColor(R.color.profile_text_primary, null));
            tvName.setTextSize(18);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setPadding(0, 0, 0, dpToPx(4));
            infoLayout.addView(tvName);
            
            // 关系
            TextView tvRelationship = new TextView(this);
            tvRelationship.setLayoutParams(new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
            tvRelationship.setText(relationship);
            tvRelationship.setTextColor(getResources().getColor(R.color.profile_text_secondary, null));
            tvRelationship.setTextSize(14);
            infoLayout.addView(tvRelationship);
            
            // 手机号（可选显示）
            if (member.phone != null && !member.phone.isEmpty()) {
                TextView tvPhone = new TextView(this);
                tvPhone.setLayoutParams(new LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
                tvPhone.setText(member.phone);
                tvPhone.setTextColor(getResources().getColor(R.color.profile_text_secondary, null));
                tvPhone.setTextSize(12);
                tvPhone.setPadding(0, dpToPx(4), 0, 0);
                infoLayout.addView(tvPhone);
            }
            
            contentLayout.addView(infoLayout);
            
            // 删除按钮（美化）
            TextView tvDelete = new TextView(this);
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
            tvDelete.setLayoutParams(deleteParams);
            tvDelete.setText("删除");
            tvDelete.setTextColor(getResources().getColor(R.color.profile_button_text, null));
            tvDelete.setTextSize(14);
            tvDelete.setPadding(dpToPx(16), dpToPx(8), dpToPx(16), dpToPx(8));
            tvDelete.setClickable(true);
            tvDelete.setFocusable(true);
            
            // 设置删除按钮背景
            android.graphics.drawable.GradientDrawable deleteBg = new android.graphics.drawable.GradientDrawable();
            deleteBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            deleteBg.setCornerRadius(dpToPx(8));
            deleteBg.setColor(0x1A2877FF); // 半透明蓝色背景
            tvDelete.setBackground(deleteBg);
            
            tvDelete.setOnClickListener(v -> {
                if (vibrationHelper != null) {
                    vibrationHelper.vibrate(50);
                }
                showDeleteMemberDialog(member);
            });
            contentLayout.addView(tvDelete);
            
            // 将内容布局添加到卡片
            cardView.addView(contentLayout);
            
            return cardView;
        } catch (Exception e) {
            android.util.Log.e("FamilySyncActivity", "createMemberView异常: " + e.getMessage(), e);
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * dp转px工具方法
     */
    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
    
    /**
     * 显示删除成员对话框
     */
    private void showDeleteMemberDialog(FamilySyncManager.FamilyMember member) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setCancelable(true);
        
        android.view.View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_confirm, null);
        builder.setView(dialogView);
        
        AlertDialog dialog = builder.create();
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
        android.widget.TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        android.widget.TextView tvMessage = dialogView.findViewById(R.id.tv_message);
        tvTitle.setText("删除成员");
        tvMessage.setText("确定要删除 " + member.name + " 吗？");
        
        android.widget.TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        android.widget.TextView btnConfirm = dialogView.findViewById(R.id.btn_confirm);
        
        btnCancel.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            dialog.dismiss();
        });
        
        btnConfirm.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            familySyncManager.removeFamilyMember(member.id);
            loadFamilyMembers();
            ModernDialog.showShort(this, "已删除");
            dialog.dismiss();
        });
        
        dialog.show();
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
        
        // 测试按钮
        if (tvTest != null) {
            tvTest.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                addTestMembers();
            });
        }
        
        // 添加成员
        tvAddMember.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            showAddMemberDialog();
        });
        
        // 位置共享开关（模拟）
        switchLocationSharing.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // 如果远程协助已开启，不允许单独操作
            if (switchRemoteAssistance.isChecked()) {
                switchLocationSharing.setChecked(true);
                return;
            }
            vibrationHelper.vibrate(30);
            familySyncManager.setLocationSharingEnabled(isChecked);
            ModernDialog.showShort(this, isChecked ? "已开启位置共享（模拟）" : "已关闭位置共享");
        });
        
        // 远程协助开关（模拟）
        switchRemoteAssistance.setOnCheckedChangeListener((buttonView, isChecked) -> {
            vibrationHelper.vibrate(30);
            familySyncManager.setRemoteAssistanceEnabled(isChecked);
            
            if (isChecked) {
                // 打开远程协助时，自动开启"打开前摄像头"和"位置共享"
                SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                
                // 开启前摄像头
                switchFrontCamera.setChecked(true);
                prefs.edit()
                    .putBoolean(KEY_FRONT_CAMERA_ENABLED, true)
                    .apply();
                
                // 开启位置共享
                switchLocationSharing.setChecked(true);
                familySyncManager.setLocationSharingEnabled(true);
                
                // 打开后摄像头保持关闭状态
                switchBackCamera.setChecked(false);
                prefs.edit()
                    .putBoolean(KEY_BACK_CAMERA_ENABLED, false)
                    .apply();
                
                // 禁用"打开前摄像头"、"位置共享"和"打开后摄像头"三个开关
                updateOtherSwitchesAvailability(true);
                
                ModernDialog.showShort(this, "已开启远程协助（模拟），其他功能已自动开启");
            } else {
                // 关闭远程协助时，恢复其他开关的可操作性
                updateOtherSwitchesAvailability(false);
                ModernDialog.showShort(this, "已关闭远程协助");
            }
        });
        
        // 前摄像头开关（模拟）
        switchFrontCamera.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // 如果远程协助已开启，不允许单独操作
            if (switchRemoteAssistance.isChecked()) {
                switchFrontCamera.setChecked(true);
                return;
            }
            vibrationHelper.vibrate(30);
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            prefs.edit().putBoolean(KEY_FRONT_CAMERA_ENABLED, isChecked).apply();
            if (isChecked) {
                // 关闭后摄像头
                switchBackCamera.setChecked(false);
                prefs.edit().putBoolean(KEY_BACK_CAMERA_ENABLED, false).apply();
                ModernDialog.showShort(this, "已打开前摄像头（模拟）");
            } else {
                ModernDialog.showShort(this, "已关闭前摄像头");
            }
        });
        
        // 后摄像头开关（模拟）
        switchBackCamera.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // 如果远程协助已开启，不允许单独操作
            if (switchRemoteAssistance.isChecked()) {
                switchBackCamera.setChecked(true);
                return;
            }
            vibrationHelper.vibrate(30);
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            prefs.edit().putBoolean(KEY_BACK_CAMERA_ENABLED, isChecked).apply();
            if (isChecked) {
                // 关闭前摄像头
                switchFrontCamera.setChecked(false);
                prefs.edit().putBoolean(KEY_FRONT_CAMERA_ENABLED, false).apply();
                ModernDialog.showShort(this, "已打开后摄像头（模拟）");
            } else {
                ModernDialog.showShort(this, "已关闭后摄像头");
            }
        });
    }
    
    /**
     * 更新其他三个开关的可用性
     * @param remoteAssistanceEnabled 远程协助是否开启
     */
    private void updateOtherSwitchesAvailability(boolean remoteAssistanceEnabled) {
        if (remoteAssistanceEnabled) {
            // 禁用三个开关
            switchLocationSharing.setEnabled(false);
            switchFrontCamera.setEnabled(false);
            switchBackCamera.setEnabled(false);
            
            // 设置灰色效果
            switchLocationSharing.setAlpha(0.4f);
            switchFrontCamera.setAlpha(0.4f);
            switchBackCamera.setAlpha(0.4f);
            
            // 禁用对应的LinearLayout点击
            if (llLocationSharing != null) {
                llLocationSharing.setClickable(false);
                llLocationSharing.setAlpha(0.4f);
            }
            if (llFrontCamera != null) {
                llFrontCamera.setClickable(false);
                llFrontCamera.setAlpha(0.4f);
            }
            if (llBackCamera != null) {
                llBackCamera.setClickable(false);
                llBackCamera.setAlpha(0.4f);
            }
        } else {
            // 恢复三个开关的可用性
            switchLocationSharing.setEnabled(true);
            switchFrontCamera.setEnabled(true);
            switchBackCamera.setEnabled(true);
            
            // 恢复透明度
            switchLocationSharing.setAlpha(1.0f);
            switchFrontCamera.setAlpha(1.0f);
            switchBackCamera.setAlpha(1.0f);
            
            // 恢复对应的LinearLayout点击
            if (llLocationSharing != null) {
                llLocationSharing.setClickable(true);
                llLocationSharing.setAlpha(1.0f);
            }
            if (llFrontCamera != null) {
                llFrontCamera.setClickable(true);
                llFrontCamera.setAlpha(1.0f);
            }
            if (llBackCamera != null) {
                llBackCamera.setClickable(true);
                llBackCamera.setAlpha(1.0f);
            }
        }
    }
    
    // 摄像头功能已改为模拟，不再需要真实实现
    
    /**
     * 显示添加成员对话框（美化版）
     */
    private void showAddMemberDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setCancelable(true);
        
        // 加载自定义布局
        android.view.View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_add_family_member, null);
        builder.setView(dialogView);
        
        // 创建对话框
        AlertDialog dialog = builder.create();
        
        // 设置对话框背景透明，显示圆角
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
        // 获取输入框
        android.widget.EditText etName = dialogView.findViewById(R.id.et_name);
        android.widget.EditText etPhone = dialogView.findViewById(R.id.et_phone);
        android.widget.EditText etRelationship = dialogView.findViewById(R.id.et_relationship);
        
        // 获取按钮
        TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        TextView btnAdd = dialogView.findViewById(R.id.btn_add);
        
        // 取消按钮点击事件
        btnCancel.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            dialog.dismiss();
        });
        
        // 添加按钮点击事件
        btnAdd.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";
            String relationship = etRelationship.getText() != null ? etRelationship.getText().toString().trim() : "";
            
            if (name.isEmpty()) {
                ModernDialog.showShort(this, "请输入姓名");
                return;
            }
            
            if (phone.isEmpty()) {
                ModernDialog.showShort(this, "请输入手机号");
                return;
            }
            
            // 验证手机号格式（11位数字）
            if (phone.length() != 11 || !phone.matches("\\d{11}")) {
                ModernDialog.showShort(this, "手机号格式不正确（需11位数字）");
                return;
            }
            
            if (familySyncManager == null) {
                ModernDialog.showShort(this, "系统错误，请重试");
                return;
            }
            
            // 先检查手机号是否已存在，给出更友好的提示
            List<FamilySyncManager.FamilyMember> existingMembers = familySyncManager.getFamilyMembers();
            if (existingMembers != null) {
                for (FamilySyncManager.FamilyMember member : existingMembers) {
                    if (member != null && member.phone != null && member.phone.equals(phone)) {
                        ModernDialog.showShort(this, "添加失败，该手机号已存在");
                        return;
                    }
                }
            }
            
            if (familySyncManager.addFamilyMember(name, phone, relationship.isEmpty() ? "其他" : relationship)) {
                ModernDialog.showShort(this, "添加成功");
                // 刷新成员列表
                loadFamilyMembers();
                dialog.dismiss();
            } else {
                ModernDialog.showShort(this, "添加失败，请重试");
            }
        });
        
        // 显示对话框
        dialog.show();
    }
    
    /**
     * 添加测试成员
     */
    private void addTestMembers() {
        try {
            if (familySyncManager == null) {
                ModernDialog.showShort(this, "系统错误，请重试");
                return;
            }
            
            // 添加第一个测试成员：XXX 13009632051 爸爸
            boolean success1 = familySyncManager.addFamilyMember("XXX", "13009632051", "爸爸");
            
            // 添加第二个测试成员：XXX 17613248220 妈妈
            boolean success2 = familySyncManager.addFamilyMember("XXX", "17613248220", "妈妈");
            
            // 刷新列表
            loadFamilyMembers();
            
            // 显示结果
            if (success1 && success2) {
                ModernDialog.showShort(this, "测试成员添加成功");
            } else if (success1 || success2) {
                ModernDialog.showShort(this, "部分测试成员添加成功（可能已存在）");
            } else {
                ModernDialog.showShort(this, "测试成员可能已存在");
            }
        } catch (Exception e) {
            android.util.Log.e("FamilySyncActivity", "addTestMembers异常: " + e.getMessage(), e);
            ModernDialog.showShort(this, "添加测试成员失败: " + e.getMessage());
        }
    }
}
