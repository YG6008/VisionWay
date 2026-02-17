package com.example.myqm;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;

import java.util.ArrayList;
import java.util.List;

/**
 * VIP会员页面
 */
public class VipMemberActivity extends AppCompatActivity {
    private TextView tvBack;
    private TextView btnPurchase;
    private ViewPager2 viewPager;
    private LinearLayout llIndicators;
    private VipCardAdapter adapter;
    private UserManager userManager;
    private VibrationHelper vibrationHelper;
    private ViewPager2.OnPageChangeCallback pageChangeCallback;
    
    // VIP特权数据
    private final List<VipPrivilege> privileges = new ArrayList<>();
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vip_member);
        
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
        
        // 应用字体大小到所有TextView（延迟执行，确保视图已完全创建）
        root.post(() -> {
            FontSizeHelper.applyFontSizeToActivity(this);
        });
        
        // 初始化数据
        initPrivileges();
        
        // 初始化视图
        initViews();
        
        // 设置点击事件
        setupClickListeners();
        
        // 设置ViewPager
        setupViewPager();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // 应用字体大小到所有TextView
        FontSizeHelper.applyFontSizeToActivity(this);
    }
    
    /**
     * 初始化VIP特权数据
     */
    private void initPrivileges() {
        // 使用默认图标，如果对应的图片资源存在会在适配器中替换
        int defaultIcon = R.drawable.icoo;
        privileges.add(new VipPrivilege("个性化语音包", "个性化语音包免费使用", getIconResource("vip_icon_voice_pack", defaultIcon)));
        privileges.add(new VipPrivilege("家庭协同功能", "家庭协同功能", getIconResource("vip_icon_family_sync", defaultIcon)));
        privileges.add(new VipPrivilege("专属服务人员匹配", "专属服务人员匹配", getIconResource("vip_icon_service_match", defaultIcon)));
    }
    
    /**
     * 获取图标资源ID，如果资源不存在则返回默认图标
     */
    private int getIconResource(String resourceName, int defaultIcon) {
        int resId = getResources().getIdentifier(resourceName, "drawable", getPackageName());
        return resId != 0 ? resId : defaultIcon;
    }
    
    /**
     * 初始化视图
     */
    private void initViews() {
        tvBack = findViewById(R.id.tv_back);
        btnPurchase = findViewById(R.id.btn_purchase);
        viewPager = findViewById(R.id.viewpager_vip);
        llIndicators = findViewById(R.id.ll_indicators);
        
        // 根据VIP状态更新按钮样式
        if (userManager.isVip()) {
            btnPurchase.setText("您已是VIP会员");
            btnPurchase.setEnabled(false);
            btnPurchase.setClickable(false);
            btnPurchase.setFocusable(false);
            // 设置灰色背景和灰色文字
            btnPurchase.setBackgroundResource(R.drawable.btn_vip_disabled);
            btnPurchase.setTextColor(getResources().getColor(R.color.profile_text_secondary, null));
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
        
        // 购买VIP按钮（只在非VIP状态下可点击）
        if (!userManager.isVip()) {
            btnPurchase.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                purchaseVip();
            });
        }
    }
    
    /**
     * 设置ViewPager
     */
    private void setupViewPager() {
        adapter = new VipCardAdapter(privileges);
        viewPager.setAdapter(adapter);
        
        // 设置ViewPager2属性
        viewPager.setOffscreenPageLimit(1);
        viewPager.setClipToPadding(false);
        viewPager.setClipChildren(false);
        
        // 注意：ViewPager2不支持setPageMargin，间距通过item布局的margin控制
        
        // 创建指示器
        createIndicators();
        
        // 监听页面变化，更新指示器
        pageChangeCallback = new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateIndicators(position);
            }
        };
        viewPager.registerOnPageChangeCallback(pageChangeCallback);
    }
    
    /**
     * 创建指示器
     */
    private void createIndicators() {
        llIndicators.removeAllViews();
        for (int i = 0; i < privileges.size(); i++) {
            View indicator = new View(this);
            int size = 8;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMargins(8, 0, 8, 0);
            indicator.setLayoutParams(params);
            indicator.setBackgroundResource(i == 0 ? R.drawable.indicator_selected : R.drawable.indicator_unselected);
            llIndicators.addView(indicator);
        }
    }
    
    /**
     * 更新指示器
     */
    private void updateIndicators(int position) {
        int childCount = llIndicators.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View indicator = llIndicators.getChildAt(i);
            int resId = i == position ? R.drawable.indicator_selected : R.drawable.indicator_unselected;
            indicator.setBackgroundResource(resId);
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 注销ViewPager2回调，防止内存泄漏
        if (viewPager != null && pageChangeCallback != null) {
            viewPager.unregisterOnPageChangeCallback(pageChangeCallback);
        }
    }
    
    /**
     * 购买VIP
     */
    private void purchaseVip() {
        // 购买VIP（不再区分等级，只有VIP和非VIP）
        userManager.setVip(true, System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000); // 30天
        ModernDialog.showShort(this, "VIP购买成功！");
        
        // 更新按钮状态为灰色不可点击
        btnPurchase.setText("您已是会员");
        btnPurchase.setEnabled(false);
        btnPurchase.setClickable(false);
        btnPurchase.setFocusable(false);
        btnPurchase.setBackgroundResource(R.drawable.btn_vip_disabled);
        btnPurchase.setTextColor(getResources().getColor(R.color.profile_text_secondary, null));
    }
    
    /**
     * VIP特权数据类
     */
    public static class VipPrivilege {
        public String title;
        public String description;
        public int iconResId;
        
        public VipPrivilege(String title, String description, int iconResId) {
            this.title = title;
            this.description = description;
            this.iconResId = iconResId;
        }
    }
}
