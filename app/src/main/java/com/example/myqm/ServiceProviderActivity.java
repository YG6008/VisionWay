package com.example.myqm;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 寻找服务人员页面（类似滴滴打车）
 */
public class ServiceProviderActivity extends AppCompatActivity {
    private TextView tvBack;
    private FrameLayout flStart;
    private FrameLayout flSearching;
    private FrameLayout flProviderInfo;
    private TextView tvStartSearch;
    private RecyclerView rvProviders;
    private ProgressBar pbLoading;
    private TextView tvSearchingText;
    private TextView tvSearchingHint;
    
    private ImageView ivProviderAvatar;
    private TextView tvProviderName;
    private TextView tvServiceType;
    private TextView tvDistance;
    private TextView tvRating;
    private TextView tvOrders;
    private TextView tvPrice;
    private TextView tvCancelOrder;
    private TextView tvContact;
    
    private VibrationHelper vibrationHelper;
    private Handler handler;
    private Random random;
    private ProviderCardAdapter adapter;
    private List<ServiceProviderManager.ServiceProvider> providerList;
    
    private ServiceProviderManager.ServiceProvider currentProvider;
    private String[] searchingHints = {
        "正在匹配附近的服务人员...",
        "正在为您寻找最佳服务人员...",
        "服务人员正在接单中...",
        "即将为您匹配成功..."
    };
    private int hintIndex = 0;
    private Runnable hintRunnable;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_provider);
        
        // 设置状态栏适配
        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets status = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(0, status.top, 0, 0);
            return insets;
        });
        
        // 初始化
        vibrationHelper = new VibrationHelper(this);
        handler = new Handler(Looper.getMainLooper());
        random = new Random();
        
        // 初始化视图
        initViews();
        
        // 应用字体大小到所有TextView（延迟执行，确保视图已完全创建）
        root.post(() -> {
            FontSizeHelper.applyFontSizeToActivity(this);
        });
        
        // 设置点击事件
        setupClickListeners();
        
        // 显示初始界面（显示当前服务人员列表）
        showStartScreen();
        
        // 延迟生成初始数据，避免阻塞onCreate
        handler.post(() -> {
            LocationManager locationManager = LocationManager.getInstance(this);
            android.location.Location location = locationManager.getCurrentLocation();
            if (location != null) {
                generateInitialProviders(location.getLatitude(), location.getLongitude());
            } else {
                // 如果没有位置，使用默认位置
                generateInitialProviders(39.9042, 116.4074);
            }
        });
    }
    
    /**
     * 初始化视图
     */
    private void initViews() {
        tvBack = findViewById(R.id.tv_back);
        flStart = findViewById(R.id.fl_start);
        flSearching = findViewById(R.id.fl_searching);
        flProviderInfo = findViewById(R.id.fl_provider_info);
        tvStartSearch = findViewById(R.id.tv_start_search);
        rvProviders = findViewById(R.id.rv_providers);
        pbLoading = findViewById(R.id.pb_loading);
        tvSearchingText = findViewById(R.id.tv_searching_text);
        tvSearchingHint = findViewById(R.id.tv_searching_hint);
        
        // 初始化RecyclerView（性能优化）
        providerList = new ArrayList<>();
        adapter = new ProviderCardAdapter(providerList);
        adapter.setOnProviderClickListener(provider -> {
            vibrationHelper.vibrate(50);
            showProviderDetail(provider);
        });
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setRecycleChildrenOnDetach(true); // 优化：分离时回收子视图
        rvProviders.setLayoutManager(layoutManager);
        rvProviders.setAdapter(adapter);
        rvProviders.setHasFixedSize(true); // 优化：固定大小
        rvProviders.setItemViewCacheSize(20); // 优化：增加视图缓存到20
        rvProviders.setRecycledViewPool(new RecyclerView.RecycledViewPool()); // 优化：使用独立的回收池
        rvProviders.getRecycledViewPool().setMaxRecycledViews(0, 10); // 优化：设置最大回收数量
        
        ivProviderAvatar = findViewById(R.id.iv_provider_avatar);
        tvProviderName = findViewById(R.id.tv_provider_name);
        tvServiceType = findViewById(R.id.tv_service_type);
        tvDistance = findViewById(R.id.tv_distance);
        tvRating = findViewById(R.id.tv_rating);
        tvOrders = findViewById(R.id.tv_orders);
        tvPrice = findViewById(R.id.tv_price);
        tvCancelOrder = findViewById(R.id.tv_cancel_order);
        tvContact = findViewById(R.id.tv_contact);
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
        
        // 开始寻找按钮
        tvStartSearch.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            startSearching();
        });
        
        // 取消订单
        tvCancelOrder.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            finish();
        });
        
        // 联系服务人员
        tvContact.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            if (currentProvider != null) {
                // 拨打电话
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(android.net.Uri.parse("tel:" + currentProvider.phone));
                startActivity(intent);
            }
        });
    }
    
    /**
     * 显示初始界面
     */
    private void showStartScreen() {
        flStart.setVisibility(View.VISIBLE);
        flSearching.setVisibility(View.GONE);
        flProviderInfo.setVisibility(View.GONE);
    }
    
    private Runnable searchRunnable;
    
    /**
     * 开始搜索服务人员
     */
    private void startSearching() {
        // 取消之前的搜索任务
        if (searchRunnable != null) {
            handler.removeCallbacks(searchRunnable);
        }
        
        // 隐藏初始界面，显示搜索界面
        flStart.setVisibility(View.GONE);
        flSearching.setVisibility(View.VISIBLE);
        flProviderInfo.setVisibility(View.GONE);
        
        // 开始动态提示文字
        startHintAnimation();
        
        // 获取当前位置
        LocationManager locationManager = LocationManager.getInstance(this);
        android.location.Location location = locationManager.getCurrentLocation();
        
        if (location == null) {
            ModernDialog.showShort(this, "无法获取位置，请先定位");
            finish();
            return;
        }
        
        // 模拟搜索过程（2-4秒）
        final double lat = location.getLatitude();
        final double lng = location.getLongitude();
        int searchDelay = 2000 + random.nextInt(2000);
        
        searchRunnable = () -> {
            // 只生成一个服务人员并显示大卡片
            generateSingleProvider(lat, lng);
            searchRunnable = null;
        };
        handler.postDelayed(searchRunnable, searchDelay);
    }
    
    /**
     * 生成初始服务人员列表（页面刚打开时显示）
     */
    private void generateInitialProviders(double latitude, double longitude) {
        // 直接在主线程生成，数据量小不会阻塞
        String[] serviceTypes = {"导航助手", "陪同出行"};
        int count = 3 + random.nextInt(3); // 3-5个服务人员
        
        providerList.clear();
        for (int i = 0; i < count; i++) {
            String serviceType = serviceTypes[random.nextInt(serviceTypes.length)];
            ServiceProviderManager.ServiceProvider provider = createMockProvider(serviceType, latitude, longitude, i);
            providerList.add(provider);
        }
        
        // 使用post延迟更新，避免在onCreate中立即更新UI
        handler.post(() -> adapter.notifyDataSetChanged());
    }
    
    /**
     * 生成单个服务人员（点击开始寻找后）
     */
    private void generateSingleProvider(double latitude, double longitude) {
        String[] serviceTypes = {"导航助手", "陪同出行"};
        String serviceType = serviceTypes[random.nextInt(serviceTypes.length)];
        
        // 只生成一个服务人员
        ServiceProviderManager.ServiceProvider provider = createMockProvider(serviceType, latitude, longitude, 999);
        
        // 显示单个服务人员的大卡片
        showSingleProviderCard(provider);
    }
    
    /**
     * 显示单个服务人员的大卡片
     */
    private void showSingleProviderCard(ServiceProviderManager.ServiceProvider provider) {
        currentProvider = provider;
        
        // 停止提示动画和搜索任务
        stopHintAnimation();
        if (searchRunnable != null) {
            handler.removeCallbacks(searchRunnable);
            searchRunnable = null;
        }
        
        // 隐藏搜索界面和列表，显示单个服务人员大卡片
        flSearching.setVisibility(View.GONE);
        flStart.setVisibility(View.GONE);
        flProviderInfo.setVisibility(View.VISIBLE);
        
        // 更新UI（复用方法）
        updateProviderInfo(provider);
        
        // 震动反馈
        vibrationHelper.vibrate(100);
        
        // 显示提示
        ModernDialog.showShort(this, "服务人员已接单！");
    }
    
    /**
     * 显示服务人员详情
     */
    private void showProviderDetail(ServiceProviderManager.ServiceProvider provider) {
        currentProvider = provider;
        
        // 隐藏列表，显示详情
        flStart.setVisibility(View.GONE);
        flProviderInfo.setVisibility(View.VISIBLE);
        
        // 更新UI（复用方法）
        updateProviderInfo(provider);
        
        // 震动反馈
        vibrationHelper.vibrate(100);
    }
    
    /**
     * 更新服务人员信息（复用方法，避免重复代码）
     */
    private void updateProviderInfo(ServiceProviderManager.ServiceProvider provider) {
        // 设置头像（根据服务人员姓名设置对应的头像）
        int avatarResId;
        String name = provider.name;
        if (name != null) {
            if (name.contains("小张")) {
                avatarResId = R.drawable.provider_avatar_1; // 程序员头像
            } else if (name.contains("小李")) {
                avatarResId = R.drawable.provider_avatar_2; // 超级英雄头像
            } else if (name.contains("小王")) {
                avatarResId = R.drawable.provider_avatar_3; // 黑猫头像
            } else {
                // 默认根据位置设置
                int position = -1;
                if (providerList != null) {
                    for (int i = 0; i < providerList.size(); i++) {
                        if (providerList.get(i).id.equals(provider.id)) {
                            position = i;
                            break;
                        }
                    }
                }
                if (position >= 0) {
                    switch (position % 3) {
                        case 0:
                            avatarResId = R.drawable.provider_avatar_1;
                            break;
                        case 1:
                            avatarResId = R.drawable.provider_avatar_2;
                            break;
                        case 2:
                            avatarResId = R.drawable.provider_avatar_3;
                            break;
                        default:
                            avatarResId = R.drawable.ico;
                            break;
                    }
                } else {
                    avatarResId = R.drawable.ico;
                }
            }
        } else {
            avatarResId = R.drawable.ico;
        }
        
        ivProviderAvatar.setImageResource(avatarResId);
        ivProviderAvatar.setClipToOutline(true);
        
        // 设置信息（直接设置，避免不必要的检查）
        tvProviderName.setText(provider.name);
        tvServiceType.setText(provider.serviceType);
        
        // 格式化距离（简化）
        if (provider.distance < 1.0) {
            tvDistance.setText((int)(provider.distance * 1000) + "米");
        } else {
            tvDistance.setText(String.format("%.1f公里", provider.distance));
        }
        
        // 设置评分和订单数（简化格式化）
        tvRating.setText("评分：" + String.format("%.1f", provider.rating));
        tvOrders.setText("已完成 " + provider.completedOrders + " 单");
        
        // 设置价格（简化格式化）
        tvPrice.setText("¥" + (int)provider.pricePerHour + "/小时");
    }
    
    
    /**
     * 动态提示文字动画（优化：减少更新频率）
     */
    private void startHintAnimation() {
        // 先停止之前的动画
        stopHintAnimation();
        
        hintIndex = 0;
        hintRunnable = new Runnable() {
            @Override
            public void run() {
                if (flSearching != null && flSearching.getVisibility() == View.VISIBLE && tvSearchingHint != null) {
                    tvSearchingHint.setText(searchingHints[hintIndex % searchingHints.length]);
                    hintIndex++;
                    handler.postDelayed(this, 2000); // 增加到2秒，减少更新频率
                }
            }
        };
        handler.postDelayed(hintRunnable, 2000);
    }
    
    /**
     * 停止提示动画
     */
    private void stopHintAnimation() {
        if (hintRunnable != null) {
            handler.removeCallbacks(hintRunnable);
            hintRunnable = null;
        }
    }
    
    
    // 缓存数组，避免重复创建
    private static final String[] SURNAMES = {"张", "李", "王", "刘", "陈", "杨", "赵", "黄", "周", "吴"};
    private static final String[] PHONES = {"13800138001", "13800138002", "13800138003", "13800138004", "13800138005", 
                          "13800138006", "13800138007", "13800138008", "13800138009", "13800138010"};
    
    /**
     * 创建模拟服务人员（优化：使用缓存数组）
     */
    private ServiceProviderManager.ServiceProvider createMockProvider(String serviceType, double latitude, double longitude, int index) {
        // 确保每个服务人员有不同的姓名和电话
        int surnameIndex = (index % SURNAMES.length);
        String name = "小" + SURNAMES[surnameIndex];
        // 价格：15元上下浮动（10-20元）
        double price = 15.0 + (random.nextDouble() - 0.5) * 10.0; // 10-20元
        ServiceProviderManager.ServiceProvider provider = new ServiceProviderManager.ServiceProvider(
            "provider_" + System.currentTimeMillis() + "_" + index,
            name,
            PHONES[surnameIndex],
            serviceType,
            price
        );
        
        // 设置其他属性
        provider.rating = 4.5 + random.nextDouble() * 0.5; // 评分：4.5-5.0
        provider.completedOrders = 50 + random.nextInt(200); // 完成订单数：50-250
        provider.distance = 0.5 + random.nextDouble() * 2.0; // 距离：0.5-2.5公里
        
        return provider;
    }
    
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 清理所有Handler回调，防止内存泄漏
        stopHintAnimation();
        if (searchRunnable != null) {
            handler.removeCallbacks(searchRunnable);
            searchRunnable = null;
        }
        // 清理RecyclerView
        if (rvProviders != null) {
            rvProviders.setAdapter(null);
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // 应用字体大小到所有TextView
        FontSizeHelper.applyFontSizeToActivity(this);
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        // 暂停时停止动画，节省资源
        stopHintAnimation();
    }
}
