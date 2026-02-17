package com.example.myqm;

import android.app.AlertDialog;
import android.location.Location;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import java.util.List;

public class Wd extends Fragment {
    private VibrationHelper vibrationHelper;
    private UserManager userManager;
    private FavoriteLocationManager favoriteLocationManager;
    private RouteHistoryManager routeHistoryManager;
    private FamilySyncManager familySyncManager;
    private ServiceProviderManager serviceProviderManager;
    private VoicePackManager voicePackManager;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // 性能优化：缓存Context，避免重复调用requireContext()
        android.content.Context context = requireContext();
        
        View view = inflater.inflate(LayoutResourceManager.getWdLayout(context), container, false);

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets s = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            Insets n = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(0, s.top, 0, n.bottom);
            return insets;
        });

        // 初始化震动器
        vibrationHelper = new VibrationHelper(context);
        
        // 初始化管理器
        userManager = UserManager.getInstance(context);
        favoriteLocationManager = FavoriteLocationManager.getInstance(context);
        routeHistoryManager = RouteHistoryManager.getInstance(context);
        familySyncManager = FamilySyncManager.getInstance(context);
        serviceProviderManager = ServiceProviderManager.getInstance(context);
        voicePackManager = VoicePackManager.getInstance(context);

        // 设置各个功能项的点击事件
        setupClickListeners(view);
        
        // 更新用户信息显示
        updateUserInfoDisplay(view);
        
        // 应用字体大小到所有TextView（延迟执行，确保视图已完全创建）
        view.post(() -> {
            FontSizeHelper.applyFontSizeToView(view);
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // 应用字体大小到所有TextView
        if (getView() != null) {
            FontSizeHelper.applyFontSizeToView(getView());
        }
        // 当页面恢复时，刷新VIP状态显示
        View view = getView();
        if (view != null) {
            updateUserInfoDisplay(view);
        }
    }

    /**
     * 更新用户信息显示
     */
    private void updateUserInfoDisplay(View view) {
        TextView avatarText = view.findViewById(R.id.wd_item_avatar);
        ImageView vipImage = view.findViewById(R.id.wd_item_vip);
        
        if (avatarText != null) {
            if (userManager.isLoggedIn()) {
                String username = userManager.getUsername();
                avatarText.setText(username);
                
                // 如果是VIP，显示vip.png图片，否则隐藏图片
                if (vipImage != null) {
                    if (userManager.isVip()) {
                        vipImage.setVisibility(View.VISIBLE);
                        vipImage.setImageResource(R.drawable.vip);
                    } else {
                        vipImage.setVisibility(View.GONE);
                    }
                }
            } else {
                avatarText.setText("点击登录/注册");
                if (vipImage != null) {
                    vipImage.setVisibility(View.GONE);
                }
            }
        }
        // 更新退出登录按钮的可见性
        updateLogoutButtonVisibility(view);
    }

    /**
     * 设置点击事件
     */
    private void setupClickListeners(View view) {
        // 头像和个人资料 - 登录/注册入口
        LinearLayout avatarLayout = view.findViewById(R.id.wd_layout_avatar);
        if (avatarLayout != null) {
            avatarLayout.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                if (userManager.isLoggedIn()) {
                    showUserProfileDialog();
                } else {
                    showLoginRegisterDialog();
                }
            });
        }

        // 账号安全
        LinearLayout accountSecurityLayout = view.findViewById(R.id.zhaq);
        if (accountSecurityLayout != null) {
            accountSecurityLayout.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                if (!userManager.isLoggedIn()) {
                    ModernDialog.showShort(getContext(), "请先登录");
                    return;
                }
                // 跳转到账号安全界面
                android.content.Intent intent = new android.content.Intent(getActivity(), AccountSecurityActivity.class);
                startActivity(intent);
            });
        }

        // VIP会员
        LinearLayout vipLayout = view.findViewById(R.id.wd_layout_vip);
        if (vipLayout != null) {
            vipLayout.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                if (!userManager.isLoggedIn()) {
                    ModernDialog.showShort(getContext(), "请先登录");
                    return;
                }
                showVipDialog();
            });
        }

        // 家庭协同功能
        LinearLayout familySyncLayout = view.findViewById(R.id.wd_layout_family_sync);
        if (familySyncLayout != null) {
            familySyncLayout.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                // VIP检查
                if (!userManager.isLoggedIn()) {
                    ModernDialog.showShort(getContext(), "请先登录");
                    return;
                }
                if (!userManager.isVip()) {
                    String message = getVipRestrictionMessage(getContext());
                    ModernDialog.showShort(getContext(), message);
                    return;
                }
                // 跳转到家庭协同页面
                android.content.Intent intent = new android.content.Intent(getActivity(), FamilySyncActivity.class);
                startActivity(intent);
            });
        }

        // 寻找服务人员
        LinearLayout serviceProviderLayout = view.findViewById(R.id.wd_layout_service_provider);
        if (serviceProviderLayout != null) {
            serviceProviderLayout.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                // VIP检查
                if (!userManager.isLoggedIn()) {
                    ModernDialog.showShort(getContext(), "请先登录");
                    return;
                }
                if (!userManager.isVip()) {
                    String message = getVipRestrictionMessage(getContext());
                    ModernDialog.showShort(getContext(), message);
                    return;
                }
                // 跳转到寻找服务人员页面
                android.content.Intent intent = new android.content.Intent(getActivity(), ServiceProviderActivity.class);
                startActivity(intent);
            });
        }

        // 语音包商店
        LinearLayout voicePackLayout = view.findViewById(R.id.wd_layout_voice_pack);
        if (voicePackLayout != null) {
            voicePackLayout.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                showVoicePackStoreDialog();
            });
        }

        // 退出登录按钮
        android.widget.Button btnLogout = view.findViewById(R.id.btn_logout);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                performLogout();
            });
            // 根据登录状态显示/隐藏按钮
            updateLogoutButtonVisibility(view);
        }
    }
    
    /**
     * 更新退出登录按钮的显示状态
     */
    private void updateLogoutButtonVisibility(View view) {
        android.widget.Button btnLogout = view.findViewById(R.id.btn_logout);
        if (btnLogout != null) {
            btnLogout.setVisibility(userManager.isLoggedIn() ? View.VISIBLE : View.GONE);
        }
    }
    
    /**
     * 执行登出
     */
    private void performLogout() {
        // 创建自定义对话框
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setCancelable(true);
        
        // 加载自定义布局
        android.view.View dialogView = android.view.LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_logout_confirm, null);
        builder.setView(dialogView);
        
        // 创建对话框
        android.app.AlertDialog dialog = builder.create();
        
        // 设置对话框背景透明，显示圆角
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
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
            userManager.logout(() -> {
                // 登出成功后跳转到登录页面
                android.content.Intent intent = new android.content.Intent(getActivity(), LoginActivity.class);
                intent.setFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                if (getActivity() != null) {
                    getActivity().finish();
                }
            });
        });
        
        // 显示对话框
        dialog.show();
    }

    /**
     * 显示登录/注册对话框
     */
    private void showLoginRegisterDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("登录/注册");
        
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_modern, null);
        TextView messageView = dialogView.findViewById(R.id.dialog_message);
        messageView.setText("请选择操作：");
        
        builder.setView(dialogView);
        builder.setPositiveButton("登录", (dialog, which) -> {
            showLoginDialog();
        });
        builder.setNeutralButton("注册", (dialog, which) -> {
            showRegisterDialog();
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示登录对话框（使用真实API）
     */
    private void showLoginDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("登录");
        
        android.widget.EditText usernameInput = new android.widget.EditText(requireContext());
        usernameInput.setHint("用户名");
        android.widget.EditText passwordInput = new android.widget.EditText(requireContext());
        passwordInput.setHint("密码");
        passwordInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        
        android.widget.LinearLayout layout = new android.widget.LinearLayout(requireContext());
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);
        layout.addView(usernameInput);
        layout.addView(passwordInput);
        
        builder.setView(layout);
        builder.setPositiveButton("登录", (dialog, which) -> {
            String username = usernameInput.getText().toString();
            String password = passwordInput.getText().toString();
            
            // 显示加载提示
            ModernDialog.showShort(getContext(), "正在登录...");
            
            // 使用真实API登录
            userManager.login(username, password, new UserManager.LoginCallback() {
                @Override
                public void onSuccess() {
                    ModernDialog.showShort(getContext(), "登录成功");
                    updateUserInfoDisplay(getView());
                }
                
                @Override
                public void onError(String error) {
                    ModernDialog.showShort(getContext(), "登录失败: " + error);
                }
            });
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示注册对话框（使用真实API）
     */
    private void showRegisterDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("注册");
        
        android.widget.EditText usernameInput = new android.widget.EditText(requireContext());
        usernameInput.setHint("用户名（至少3位）");
        android.widget.EditText passwordInput = new android.widget.EditText(requireContext());
        passwordInput.setHint("密码（至少6位）");
        passwordInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        android.widget.EditText phoneInput = new android.widget.EditText(requireContext());
        phoneInput.setHint("手机号");
        phoneInput.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        
        android.widget.LinearLayout layout = new android.widget.LinearLayout(requireContext());
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);
        layout.addView(usernameInput);
        layout.addView(passwordInput);
        layout.addView(phoneInput);
        
        builder.setView(layout);
        builder.setPositiveButton("注册", (dialog, which) -> {
            String username = usernameInput.getText().toString();
            String password = passwordInput.getText().toString();
            String phone = phoneInput.getText().toString();
            
            // 显示加载提示
            ModernDialog.showShort(getContext(), "正在注册...");
            
            // 使用真实API注册
            userManager.register(username, password, phone, "", new UserManager.RegisterCallback() {
                @Override
                public void onSuccess() {
                    ModernDialog.showShort(getContext(), "注册成功");
                    updateUserInfoDisplay(getView());
                }
                
                @Override
                public void onError(String error) {
                    ModernDialog.showShort(getContext(), "注册失败: " + error);
                }
            });
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示用户资料对话框
     */
    private void showUserProfileDialog() {
        // 跳转到个人资料界面
        android.content.Intent intent = new android.content.Intent(getActivity(), UserProfileActivity.class);
        startActivity(intent);
    }


    /**
     * 显示VIP会员页面
     */
    private void showVipDialog() {
        // 跳转到VIP会员页面
        android.content.Intent intent = new android.content.Intent(getActivity(), VipMemberActivity.class);
        startActivity(intent);
    }

    /**
     * 显示辅助功能对话框（包含新增功能入口）
     */
    private void showAccessibilityFeaturesDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("功能菜单");
        
        String[] features = {
            "收藏地点管理",
            "历史路线记录",
            "家庭协同功能",
            "寻找服务人员",
            "语音包商店",
            "无障碍设施查询"
        };
        
        builder.setItems(features, (dialog, which) -> {
            vibrationHelper.vibrate(30);
            android.content.Intent intent;
            switch (which) {
                case 0:
                    showFavoriteLocationsDialog();
                    break;
                case 1:
                    showRouteHistoryDialog();
                    break;
                case 2:
                    // 跳转到家庭协同页面
                    // VIP检查
                    if (!userManager.isLoggedIn()) {
                        ModernDialog.showShort(getContext(), "请先登录");
                        return;
                    }
                    if (!userManager.isVip()) {
                        String message = getVipRestrictionMessage(getContext());
                        ModernDialog.showShort(getContext(), message);
                        return;
                    }
                    intent = new android.content.Intent(getActivity(), FamilySyncActivity.class);
                    startActivity(intent);
                    break;
                case 3:
                    // 跳转到寻找服务人员页面
                    // VIP检查
                    if (!userManager.isLoggedIn()) {
                        ModernDialog.showShort(getContext(), "请先登录");
                        return;
                    }
                    if (!userManager.isVip()) {
                        String message = getVipRestrictionMessage(getContext());
                        ModernDialog.showShort(getContext(), message);
                        return;
                    }
                    intent = new android.content.Intent(getActivity(), ServiceProviderActivity.class);
                    startActivity(intent);
                    break;
                case 4:
                    showVoicePackStoreDialog();
                    break;
                case 5:
                    showAccessibilityFacilitiesDialog();
                    break;
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示收藏地点对话框
     */
    private void showFavoriteLocationsDialog() {
        List<FavoriteLocationManager.FavoriteLocation> favorites = favoriteLocationManager.getAllFavorites();
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("收藏地点 (" + favorites.size() + ")");
        
        if (favorites.isEmpty()) {
            builder.setMessage("暂无收藏地点\n\n点击确定添加收藏地点");
            builder.setPositiveButton("添加", (dialog, which) -> {
                showAddFavoriteDialog();
            });
        } else {
            String[] locationNames = new String[favorites.size()];
            for (int i = 0; i < favorites.size(); i++) {
                locationNames[i] = favorites.get(i).name + " (" + favorites.get(i).category + ")";
            }
            builder.setItems(locationNames, null);
            builder.setPositiveButton("添加", (dialog, which) -> {
                showAddFavoriteDialog();
            });
        }
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示添加收藏地点对话框
     */
    private void showAddFavoriteDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("添加收藏地点");
        
        android.widget.EditText nameInput = new android.widget.EditText(requireContext());
        nameInput.setHint("地点名称");
        android.widget.EditText addressInput = new android.widget.EditText(requireContext());
        addressInput.setHint("地址");
        
        android.widget.LinearLayout layout = new android.widget.LinearLayout(requireContext());
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);
        layout.addView(nameInput);
        layout.addView(addressInput);
        
        builder.setView(layout);
        builder.setPositiveButton("添加", (dialog, which) -> {
            String name = nameInput.getText().toString();
            String address = addressInput.getText().toString();
            if (!name.isEmpty() && !address.isEmpty()) {
                // 使用当前位置作为坐标（实际应该从地图选择）
                LocationManager locationManager = LocationManager.getInstance(requireContext());
                android.location.Location location = locationManager.getCurrentLocation();
                if (location != null) {
                    favoriteLocationManager.addFavoriteLocation(name, address, 
                        location.getLatitude(), location.getLongitude(), "其他");
                    ModernDialog.showShort(getContext(), "添加成功");
                } else {
                    ModernDialog.showShort(getContext(), "无法获取位置，请先定位");
                }
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示历史路线对话框
     */
    private void showRouteHistoryDialog() {
        List<RouteHistoryManager.RouteHistory> histories = routeHistoryManager.getAllHistories();
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("历史路线 (" + histories.size() + ")");
        
        if (histories.isEmpty()) {
            builder.setMessage("暂无历史记录");
        } else {
            String[] historyTexts = new String[histories.size()];
            for (int i = 0; i < Math.min(histories.size(), 10); i++) {
                RouteHistoryManager.RouteHistory history = histories.get(i);
                historyTexts[i] = history.startAddress + " → " + history.endAddress;
            }
            builder.setItems(historyTexts, null);
            builder.setNeutralButton("清空", (dialog, which) -> {
                routeHistoryManager.clearAllHistories();
                ModernDialog.showShort(getContext(), "已清空历史记录");
            });
        }
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 获取VIP限制提示信息（多语言）
     */
    private String getVipRestrictionMessage(android.content.Context context) {
        String currentLang = LayoutResourceManager.getCurrentLanguage(context);
        switch (currentLang) {
            case LayoutResourceManager.LANG_UY:
                return "VIP ئەزالىقى بولمىغان ئىشلەتكۈچىلەر بۇ ئىقتىدارنى ئىشلىتەلمەيدۇ";
            case LayoutResourceManager.LANG_KK:
                return "VIP мүшелігі жоқ пайдаланушылар бұл функцияны пайдалана алмайды";
            case LayoutResourceManager.LANG_MN:
                return "VIP гишүүнчлэггүй хэрэглэгчид энэ функцийг ашиглах боломжгүй";
            case LayoutResourceManager.LANG_KY:
                return "VIP мүчөлүгү жок колдонуучулар бул функцияны колдоно алышпайт";
            default:
                return "非VIP用户不能使用此功能";
        }
    }
    
    /**
     * 显示家庭协同对话框
     */
    private void showFamilySyncDialog() {
        // 性能优化：缓存Context，避免重复调用requireContext()
        android.content.Context context = requireContext();
        
        try {
            // 检查familySyncManager是否初始化
            if (familySyncManager == null) {
                android.util.Log.e("Wd", "showFamilySyncDialog: familySyncManager为null");
                ModernDialog.showShort(context, "系统错误，请重试");
                return;
            }
            
            List<FamilySyncManager.FamilyMember> members = familySyncManager.getFamilyMembers();
            if (members == null) {
                members = new java.util.ArrayList<>();
            }
            
            boolean sharingEnabled = familySyncManager.isLocationSharingEnabled();
            boolean assistanceEnabled = familySyncManager.isRemoteAssistanceEnabled();
            
            String syncText = "家庭成员 (" + members.size() + "):\n";
            for (FamilySyncManager.FamilyMember member : members) {
                if (member != null && member.name != null) {
                    syncText += "- " + member.name + " (" + (member.relationship != null ? member.relationship : "其他") + ")\n";
                }
            }
            syncText += "\n位置共享: " + (sharingEnabled ? "已开启" : "已关闭") + "\n";
            syncText += "远程协助: " + (assistanceEnabled ? "已开启" : "已关闭");
            
            android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(context);
            builder.setTitle("家庭协同");
            builder.setMessage(syncText);
            builder.setPositiveButton("添加成员", (dialog, which) -> {
                if (getContext() != null && isAdded()) {
                    showAddFamilyMemberDialog();
                }
            });
            builder.setNeutralButton(sharingEnabled ? "关闭位置共享" : "开启位置共享", (dialog, which) -> {
                if (getContext() != null && isAdded() && familySyncManager != null) {
                    familySyncManager.setLocationSharingEnabled(!sharingEnabled);
                    ModernDialog.showShort(context, sharingEnabled ? "已关闭位置共享" : "已开启位置共享");
                }
            });
            builder.setNegativeButton("取消", null);
            builder.show();
        } catch (Exception e) {
            android.util.Log.e("Wd", "showFamilySyncDialog异常: " + e.getMessage(), e);
            ModernDialog.showShort(context, "显示对话框失败: " + e.getMessage());
        }
    }

    /**
     * 显示添加家庭成员对话框
     */
    private void showAddFamilyMemberDialog() {
        // 性能优化：缓存Context，避免在lambda中使用getContext()可能返回null
        android.content.Context context = requireContext();
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(context);
        builder.setTitle("添加家庭成员");
        
        android.widget.EditText nameInput = new android.widget.EditText(context);
        nameInput.setHint("姓名");
        android.widget.EditText phoneInput = new android.widget.EditText(context);
        phoneInput.setHint("手机号");
        phoneInput.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        android.widget.EditText relationshipInput = new android.widget.EditText(context);
        relationshipInput.setHint("关系（如：父亲、母亲）");
        
        android.widget.LinearLayout layout = new android.widget.LinearLayout(context);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);
        layout.addView(nameInput);
        layout.addView(phoneInput);
        layout.addView(relationshipInput);
        
        builder.setView(layout);
        builder.setPositiveButton("添加", (dialog, which) -> {
            // 修复：检查Fragment是否仍然attached，避免崩溃
            if (getContext() == null || !isAdded()) {
                android.util.Log.w("Wd", "Fragment未attached，取消添加家庭成员");
                return;
            }
            
            try {
                String name = nameInput.getText() != null ? nameInput.getText().toString().trim() : "";
                String phone = phoneInput.getText() != null ? phoneInput.getText().toString().trim() : "";
                String relationship = relationshipInput.getText() != null ? relationshipInput.getText().toString().trim() : "";
                
                if (name.isEmpty()) {
                    ModernDialog.showShort(context, "请输入姓名");
                    return;
                }
                
                if (phone.isEmpty()) {
                    ModernDialog.showShort(context, "请输入手机号");
                    return;
                }
                
                // 验证手机号格式（11位数字）
                if (phone.length() != 11 || !phone.matches("\\d{11}")) {
                    ModernDialog.showShort(context, "手机号格式不正确（需11位数字）");
                    return;
                }
                
                // 检查familySyncManager是否初始化
                if (familySyncManager == null) {
                    android.util.Log.e("Wd", "familySyncManager为null");
                    ModernDialog.showShort(context, "系统错误，请重试");
                    return;
                }
                
                if (familySyncManager.addFamilyMember(name, phone, relationship.isEmpty() ? "其他" : relationship)) {
                    ModernDialog.showShort(context, "添加成功");
                } else {
                    ModernDialog.showShort(context, "添加失败，成员可能已存在");
                }
            } catch (Exception e) {
                android.util.Log.e("Wd", "添加家庭成员异常: " + e.getMessage(), e);
                ModernDialog.showShort(context, "添加失败: " + e.getMessage());
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示服务人员对话框（使用真实API）
     */
    private void showServiceProviderDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("寻找服务人员");
        
        String[] serviceTypes = {"导航助手", "陪同出行"};
        builder.setItems(serviceTypes, (dialog, which) -> {
            String serviceType = serviceTypes[which];
            LocationManager locationManager = LocationManager.getInstance(requireContext());
            android.location.Location location = locationManager.getCurrentLocation();
            if (location != null) {
                ModernDialog.showShort(getContext(), "正在搜索服务人员...");
                
                // 使用真实API搜索
                serviceProviderManager.searchNearbyProviders(serviceType, 
                    location.getLatitude(), location.getLongitude(), 
                    new ServiceProviderManager.ProviderSearchCallback() {
                        @Override
                        public void onSuccess(List<ServiceProviderManager.ServiceProvider> providers) {
                            showServiceProviderListDialog(providers, serviceType);
                        }
                        
                        @Override
                        public void onError(String error) {
                            ModernDialog.showShort(getContext(), "搜索失败: " + error);
                        }
                    });
            } else {
                ModernDialog.showShort(getContext(), "无法获取位置，请先定位");
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示服务人员列表对话框
     */
    private void showServiceProviderListDialog(List<ServiceProviderManager.ServiceProvider> providers, String serviceType) {
        if (providers.isEmpty()) {
            ModernDialog.showShort(getContext(), "附近暂无可用服务人员");
            return;
        }
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("可用服务人员 (" + providers.size() + ")");
        
        String[] providerNames = new String[providers.size()];
        for (int i = 0; i < providers.size(); i++) {
            ServiceProviderManager.ServiceProvider provider = providers.get(i);
            providerNames[i] = provider.name + " - " + provider.pricePerHour + "元/小时 (评分: " + provider.rating + ")";
        }
        
        builder.setItems(providerNames, (dialog, which) -> {
            ServiceProviderManager.ServiceProvider provider = providers.get(which);
            String info = "服务人员: " + provider.name + "\n"
                    + "电话: " + provider.phone + "\n"
                    + "价格: " + provider.pricePerHour + "元/小时\n"
                    + "评分: " + provider.rating + "\n"
                    + "完成订单: " + provider.completedOrders;
            ModernDialog.showShort(getContext(), info);
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    /**
     * 显示语音包商店对话框
     */
    private void showVoicePackStoreDialog() {
        List<VoicePackManager.VoicePack> packs = voicePackManager.getAvailableVoicePacks();
        
        // 加载自定义布局
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_voice_pack_store, null);
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setView(dialogView);
        builder.setCancelable(true);
        
        // 创建对话框
        android.app.AlertDialog dialog = builder.create();
        
        // 设置对话框窗口
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            // 设置对话框宽度为屏幕宽度的90%，高度为屏幕高度的80%
            android.util.DisplayMetrics displayMetrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
            int screenWidth = displayMetrics.widthPixels;
            int screenHeight = displayMetrics.heightPixels;
            
            android.view.WindowManager.LayoutParams params = window.getAttributes();
            params.width = (int) (screenWidth * 0.9);
            params.height = (int) (screenHeight * 0.8);
            params.gravity = android.view.Gravity.CENTER;
            window.setAttributes(params);
        }
        
        // 获取列表容器
        LinearLayout listContainer = dialogView.findViewById(R.id.voice_pack_list);
        
        // 性能优化：在循环外缓存常用对象
        android.content.Context context = requireContext();
        android.content.res.Resources resources = getResources();
        String packageName = context.getPackageName();
        android.view.LayoutInflater inflater = LayoutInflater.from(context);
        
        // 获取用户管理器（在循环外定义，避免重复定义）
        UserManager userManager = UserManager.getInstance(context);
        boolean isVip = userManager.isVip();
        
        // 性能优化：在循环外计算cornerRadius
        float cornerRadius = 16 * resources.getDisplayMetrics().density; // 16dp转px
        
        // 性能优化：预创建并复用GradientDrawable对象（避免每次循环都创建新对象）
        android.graphics.drawable.GradientDrawable bgInstalled = new android.graphics.drawable.GradientDrawable();
        bgInstalled.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bgInstalled.setCornerRadius(cornerRadius);
        bgInstalled.setColor(0x1A4CAF50); // 半透明绿色
        
        android.graphics.drawable.GradientDrawable bgFree = new android.graphics.drawable.GradientDrawable();
        bgFree.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bgFree.setCornerRadius(cornerRadius);
        bgFree.setColor(0x1A448AFF); // 半透明蓝色
        
        android.graphics.drawable.GradientDrawable bgVip = new android.graphics.drawable.GradientDrawable();
        bgVip.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bgVip.setCornerRadius(cornerRadius);
        bgVip.setColor(0x1AFFD700); // 半透明金色
        
        android.graphics.drawable.GradientDrawable bgPaid = new android.graphics.drawable.GradientDrawable();
        bgPaid.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
        bgPaid.setCornerRadius(cornerRadius);
        bgPaid.setColor(0x1AFF9800); // 半透明橙色
        
        // 性能优化：预加载资源ID（最多预加载前10个，通常语音包数量不会太多）
        int[] iconResIds = new int[Math.min(packs.size(), 10)];
        for (int i = 0; i < iconResIds.length; i++) {
            String imageName = "p" + (i + 1);
            iconResIds[i] = resources.getIdentifier(imageName, "drawable", packageName);
        }
        
        // 动态创建语音包列表项
        for (int i = 0; i < packs.size(); i++) {
            VoicePackManager.VoicePack pack = packs.get(i);
            View itemView = inflater.inflate(R.layout.item_voice_pack, listContainer, false);
            
            ImageView ivPackIcon = itemView.findViewById(R.id.iv_pack_icon);
            TextView tvPackName = itemView.findViewById(R.id.tv_pack_name);
            TextView tvPackLanguage = itemView.findViewById(R.id.tv_pack_language);
            TextView tvPackStatus = itemView.findViewById(R.id.tv_pack_status);
            
            // 设置语音包头像（使用预加载的资源ID）
            int iconResId = 0;
            if (i < iconResIds.length) {
                iconResId = iconResIds[i];
            } else {
                // 如果超出预加载范围，才动态获取（通常不会发生）
                String imageName = "p" + (i + 1);
                iconResId = resources.getIdentifier(imageName, "drawable", packageName);
            }
            
            if (iconResId != 0) {
                ivPackIcon.setImageResource(iconResId);
            } else {
                // 如果图片不存在，使用默认背景
                ivPackIcon.setImageResource(android.R.color.transparent);
            }
            
            // 设置语音包名称
            tvPackName.setText(pack.name);
            
            // 设置语言信息
            tvPackLanguage.setText(pack.language);
            
            // 设置状态标签（复用预创建的GradientDrawable）
            if (pack.isInstalled) {
                tvPackStatus.setText("已安装");
                tvPackStatus.setTextColor(0xFF4CAF50); // 绿色
                tvPackStatus.setBackground(bgInstalled.getConstantState().newDrawable());
            } else if (pack.isFree) {
                tvPackStatus.setText("免费");
                tvPackStatus.setTextColor(0xFF448AFF); // 蓝色
                tvPackStatus.setBackground(bgFree.getConstantState().newDrawable());
            } else if (isVip) {
                // VIP会员免费使用
                tvPackStatus.setText("会员免费");
                tvPackStatus.setTextColor(0xFFFFD700); // 金色
                tvPackStatus.setBackground(bgVip.getConstantState().newDrawable());
            } else {
                tvPackStatus.setText((pack.price / 100.0) + "元");
                tvPackStatus.setTextColor(0xFFFF9800); // 橙色
                tvPackStatus.setBackground(bgPaid.getConstantState().newDrawable());
            }
            
            // 设置点击事件
            final int index = i;
            itemView.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                VoicePackManager.VoicePack selectedPack = packs.get(index);
                
                if (selectedPack.isInstalled) {
                    // 切换语音包
                    voicePackManager.setCurrentVoicePack(selectedPack.id);
                    ModernDialog.showShort(getContext(), "已切换到: " + selectedPack.name);
                    dialog.dismiss();
                } else if (selectedPack.isFree) {
                    // 安装免费语音包
                    voicePackManager.installVoicePack(selectedPack.id);
                    voicePackManager.setCurrentVoicePack(selectedPack.id);
                    ModernDialog.showShort(getContext(), "已安装: " + selectedPack.name);
                    dialog.dismiss();
                } else if (isVip) {
                    // VIP会员免费使用
                    voicePackManager.installVoicePack(selectedPack.id);
                    voicePackManager.setCurrentVoicePack(selectedPack.id);
                    ModernDialog.showShort(getContext(), "已安装: " + selectedPack.name + "（会员免费）");
                    dialog.dismiss();
                } else {
                    // 购买付费语音包
                    dialog.dismiss();
                    showPurchaseVoicePackDialog(selectedPack);
                }
            });
            
            listContainer.addView(itemView);
        }
        
        // 关闭按钮点击事件
        TextView btnClose = dialogView.findViewById(R.id.btn_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 取消按钮点击事件
        TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 显示对话框
        dialog.show();
    }

    /**
     * 显示购买语音包对话框
     */
    private void showPurchaseVoicePackDialog(VoicePackManager.VoicePack pack) {
        // 性能优化：缓存Context和Resources
        android.content.Context context = requireContext();
        android.content.res.Resources resources = getResources();
        String packageName = context.getPackageName();
        
        // 加载自定义布局
        View dialogView = LayoutInflater.from(context)
                .inflate(R.layout.dialog_purchase_voice_pack, null);
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(context);
        builder.setView(dialogView);
        builder.setCancelable(true);
        
        // 创建对话框
        android.app.AlertDialog dialog = builder.create();
        
        // 设置对话框窗口
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            // 设置对话框宽度为屏幕宽度的85%
            android.util.DisplayMetrics displayMetrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
            int screenWidth = displayMetrics.widthPixels;
            
            android.view.WindowManager.LayoutParams params = window.getAttributes();
            params.width = (int) (screenWidth * 0.85);
            params.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT;
            params.gravity = android.view.Gravity.CENTER;
            window.setAttributes(params);
        }
        
        // 设置语音包信息
        ImageView ivPackIcon = dialogView.findViewById(R.id.iv_pack_icon);
        TextView tvPackName = dialogView.findViewById(R.id.tv_pack_name);
        TextView tvPackLanguage = dialogView.findViewById(R.id.tv_pack_language);
        TextView tvPackDescription = dialogView.findViewById(R.id.tv_pack_description);
        TextView tvPackPrice = dialogView.findViewById(R.id.tv_pack_price);
        
        // 设置语音包头像（根据语音包在列表中的索引）
        List<VoicePackManager.VoicePack> allPacks = voicePackManager.getAvailableVoicePacks();
        int packIndex = -1;
        for (int i = 0; i < allPacks.size(); i++) {
            if (allPacks.get(i).id.equals(pack.id)) {
                packIndex = i;
                break;
            }
        }
        if (ivPackIcon != null && packIndex >= 0) {
            // p1是jpeg格式，其他是jpg格式
            String imageName = "p" + (packIndex + 1);
            int iconResId = resources.getIdentifier(imageName, "drawable", packageName);
            if (iconResId != 0) {
                ivPackIcon.setImageResource(iconResId);
            } else {
                ivPackIcon.setImageResource(android.R.color.transparent);
            }
        }
        
        if (tvPackName != null) {
            tvPackName.setText(pack.name);
        }
        if (tvPackLanguage != null) {
            tvPackLanguage.setText(pack.language);
        }
        if (tvPackDescription != null) {
            tvPackDescription.setText(pack.description);
        }
        // 检查用户是否是VIP会员
        UserManager userManager = UserManager.getInstance(context);
        boolean isVip = userManager.isVip();
        
        if (tvPackPrice != null) {
            if (isVip) {
                // VIP会员免费使用
                tvPackPrice.setText("会员免费");
                tvPackPrice.setTextColor(0xFFFFD700); // 金色
            } else {
                tvPackPrice.setText((pack.price / 100.0) + "元");
                tvPackPrice.setTextColor(0xFFFF9800); // 橙色
            }
        }
        
        // 试听按钮点击事件
        TextView btnPreview = dialogView.findViewById(R.id.btn_preview);
        if (btnPreview != null) {
            btnPreview.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                // 播放试听示例文本
                previewVoicePack(pack);
            });
        }
        
        // 关闭按钮点击事件
        TextView btnClose = dialogView.findViewById(R.id.btn_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 取消按钮点击事件
        TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 购买/使用按钮点击事件
        TextView btnPurchase = dialogView.findViewById(R.id.btn_purchase);
        if (btnPurchase != null) {
            if (isVip) {
                // VIP会员显示"免费使用"
                btnPurchase.setText("免费使用");
            } else {
                // 非VIP会员显示"购买"
                btnPurchase.setText("购买");
            }
            
            btnPurchase.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                if (isVip) {
                    // VIP会员免费使用，直接安装
                    voicePackManager.installVoicePack(pack.id);
                    voicePackManager.setCurrentVoicePack(pack.id);
                    ModernDialog.showShort(getContext(), "已安装: " + pack.name + "（会员免费）");
                    dialog.dismiss();
                } else {
                    // 非VIP会员需要购买
                    if (voicePackManager.purchaseVoicePack(pack.id)) {
                        ModernDialog.showShort(getContext(), "购买成功！");
                        dialog.dismiss();
                    } else {
                        ModernDialog.showShort(getContext(), "购买失败");
                    }
                }
            });
        }
        
        // 显示对话框
        dialog.show();
    }
    
    /**
     * 试听语音包（模拟功能，不实际播放声音）
     */
    private void previewVoicePack(VoicePackManager.VoicePack pack) {
        // 模拟试听功能，只显示提示信息，不实际播放声音
        String previewMessage = "正在试听: " + pack.name + "\n语言: " + pack.language + "\n\n（试听功能为模拟演示）";
        ModernDialog.showShort(getContext(), previewMessage);
    }

    /**
     * 显示无障碍设施对话框（使用真实API）
     */
    private void showAccessibilityFacilitiesDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setTitle("无障碍设施查询");
        
        String[] facilityTypes = {"盲道", "坡道", "电梯", "无障碍卫生间"};
        builder.setItems(facilityTypes, (dialog, which) -> {
            AccessibilityFacilityManager.FacilityType type = null;
            switch (which) {
                case 0:
                    type = AccessibilityFacilityManager.FacilityType.TACTILE_PAVEMENT;
                    break;
                case 1:
                    type = AccessibilityFacilityManager.FacilityType.RAMP;
                    break;
                case 2:
                    type = AccessibilityFacilityManager.FacilityType.ELEVATOR;
                    break;
                case 3:
                    type = AccessibilityFacilityManager.FacilityType.ACCESSIBLE_TOILET;
                    break;
            }
            
            LocationManager locationManager = LocationManager.getInstance(requireContext());
            android.location.Location location = locationManager.getCurrentLocation();
            if (location != null) {
                ModernDialog.showShort(getContext(), "正在搜索无障碍设施...");
                
                AccessibilityFacilityManager facilityManager = 
                    AccessibilityFacilityManager.getInstance(requireContext());
                
                // 使用真实API搜索
                facilityManager.searchNearbyFacilities(location.getLatitude(), 
                    location.getLongitude(), 1000, type,
                    new AccessibilityFacilityManager.FacilitySearchCallback() {
                        @Override
                        public void onSuccess(List<AccessibilityFacilityManager.AccessibilityFacility> facilities) {
                            if (facilities.isEmpty()) {
                                ModernDialog.showShort(getContext(), "附近暂无该类型无障碍设施");
                            } else {
                                String facilityInfo = "找到 " + facilities.size() + " 个设施:\n";
                                for (int i = 0; i < Math.min(facilities.size(), 5); i++) {
                                    facilityInfo += (i + 1) + ". " + facilities.get(i).name + 
                                        " (" + (int)facilities.get(i).distance + "米)\n";
                                }
                                ModernDialog.showShort(getContext(), facilityInfo);
                            }
                        }
                        
                        @Override
                        public void onError(String error) {
                            ModernDialog.showShort(getContext(), "搜索失败: " + error);
                        }
                    });
            } else {
                ModernDialog.showShort(getContext(), "无法获取位置，请先定位");
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

}
