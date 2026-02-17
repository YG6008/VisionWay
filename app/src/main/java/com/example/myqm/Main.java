
package com.example.myqm;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;

public class Main extends AppCompatActivity {
    private static final int REQUEST_CODE_PERMISSIONS = 100;

    private TextView cshdw;
    private ImageView dw;
    private RelativeLayout overlay;
    private Button cancelButton;
    private boolean hasLocationPermission = false;
    private boolean hasCallPermission = false;
    private boolean hasGotLocation = false;
    private LocationManager locationManager;
    private CountDownTimer countDownTimer;
    private VibrationHelper vibrationHelper;
    private BreathingLightHelper breathingLightHelper; // 呼吸灯效果

    private String[] allRequiredPermissions = new String[]{
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.CALL_PHONE
    };

    // 注册ActivityResultLauncher，用于拨打电话权限请求
    private ActivityResultLauncher<String> requestCallPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    hasCallPermission = true;
                } else {
                    ModernDialog.showShort(this, "拨打电话权限被拒绝");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // 如果是真正的应用启动（不是recreate导致的），检查是否需要恢复语言设置
        // savedInstanceState == null 表示是首次创建或进程被杀死后重新创建
        // savedInstanceState != null 表示是配置变更恢复（包括recreate）
        // 语言设置现在默认保存，无需检查保存偏好
        
        setContentView(LayoutResourceManager.getMainLayout(this));

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets status = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            Insets nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(0, status.top, 0, nav.bottom);
            return insets;
        });

        // 初始化视图组件
        cshdw = findViewById(R.id.cshdw);
        dw = findViewById(R.id.dw);
        overlay = findViewById(R.id.overlay);
        cancelButton = findViewById(R.id.cancelButton);
        Button floatEmergency = findViewById(R.id.floatEmergencyButton);
        
        // #region agent log - Debug SOS icon shape
        // 性能优化：缓存TextView引用，文件I/O移到后台线程
        TextView sosTextView = findViewById(R.id.textView);
        if (sosTextView != null) {
            sosTextView.post(() -> {
                // 性能优化：文件I/O操作移到后台线程，避免阻塞主线程
                final TextView finalSosTextView = sosTextView;
                new Thread(() -> {
                    try {
                        java.io.FileWriter fw = new java.io.FileWriter("d:\\Android Studio Space\\MyQM\\.cursor\\debug.log", true);
                        fw.write(String.format("{\"id\":\"log_%d_%s\",\"timestamp\":%d,\"location\":\"Main.java:95\",\"message\":\"SOS TextView dimensions\",\"data\":{\"width\":%d,\"height\":%d,\"measuredWidth\":%d,\"measuredHeight\":%d,\"layoutWidth\":%d,\"layoutHeight\":%d},\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"A\"}\n",
                            System.currentTimeMillis(), java.util.UUID.randomUUID().toString().substring(0, 8),
                            System.currentTimeMillis(),
                            finalSosTextView.getWidth(), finalSosTextView.getHeight(),
                            finalSosTextView.getMeasuredWidth(), finalSosTextView.getMeasuredHeight(),
                            finalSosTextView.getLayoutParams().width, finalSosTextView.getLayoutParams().height));
                        fw.close();
                    } catch (Exception e) {}
                }).start();
            });
        }
        // #endregion

        // 初始化震动器
        vibrationHelper = new VibrationHelper(this);
        
        // 初始化呼吸灯效果辅助类
        breathingLightHelper = new BreathingLightHelper();

        // BottomNavigation和ViewPager初始化
        setupBottomNavigation();

        // 设置点击事件
        floatEmergency.setOnClickListener(v -> handleEmergencyButtonClick());
        dw.setOnClickListener(v -> handleLocationButtonClick());
        cancelButton.setOnClickListener(v -> cancelCountDown());

        // 应用字体大小到所有TextView（延迟执行，确保视图已完全创建）
        root.post(() -> {
            FontSizeHelper.applyFontSizeToActivity(this);
        });

        // 请求所有危险权限
        requestAllRequiredPermissions();

        // 设备定制：vivo X100 Ultra
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigationView = findViewById(R.id.dbdhl);
        bottomNavigationView.setItemIconTintList(null);
        ViewPager2 viewPager = findViewById(R.id.viewPager);
        ViewPagerAdapter adapter = new ViewPagerAdapter(this);
        viewPager.setAdapter(adapter);
        // 设置offscreenPageLimit，减少Fragment的创建和销毁
        viewPager.setOffscreenPageLimit(2); // 保持左右各2个Fragment在内存中
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            // 添加震动反馈
            vibrationHelper.vibrate(30);
            if (itemId == R.id.menu_item_1) viewPager.setCurrentItem(0);
            else if (itemId == R.id.menu_item_2) viewPager.setCurrentItem(1);
            else if (itemId == R.id.menu_item_3) viewPager.setCurrentItem(2);
            else if (itemId == R.id.menu_item_4) viewPager.setCurrentItem(3);
            else return false;
            return true;
        });
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                bottomNavigationView.getMenu().getItem(position).setChecked(true);
            }
        });
    }

    private void requestAllRequiredPermissions() {
        List<String> permissionsToRequest = new ArrayList<>();

        for (String permission : allRequiredPermissions) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(permission);
            }
        }

        if (!permissionsToRequest.isEmpty()) {
            requestPermissions(permissionsToRequest.toArray(new String[0]), REQUEST_CODE_PERMISSIONS);
        } else {
            onAllPermissionsGranted();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            boolean allGranted = true;

            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }

            if (allGranted) {
                vibrationHelper.vibrate(50);
                onAllPermissionsGranted();
            } else {
                vibrationHelper.vibrate(100);
                ModernDialog.showShort(this, "部分权限被拒绝，功能可能受限");
            }
        }
    }

    private void onAllPermissionsGranted() {
        // 更新权限状态
        hasLocationPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        hasCallPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;

        // 只在未初始化时初始化位置管理器
        if (locationManager == null) {
            locationManager = LocationManager.getInstance(this);
        }
    }

    // 定位相关逻辑
    private void handleLocationButtonClick() {
        vibrationHelper.vibrate(30);
        if (!hasLocationPermission) {
            ModernDialog.showShort(this, "需要定位权限");
            return;
        }

        if (hasGotLocation) {
            ModernDialog.showShort(this, "已获取到您的位置信息");
            return;
        }

        if (locationManager != null) {
            // 尝试获取当前位置
            android.location.Location currentLocation = locationManager.getCurrentLocation();
            if (currentLocation != null) {
                // 已有位置信息
                String address = locationManager.getCurrentAddress();
                if (address != null) {
                    cshdw.setText(address);
                    hasGotLocation = true;
                    vibrationHelper.vibrate(50);
                    ModernDialog.showShort(this, "已获取到您的位置信息");
                } else {
                    cshdw.setText("未知地址");
                    hasGotLocation = true;
                    vibrationHelper.vibrate(50);
                    ModernDialog.showShort(this, "已获取到您的位置信息");
                }
            } else {
                // 尝试启动位置更新
                boolean started = locationManager.startLocationUpdates(location -> {
                    runOnUiThread(() -> {
                        String address = locationManager.getCurrentAddress();
                        if (address != null) {
                            cshdw.setText(address);
                        } else {
                            cshdw.setText("未知地址");
                        }
                        hasGotLocation = true;
                        vibrationHelper.vibrate(50);
                        ModernDialog.showShort(this, "已获取到您的位置信息");
                        locationManager.stopLocationUpdates();
                    });
                });

                if (!started) {
                    ModernDialog.showShort(this, "无法获取位置信息，请检查定位服务是否开启");
                    // 回退到模拟位置更新
                    simulateLocationUpdate();
                }
            }
        } else {
            ModernDialog.showShort(this, "位置服务未初始化");
            // 回退到模拟位置更新
            simulateLocationUpdate();
        }
    }

    private void simulateLocationUpdate() {
        if (locationManager != null) {
            locationManager.simulateLocationUpdate(39.9042, 116.4074); // 北京天安门坐标
        } else {
            // 直接更新UI
            runOnUiThread(() -> {
                if (!hasGotLocation) {
                    cshdw.setText("未知地址");
                    hasGotLocation = true;
                    vibrationHelper.vibrate(50);
                    ModernDialog.showShort(Main.this, "已获取到您的位置信息");
                }
            });
        }
    }

    // 紧急按钮逻辑
    private void handleEmergencyButtonClick() {
        vibrationHelper.vibrate(100);
        overlay.setVisibility(View.VISIBLE);
        cancelButton.setVisibility(View.VISIBLE);
        
        // 启动呼吸灯效果
        TextView sosTextView = findViewById(R.id.textView);
        if (sosTextView != null && breathingLightHelper != null) {
            breathingLightHelper.startBreathing(sosTextView);
        }
        
        // #region agent log - Debug SOS icon when visible
        // 性能优化：缓存TextView引用，文件I/O移到后台线程
        if (sosTextView != null) {
            sosTextView.post(() -> {
                // 性能优化：文件I/O操作移到后台线程，避免阻塞主线程
                final TextView finalSosTextView = sosTextView;
                new Thread(() -> {
                    try {
                        java.io.FileWriter fw = new java.io.FileWriter("d:\\Android Studio Space\\MyQM\\.cursor\\debug.log", true);
                        fw.write(String.format("{\"id\":\"log_%d_%s\",\"timestamp\":%d,\"location\":\"Main.java:272\",\"message\":\"SOS TextView visible dimensions\",\"data\":{\"width\":%d,\"height\":%d,\"measuredWidth\":%d,\"measuredHeight\":%d,\"paddingLeft\":%d,\"paddingRight\":%d,\"paddingTop\":%d,\"paddingBottom\":%d},\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"B\"}\n",
                            System.currentTimeMillis(), java.util.UUID.randomUUID().toString().substring(0, 8),
                            System.currentTimeMillis(),
                            finalSosTextView.getWidth(), finalSosTextView.getHeight(),
                            finalSosTextView.getMeasuredWidth(), finalSosTextView.getMeasuredHeight(),
                            finalSosTextView.getPaddingLeft(), finalSosTextView.getPaddingRight(),
                            finalSosTextView.getPaddingTop(), finalSosTextView.getPaddingBottom()));
                        fw.close();
                    } catch (Exception e) {}
                }).start();
            });
        }
        // #endregion
        
        startCountDownTimer();
    }

    private void startCountDownTimer() {
        if (countDownTimer != null) countDownTimer.cancel();
        countDownTimer = new CountDownTimer(5000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {}

            @Override
            public void onFinish() {
                makePhoneCall("tel:13009632051");
            }
        }.start();
    }

    private void makePhoneCall(String phoneNumber) {
        if (hasCallPermission) {
            Intent intent = new Intent(Intent.ACTION_CALL);
            intent.setData(Uri.parse(phoneNumber));
            startActivity(intent);
        } else {
            requestCallPermissionLauncher.launch(Manifest.permission.CALL_PHONE);
            ModernDialog.showShort(this, "正在请求拨打电话权限...");
        }
    }

    public void cancelCountDown() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
            vibrationHelper.vibrate(30);
            ModernDialog.showShort(this, "紧急求助已取消");
            overlay.setVisibility(View.GONE);
            cancelButton.setVisibility(View.GONE);
            
            // 停止呼吸灯效果
            if (breathingLightHelper != null) {
                breathingLightHelper.stopBreathing();
            }
        }
    }

    private boolean hasCheckedPermissions = false;
    
    @Override
    protected void onResume() {
        super.onResume();
        // 应用字体大小到所有TextView
        FontSizeHelper.applyFontSizeToActivity(this);
        // 只在首次启动时检查权限，避免频繁检查导致卡顿
        if (!hasCheckedPermissions) {
            requestAllRequiredPermissions();
            hasCheckedPermissions = true;
        }
        // 语言切换现在通过XML文件实现，无需动态更新
    }

    // applyBilingualText方法已删除，现在通过切换XML文件来实现语言切换

    @Override
    protected void onStop() {
        super.onStop();
        // 语言设置现在默认保存，无需清空
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (locationManager != null) {
            locationManager.release();
        }
        // 语言设置现在默认保存，无需清空
    }


}
