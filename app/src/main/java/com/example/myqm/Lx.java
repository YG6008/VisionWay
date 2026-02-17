package com.example.myqm;

import android.app.AlertDialog;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Lx extends Fragment {

    private String routeText;
    private int count = 1;
    private VibrationHelper vibrationHelper;
    private TtsHelper ttsHelper;
    private RouteManager routeManager;
    private RouteManager.Route route1, route2; // 存储两条路线
    private String lastOrigin = ""; // 上一次的起点
    private String lastDestination = ""; // 上一次的终点
    private String currentOriginAddress = ""; // 当前解析后的起点地址
    private String currentDestinationAddress = ""; // 当前解析后的终点地址
    private VoiceNavigationHelper voiceNavigationHelper; // 语音导航助手
    private LocationManager locationManager; // 位置管理器
    private android.location.LocationListener locationListener; // 位置监听器
    // 收藏路线管理
    private boolean isManageMode = false;
    private TextView tvManage;
    private TextView tvDelete1, tvDelete2;
    private RelativeLayout item1Container, item2Container;
    // 历史路线管理
    private boolean isHistoryManageMode = false;
    private TextView tvHistoryManage;
    private TextView tvHistoryDelete1, tvHistoryDelete2;
    private RelativeLayout historyItem1Container, historyItem2Container;
    // 导航对话框和按钮引用（用于更新按钮状态）
    private android.app.AlertDialog navigationDialog;
    private TextView btnNavigationButton;
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // 性能优化：缓存Context，避免重复调用requireContext()
        android.content.Context context = requireContext();
        
        // 根据当前语言加载对应的布局文件
        View view = inflater.inflate(LayoutResourceManager.getLxLayout(context), container, false);

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets s = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            Insets n = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(0, s.top, 0, n.bottom);
            return insets;
        });

        // 初始化震动器
        vibrationHelper = new VibrationHelper(context);

        // 初始化TTS助手
        ttsHelper = TtsHelper.getInstance(context);

        // 初始化路线管理器
        routeManager = RouteManager.getInstance(context);
        
        // 初始化语音导航助手
        voiceNavigationHelper = VoiceNavigationHelper.getInstance(context);
        
        // 初始化位置管理器
        locationManager = LocationManager.getInstance(context);
        
        // 设置位置监听器（用于实时语音导航）
        setupLocationListener();

        LinearLayout tjlx,lslx,sclx;
        lslx = view.findViewById(R.id.lslx);
        tjlx = view.findViewById(R.id.tjlx);
        sclx = view.findViewById(R.id.sclx);
        ImageView cf = view.findViewById(R.id.cf);
        EditText qd = view.findViewById(R.id.qd);
        EditText zd = view.findViewById(R.id.zd);
        TextView btnTest = view.findViewById(R.id.btn_test);
        ImageButton btnSwap = view.findViewById(R.id.btn_swap);
        
        // 交换按钮点击事件：交换起点和终点的文本内容
        if (btnSwap != null) {
            btnSwap.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    // 只交换两个输入框中的文本内容，不交换提示文本
                    String startText = qd.getText().toString();
                    String endText = zd.getText().toString();
                    
                    qd.setText(endText);
                    zd.setText(startText);
                }
            });
        }
        
        // 测试按钮点击事件：自动填充起点和终点
        if (btnTest != null) {
            btnTest.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    // 自动设置起点和终点
                    qd.setText("新疆师范大学");
                    zd.setText("新疆博物馆");
                }
            });
        }
        
        // 初始化时检查推荐路线是否显示，如果显示则隐藏收藏路线
        if (tjlx != null && sclx != null) {
            if (tjlx.getVisibility() == View.VISIBLE) {
                sclx.setVisibility(View.GONE);
            }
        }
        
        // 设置输入框提示文本（现在通过XML文件实现语言切换）
        // 提示文本已在XML文件中定义



        // 设置点击事件
        cf.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrationHelper.vibrate(30);

                if (qd.getText().toString().isEmpty() && zd.getText().toString().isEmpty())
                    ModernDialog.showShort(getContext(), "请输入起点和终点");
                else if (qd.getText().toString().isEmpty() && !(zd.getText().toString().isEmpty()))
                    ModernDialog.showShort(getContext(), "起点不能为空");
                else if (!(qd.getText().toString().isEmpty()) && zd.getText().toString().isEmpty())
                    ModernDialog.showShort(getContext(), "终点不能为空");
                else {
                    String origin = qd.getText().toString().trim();
                    String destination = zd.getText().toString().trim();
                    
                    // 检查起点或终点是否发生变化
                    boolean originChanged = !origin.equals(lastOrigin);
                    boolean destinationChanged = !destination.equals(lastDestination);
                    boolean needReplan = originChanged || destinationChanged;
                    
                    if (needReplan) {
                        // 起点或终点发生变化，重置路线数据并重新规划
                        route1 = null;
                        route2 = null;
                        
                        // 更新保存的起点和终点
                        lastOrigin = origin;
                        lastDestination = destination;
                        
                        // 保存当前输入的起点和终点地址（用于显示详情）
                        currentOriginAddress = origin;
                        currentDestinationAddress = destination;
                        
                        // 隐藏之前的推荐路线（如果有）
                        if (tjlx != null) {
                            tjlx.setVisibility(View.GONE);
                        }
                        // 隐藏之前的路线卡片
                        View route1Container = view.findViewById(R.id.bxlx1_qb);
                        View route2Container = view.findViewById(R.id.bxlx2_qb);
                        if (route1Container != null) {
                            route1Container.setVisibility(View.GONE);
                        }
                        if (route2Container != null) {
                            route2Container.setVisibility(View.GONE);
                        }
                        
                        // 重置路线数据
                        route1 = null;
                        route2 = null;
                        
                        // 只规划步行路线
                        routeManager.planRoute(origin, destination, "walking", new RouteManager.RouteCallback() {
                        @Override
                        public void onRouteSuccess(RouteManager.Route route) {
                                requireActivity().runOnUiThread(() -> {
                                View rootView = getView();
                                if (rootView == null) return;
                                
                                // 只显示一条步行路线
                                route1 = route;
                                updateRouteDisplay(rootView, route, 1);
                                // 显示第一条路线
                                View route1Container = rootView.findViewById(R.id.bxlx1_qb);
                                if (route1Container != null) {
                                    route1Container.setVisibility(View.VISIBLE);
                                }
                                
                                // 隐藏第二条路线
                                View route2Container = rootView.findViewById(R.id.bxlx2_qb);
                                if (route2Container != null) {
                                    route2Container.setVisibility(View.GONE);
                                }
                                
                                // 显示推荐路线区域
                                if (tjlx != null) {
                                    tjlx.setVisibility(View.VISIBLE);
                                }
                                if (lslx != null) {
                                    lslx.setVisibility(View.GONE);
                                }
                                // 当推荐路线出现时，隐藏收藏路线
                                if (sclx != null) {
                                    sclx.setVisibility(View.GONE);
                                }
                                
                                ModernDialog.showShort(getContext(), "规划路线已完成");
                                
                                vibrationHelper.vibrate(50);
                                count++;
                                });
                        }

                        @Override
                        public void onRouteFailure(String error) {
                            requireActivity().runOnUiThread(() -> {
                                ModernDialog.showShort(getContext(), "规划路线失败: " + error);
                                vibrationHelper.vibrate(50);
                            });
                        }
                    });
                    } else {
                        // 起点和终点都没有变化，提示用户
                        ModernDialog.showShort(getContext(), "起点和终点未发生变化，无需重新规划");
                        vibrationHelper.vibrate(30);
                    }
                }
            }
        });

        // 获取推荐路线的 TextView（保存为成员变量以便后续更新）
        TextView bxlx1 = view.findViewById(R.id.bxlx1);
        TextView bxlx1Time = view.findViewById(R.id.bxlx1_time);
        TextView bxlx1Route = view.findViewById(R.id.bxlx1_lx);

        TextView bxlx2 = view.findViewById(R.id.bxlx2);
        TextView bxlx2Time = view.findViewById(R.id.bxlx2_time);
        TextView bxlx2Route = view.findViewById(R.id.bxlx2_lx);
        
        // 保存TextView引用以便在回调中使用
        view.setTag(R.id.bxlx1, bxlx1);
        view.setTag(R.id.bxlx1_time, bxlx1Time);
        view.setTag(R.id.bxlx1_lx, bxlx1Route);
        view.setTag(R.id.bxlx2, bxlx2);
        view.setTag(R.id.bxlx2_time, bxlx2Time);
        view.setTag(R.id.bxlx2_lx, bxlx2Route);
        
        // 初始隐藏路线卡片（只有API返回数据后才显示）
        View route1Container = view.findViewById(R.id.bxlx1_qb);
        View route2Container = view.findViewById(R.id.bxlx2_qb);
        if (route1Container != null) {
            route1Container.setVisibility(View.GONE);
        }
        if (route2Container != null) {
            route2Container.setVisibility(View.GONE);
        }

        String aa = "莱次够,,我们为您推荐的路线是";
        String bb = "莱次够,,您的历史路线是";

        // 将推荐路线的文本拼接起来（只显示步行路线）
        routeText = aa + bxlx1.getText().toString() + "，" + bxlx1Time.getText().toString() + "，" + bxlx1Route.getText().toString().replace("→", "到");


        View bxlx1Qb = view.findViewById(R.id.bxlx1_qb);
        if (bxlx1Qb != null) {
            bxlx1Qb.setOnClickListener(v-> {
            vibrationHelper.vibrate(30);
                if (route1 != null) {
                    // 显示路线详情对话框，并提供开始导航选项
                    showRouteDetailsWithNavigation(route1, 1, currentOriginAddress, currentDestinationAddress);
                }
        });
        }
        View bxlx2Qb = view.findViewById(R.id.bxlx2_qb);
        if (bxlx2Qb != null) {
            bxlx2Qb.setOnClickListener(v-> {
            vibrationHelper.vibrate(30);
                if (route2 != null) {
                    // 显示路线详情对话框，并提供开始导航选项
                    showRouteDetailsWithNavigation(route2, 2, currentOriginAddress, currentDestinationAddress);
                }
        });
        }

        // 设置朗读按钮的点击事件
        View ldwz1 = view.findViewById(R.id.ldwz1);
        if (ldwz1 != null) {
            ldwz1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrationHelper.vibrate(30);
                readRecommendedRoute();
            }
        });
        }

        // 时间标签现在通过XML文件实现语言切换
        // 时间文本已在XML文件中定义

        View bf1 = view.findViewById(R.id.bf1);
        if (bf1 != null) {
            bf1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vibrationHelper.vibrate(30);
                readRecommendedRoute();
            }
        });
        }
        // 历史路线 - 朗读文字按钮（图标）
        View lslx2 = view.findViewById(R.id.lslx2);
        if (lslx2 != null) {
            lslx2.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    readHistoryRoutes();
                }
            });
        }

        // 历史路线 - 朗读文字按钮（文字）
        View lslx3 = view.findViewById(R.id.lslx3);
        if (lslx3 != null) {
            lslx3.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    readHistoryRoutes();
                }
            });
        }

        // 初始化历史路线管理相关视图
        tvHistoryManage = view.findViewById(R.id.lslx_manage);
        tvHistoryDelete1 = view.findViewById(R.id.lslx_item1_delete);
        tvHistoryDelete2 = view.findViewById(R.id.lslx_item2_delete);
        historyItem1Container = view.findViewById(R.id.lslx_item1_container);
        historyItem2Container = view.findViewById(R.id.lslx_item2_container);

        // 历史路线管理按钮点击事件（添加空值检查）
        if (tvHistoryManage != null) {
            tvHistoryManage.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    toggleHistoryManageMode();
                }
            });
        }

        // 历史路线删除按钮1点击事件（添加空值检查）
        if (tvHistoryDelete1 != null) {
            tvHistoryDelete1.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    showHistoryDeleteConfirmDialog(1);
                }
            });
        }

        // 历史路线删除按钮2点击事件（添加空值检查）
        if (tvHistoryDelete2 != null) {
            tvHistoryDelete2.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    showHistoryDeleteConfirmDialog(2);
                }
            });
        }

        // 收藏路线 - 朗读文字按钮（图标）
        View sclx2 = view.findViewById(R.id.sclx2);
        if (sclx2 != null) {
            sclx2.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    readFavoriteRoutes();
                }
            });
        }

        // 收藏路线 - 朗读文字按钮（文字）
        View sclx3 = view.findViewById(R.id.sclx3);
        if (sclx3 != null) {
            sclx3.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    readFavoriteRoutes();
                }
            });
        }

        // 初始化收藏路线管理相关视图
        tvManage = view.findViewById(R.id.sclx_manage);
        tvDelete1 = view.findViewById(R.id.sclx_item1_delete);
        tvDelete2 = view.findViewById(R.id.sclx_item2_delete);
        item1Container = view.findViewById(R.id.sclx_item1_container);
        item2Container = view.findViewById(R.id.sclx_item2_container);

        // 管理按钮点击事件（添加空值检查）
        if (tvManage != null) {
            tvManage.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    toggleManageMode();
                }
            });
        }

        // 删除按钮1点击事件（添加空值检查）
        if (tvDelete1 != null) {
            tvDelete1.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    showDeleteConfirmDialog(1);
                }
            });
        }

        // 删除按钮2点击事件（添加空值检查）
        if (tvDelete2 != null) {
            tvDelete2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                    vibrationHelper.vibrate(30);
                    showDeleteConfirmDialog(2);
                }
            });
        }

        // 应用字体大小到所有TextView（延迟执行，确保视图已完全创建）
        view.post(() -> {
            FontSizeHelper.applyFontSizeToView(view);
        });
        
        return view;
    }
    
    /**
     * 更新路线显示
     * @param view 根视图
     * @param route 路线数据
     * @param routeIndex 路线索引（1或2）
     */
    private void updateRouteDisplay(View view, RouteManager.Route route, int routeIndex) {
        TextView routeName, routeTime, routeDescription;
        
        if (routeIndex == 1) {
            routeName = (TextView) view.getTag(R.id.bxlx1);
            routeTime = (TextView) view.getTag(R.id.bxlx1_time);
            routeDescription = (TextView) view.getTag(R.id.bxlx1_lx);
        } else {
            routeName = (TextView) view.getTag(R.id.bxlx2);
            routeTime = (TextView) view.getTag(R.id.bxlx2_time);
            routeDescription = (TextView) view.getTag(R.id.bxlx2_lx);
        }
        
        if (routeName != null) {
            // 显示交通方式名称（如"步行路线"、"公交路线"等），不显示数字
            String modeName = route.getModeName();
            if (modeName != null && !modeName.isEmpty()) {
                routeName.setText(modeName + "路线");
            } else {
                routeName.setText("路线");
            }
        }
        
        if (routeTime != null) {
            routeTime.setText("预计 " + route.getDuration());
        }
        
        if (routeDescription != null) {
            // 确保TextView可以多行显示
            routeDescription.setMaxLines(10);
            routeDescription.setEllipsize(android.text.TextUtils.TruncateAt.END);
            routeDescription.setSingleLine(false);
            routeDescription.setHorizontallyScrolling(false);
            
            // 使用路线描述或从步骤中构建描述
            String description = route.getDescription();
            if (description == null || description.isEmpty()) {
                // 如果没有描述，从步骤中构建（使用完整格式）
                StringBuilder desc = new StringBuilder();
                List<RouteManager.RouteStep> steps = route.getSteps();
                int maxSteps = Math.min(steps.size(), 3); // 最多显示3个步骤
                for (int i = 0; i < maxSteps; i++) {
                    if (i > 0) {
                        desc.append(" → ");
                    }
                    // 使用formatRouteInstruction方法确保格式完整
                    String instruction = formatRouteInstruction(steps.get(i), i);
                    desc.append(instruction);
                }
                description = desc.toString();
            } else {
                // 如果描述已存在但格式不完整，尝试修复
                // 这里可以添加修复逻辑，但为了简单，先使用原始描述
            }
            routeDescription.setText(description);
        }
    }

    /**
     * 朗读历史路线
     */
    private void readHistoryRoutes() {
        StringBuilder routeText = new StringBuilder("历史路线，");
        boolean hasRoute = false;
        
        if (historyItem1Container != null && historyItem1Container.getVisibility() == View.VISIBLE) {
            TextView start = requireView().findViewById(R.id.lslx_item1_start);
            TextView end = requireView().findViewById(R.id.lslx_item1_end);
            if (start != null && end != null) {
                routeText.append(start.getText().toString()).append("到").append(end.getText().toString());
                hasRoute = true;
            }
        }
        
        if (historyItem2Container != null && historyItem2Container.getVisibility() == View.VISIBLE) {
            if (hasRoute) {
                routeText.append("，");
            }
            TextView start = requireView().findViewById(R.id.lslx_item2_start);
            TextView end = requireView().findViewById(R.id.lslx_item2_end);
            if (start != null && end != null) {
                routeText.append(start.getText().toString()).append("到").append(end.getText().toString());
                hasRoute = true;
            }
        }
        
        if (hasRoute && ttsHelper != null) {
            routeText.append("，");
            ttsHelper.speak(routeText.toString());
        } else {
            ModernDialog.showShort(getContext(), "暂无历史路线");
        }
    }

    /**
     * 切换历史路线管理模式
     */
    private void toggleHistoryManageMode() {
        if (tvHistoryManage == null) {
            return; // 如果视图不存在，直接返回
        }
        isHistoryManageMode = !isHistoryManageMode;
        if (isHistoryManageMode) {
            tvHistoryManage.setText("完成");
            // 只显示可见路线的删除按钮
            if (historyItem1Container != null && historyItem1Container.getVisibility() == View.VISIBLE && tvHistoryDelete1 != null) {
                tvHistoryDelete1.setVisibility(View.VISIBLE);
            }
            if (historyItem2Container != null && historyItem2Container.getVisibility() == View.VISIBLE && tvHistoryDelete2 != null) {
                tvHistoryDelete2.setVisibility(View.VISIBLE);
            }
        } else {
            tvHistoryManage.setText("管理");
            if (tvHistoryDelete1 != null) {
                tvHistoryDelete1.setVisibility(View.GONE);
            }
            if (tvHistoryDelete2 != null) {
                tvHistoryDelete2.setVisibility(View.GONE);
            }
        }
    }

    /**
     * 显示历史路线删除确认对话框
     */
    private void showHistoryDeleteConfirmDialog(int itemIndex) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setCancelable(true);
        
        // 加载自定义布局
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_confirm, null);
        builder.setView(dialogView);
        
        // 创建对话框
        AlertDialog dialog = builder.create();
        
        // 设置对话框背景透明，显示圆角
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
        // 设置标题和消息
        TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        TextView tvMessage = dialogView.findViewById(R.id.tv_message);
        if (tvTitle != null) {
            tvTitle.setText("删除路线");
        }
        
        // 获取要删除的路线信息
        String routeInfo = "";
        View rootView = getView();
        if (rootView != null) {
            if (itemIndex == 1) {
                TextView start = rootView.findViewById(R.id.lslx_item1_start);
                TextView end = rootView.findViewById(R.id.lslx_item1_end);
                if (start != null && end != null) {
                    routeInfo = start.getText().toString() + " → " + end.getText().toString();
                }
            } else {
                TextView start = rootView.findViewById(R.id.lslx_item2_start);
                TextView end = rootView.findViewById(R.id.lslx_item2_end);
                if (start != null && end != null) {
                    routeInfo = start.getText().toString() + " → " + end.getText().toString();
                }
            }
        }
        if (tvMessage != null) {
            tvMessage.setText("确定要删除路线\n" + routeInfo + " 吗？");
        }
        
        // 获取按钮
        TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        TextView btnConfirm = dialogView.findViewById(R.id.btn_confirm);
        
        // 取消按钮点击事件（添加空值检查）
        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 确定按钮点击事件（添加空值检查）
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                dialog.dismiss();
                deleteHistoryRoute(itemIndex);
            });
        }
        
        // 显示对话框
        dialog.show();
    }

    /**
     * 删除历史路线
     */
    private void deleteHistoryRoute(int itemIndex) {
        if (itemIndex == 1 && historyItem1Container != null) {
            // 删除第一条路线
            historyItem1Container.setVisibility(View.GONE);
            ModernDialog.showShort(getContext(), "路线已删除");
        } else if (itemIndex == 2 && historyItem2Container != null) {
            // 删除第二条路线
            historyItem2Container.setVisibility(View.GONE);
            ModernDialog.showShort(getContext(), "路线已删除");
        }
        
        // 检查路线可见状态
        boolean item1Visible = historyItem1Container != null && historyItem1Container.getVisibility() == View.VISIBLE;
        boolean item2Visible = historyItem2Container != null && historyItem2Container.getVisibility() == View.VISIBLE;
        
        // 如果所有路线都删除了，退出管理模式
        if (!item1Visible && !item2Visible) {
            toggleHistoryManageMode();
        }
    }

    /**
     * 朗读收藏路线
     */
    private void readFavoriteRoutes() {
        StringBuilder routeText = new StringBuilder("收藏路线，");
        boolean hasRoute = false;
        
        if (item1Container != null && item1Container.getVisibility() == View.VISIBLE) {
            TextView sclx1Start = requireView().findViewById(R.id.sclx_item1_start);
            TextView sclx1End = requireView().findViewById(R.id.sclx_item1_end);
            if (sclx1Start != null && sclx1End != null) {
                routeText.append(sclx1Start.getText().toString()).append("到").append(sclx1End.getText().toString());
                hasRoute = true;
            }
        }
        
        if (item2Container != null && item2Container.getVisibility() == View.VISIBLE) {
            if (hasRoute) {
                routeText.append("，");
            }
            TextView sclx2Start = requireView().findViewById(R.id.sclx_item2_start);
            TextView sclx2End = requireView().findViewById(R.id.sclx_item2_end);
            if (sclx2Start != null && sclx2End != null) {
                routeText.append(sclx2Start.getText().toString()).append("到").append(sclx2End.getText().toString());
                hasRoute = true;
            }
        }
        
        if (hasRoute && ttsHelper != null) {
            routeText.append("，");
            ttsHelper.speak(routeText.toString());
        } else {
            ModernDialog.showShort(getContext(), "暂无收藏路线");
        }
    }

    /**
     * 朗读推荐路线
     */
    private void readRecommendedRoute() {
        View view = getView();
        if (view == null || ttsHelper == null) return;
        
        TextView route1 = view.findViewById(R.id.bxlx1);
        TextView route1Time = view.findViewById(R.id.bxlx1_time);
        TextView route1Route = view.findViewById(R.id.bxlx1_lx);
        TextView route2 = view.findViewById(R.id.bxlx2);
        TextView route2Time = view.findViewById(R.id.bxlx2_time);
        TextView route2Route = view.findViewById(R.id.bxlx2_lx);
        
        StringBuilder text = new StringBuilder("我们为您推荐的路线是，");
        
        if (route1 != null && route1Time != null && route1Route != null) {
            String route1Text = route1.getText().toString();
            String route1TimeText = route1Time.getText().toString();
            String route1RouteText = route1Route.getText().toString().replace("→", "到");
            if (!route1Text.isEmpty() || !route1TimeText.isEmpty() || !route1RouteText.isEmpty()) {
                text.append(route1Text).append("，").append(route1TimeText).append("，").append(route1RouteText);
            }
        }
        
        if (route2 != null && route2Time != null && route2Route != null) {
            String route2Text = route2.getText().toString();
            String route2TimeText = route2Time.getText().toString();
            String route2RouteText = route2Route.getText().toString().replace("→", "到");
            if (!route2Text.isEmpty() || !route2TimeText.isEmpty() || !route2RouteText.isEmpty()) {
                if (text.length() > 0) {
                    text.append("，");
                }
                text.append(route2Text).append("，").append(route2TimeText).append("，").append(route2RouteText);
            }
        }
        
        if (text.length() > 0) {
            ttsHelper.speak(text.toString());
        }
    }

    /**
     * 切换管理模式
     */
    private void toggleManageMode() {
        if (tvManage == null) {
            return; // 如果视图不存在，直接返回
        }
        isManageMode = !isManageMode;
        if (isManageMode) {
            tvManage.setText("完成");
            // 只显示可见路线的删除按钮
            if (item1Container != null && item1Container.getVisibility() == View.VISIBLE && tvDelete1 != null) {
                tvDelete1.setVisibility(View.VISIBLE);
            }
            if (item2Container != null && item2Container.getVisibility() == View.VISIBLE && tvDelete2 != null) {
                tvDelete2.setVisibility(View.VISIBLE);
            }
        } else {
            tvManage.setText("管理");
            if (tvDelete1 != null) {
                tvDelete1.setVisibility(View.GONE);
            }
            if (tvDelete2 != null) {
                tvDelete2.setVisibility(View.GONE);
            }
        }
    }

    /**
     * 显示删除确认对话框
     */
    private void showDeleteConfirmDialog(int itemIndex) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setCancelable(true);
        
        // 加载自定义布局
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_confirm, null);
        builder.setView(dialogView);
        
        // 创建对话框
        AlertDialog dialog = builder.create();
        
        // 设置对话框背景透明，显示圆角
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        
        // 设置标题和消息
        TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        TextView tvMessage = dialogView.findViewById(R.id.tv_message);
        if (tvTitle != null) {
            tvTitle.setText("删除路线");
        }
        
        // 获取要删除的路线信息
        String routeInfo = "";
        View rootView = getView();
        if (rootView != null) {
            if (itemIndex == 1) {
                TextView start = rootView.findViewById(R.id.sclx_item1_start);
                TextView end = rootView.findViewById(R.id.sclx_item1_end);
                if (start != null && end != null) {
                    routeInfo = start.getText().toString() + " → " + end.getText().toString();
                }
            } else {
                TextView start = rootView.findViewById(R.id.sclx_item2_start);
                TextView end = rootView.findViewById(R.id.sclx_item2_end);
                if (start != null && end != null) {
                    routeInfo = start.getText().toString() + " → " + end.getText().toString();
                }
            }
        }
        if (tvMessage != null) {
            tvMessage.setText("确定要删除路线\n" + routeInfo + " 吗？");
        }
        
        // 获取按钮
        TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        TextView btnConfirm = dialogView.findViewById(R.id.btn_confirm);
        
        // 取消按钮点击事件（添加空值检查）
        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 确定按钮点击事件（添加空值检查）
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                dialog.dismiss();
                deleteRoute(itemIndex);
            });
        }
        
        // 显示对话框
        dialog.show();
    }

    /**
     * 删除路线
     */
    private void deleteRoute(int itemIndex) {
        if (itemIndex == 1 && item1Container != null) {
            // 删除第一条路线
            item1Container.setVisibility(View.GONE);
            ModernDialog.showShort(getContext(), "路线已删除");
        } else if (itemIndex == 2 && item2Container != null) {
            // 删除第二条路线
            item2Container.setVisibility(View.GONE);
            ModernDialog.showShort(getContext(), "路线已删除");
        }
        
        // 检查路线可见状态
        boolean item1Visible = item1Container != null && item1Container.getVisibility() == View.VISIBLE;
        boolean item2Visible = item2Container != null && item2Container.getVisibility() == View.VISIBLE;
        
        // 如果所有路线都删除了，退出管理模式
        if (!item1Visible && !item2Visible) {
            toggleManageMode();
        }
    }
    
    /**
     * 显示路线详情（已废弃，请使用showRouteDetailsWithNavigation）
     * @param route 路线数据
     * @param routeIndex 路线索引
     * @param originAddress 起点地址
     * @param destinationAddress 终点地址
     */
    private void showRouteDetails(RouteManager.Route route, int routeIndex, String originAddress, String destinationAddress) {
        // 直接调用新的方法
        showRouteDetailsWithNavigation(route, routeIndex, originAddress, destinationAddress);
    }
    
    /**
     * 显示路线详情并提供开始导航选项
     */
    private void showRouteDetailsWithNavigation(RouteManager.Route route, int routeIndex, String originAddress, String destinationAddress) {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_text_zoom, null);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create();
        
        TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        TextView tvDistance = dialogView.findViewById(R.id.tv_distance);
        TextView tvDuration = dialogView.findViewById(R.id.tv_duration);
        android.webkit.WebView mapWebView = dialogView.findViewById(R.id.map_webview);
        TextView mapLoading = dialogView.findViewById(R.id.map_loading);
        TextView btnClose = dialogView.findViewById(R.id.btn_close);
        TextView btnStartNavigation = dialogView.findViewById(R.id.btn_start_navigation);
        
        // 隐藏文本容器，显示地图容器（必须在布局测量前设置，确保map_container获得足够空间）
        View textContainer = dialogView.findViewById(R.id.text_container);
        View mapContainer = dialogView.findViewById(R.id.map_container);
        
        // 先隐藏text_container并移除其layout_weight，确保map_container获得全部剩余空间
        if (textContainer != null) {
            textContainer.setVisibility(View.GONE);
            // 移除layout_weight，避免占用空间
            ViewGroup.LayoutParams textParams = textContainer.getLayoutParams();
            if (textParams instanceof LinearLayout.LayoutParams) {
                ((LinearLayout.LayoutParams) textParams).weight = 0;
                textContainer.setLayoutParams(textParams);
            }
        }
        if (mapContainer != null) {
            mapContainer.setVisibility(View.VISIBLE);
            // 确保map_container的layout_weight为1，获得全部剩余空间
            ViewGroup.LayoutParams mapParams = mapContainer.getLayoutParams();
            if (mapParams instanceof LinearLayout.LayoutParams) {
                ((LinearLayout.LayoutParams) mapParams).weight = 1;
                mapContainer.setLayoutParams(mapParams);
            }
            
            // 强制重新布局，确保map_container获得正确的尺寸
            mapContainer.requestLayout();
            // 同时请求父容器重新布局
            if (mapContainer.getParent() != null) {
                ((View) mapContainer.getParent()).requestLayout();
            }
        }
        
        // 设置标题：起点 → 终点
        if (tvTitle != null) {
            String origin = (originAddress != null && !originAddress.isEmpty()) ? originAddress : "起点";
            String destination = (destinationAddress != null && !destinationAddress.isEmpty()) ? destinationAddress : "终点";
            tvTitle.setText(origin + " → " + destination);
        }
        
        // 设置距离和时间（单独显示）
        if (tvDistance != null) {
            tvDistance.setText(route.getDistance());
        }
        if (tvDuration != null) {
            tvDuration.setText(route.getDuration());
        }
        
        // 加载地图
        if (mapWebView != null) {
            loadRouteMap(mapWebView, mapLoading, route, originAddress, destinationAddress);
        }
        
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                // 只关闭对话框，不停止导航（导航继续在后台进行）
                dialog.dismiss();
                navigationDialog = null;
                btnNavigationButton = null;
            });
        }
        
        // 保存对话框和按钮引用，以便更新按钮状态
        navigationDialog = dialog;
        btnNavigationButton = btnStartNavigation;
        
        // 根据导航状态初始化按钮显示
        if (btnStartNavigation != null) {
            if (voiceNavigationHelper != null && voiceNavigationHelper.isNavigating()) {
                // 如果正在导航，显示红色"停止导航"按钮
                btnStartNavigation.setText("停止导航");
                btnStartNavigation.setBackgroundResource(R.drawable.btn_stop_navigation);
            } else {
                // 如果未在导航，显示蓝色"开始导航"按钮
                btnStartNavigation.setText("开始导航");
                btnStartNavigation.setBackgroundResource(R.drawable.btn_dialog_confirm);
            }
        }
        
        // 开始导航按钮
        if (btnStartNavigation != null) {
            btnStartNavigation.setOnClickListener(v -> {
                vibrationHelper.vibrate(50);
                if (voiceNavigationHelper != null && voiceNavigationHelper.isNavigating()) {
                    // 如果正在导航，则停止导航
                    stopRealTimeNavigation();
                    // 停止导航后关闭对话框
                    if (dialog != null && dialog.isShowing()) {
                        dialog.dismiss();
                    }
                    navigationDialog = null;
                    btnNavigationButton = null;
                } else {
                    // 开始实时语音导航（传入对话框引用以便关闭）
                    startRealTimeNavigation(route, originAddress, destinationAddress, btnStartNavigation, dialog);
                }
            });
        }
        
        // 在show()之前设置对话框窗口大小，确保有足够空间显示地图
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            // 设置窗口背景为透明，避免底部露出白色
            window.setBackgroundDrawableResource(android.R.color.transparent);
            
            // 获取屏幕高度
            android.util.DisplayMetrics displayMetrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
            int screenHeight = displayMetrics.heightPixels;
            int screenWidth = displayMetrics.widthPixels;
            
            // 设置对话框窗口布局参数
            android.view.WindowManager.LayoutParams params = new android.view.WindowManager.LayoutParams();
            params.copyFrom(window.getAttributes());
            // 设置对话框高度为屏幕高度的85%，宽度为屏幕宽度的95%
            params.height = (int) (screenHeight * 0.85);
            params.width = (int) (screenWidth * 0.95);
            params.gravity = android.view.Gravity.CENTER;
            window.setAttributes(params);
        }
        
        dialog.show();
        
        // show()之后再次确保窗口大小（某些情况下需要在show后设置）
        if (window != null) {
            android.view.WindowManager.LayoutParams params = window.getAttributes();
            android.util.DisplayMetrics displayMetrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
            int screenHeight = displayMetrics.heightPixels;
            int screenWidth = displayMetrics.widthPixels;
            params.height = (int) (screenHeight * 0.85);
            params.width = (int) (screenWidth * 0.95);
            window.setAttributes(params);
        }
        
        // 使用ViewTreeObserver监听布局完成，确保在布局真正完成后检查尺寸
        dialogView.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                // 移除监听器，避免重复调用
                dialogView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                
                // 获取父容器和各个子元素的尺寸信息
                ViewGroup parentLayout = (ViewGroup) dialogView;
                int parentWidth = parentLayout.getWidth();
                int parentHeight = parentLayout.getHeight();
                
                // 检查WebView高度
                if (mapContainer != null && mapWebView != null) {
                    // 计算可用空间：父容器高度 - 顶部栏 - 路线信息卡片
                    View topBar = dialogView.findViewById(R.id.tv_title);
                    View routeCard = dialogView.findViewById(R.id.tv_distance);
                    int topBarHeight = topBar != null && topBar.getParent() != null ? 
                        ((View) topBar.getParent()).getHeight() : 0;
                    int routeCardHeight = routeCard != null && routeCard.getParent() != null && 
                        routeCard.getParent().getParent() != null ?
                        ((View) routeCard.getParent().getParent()).getHeight() : 0;
                    int expectedMapHeight = parentHeight - topBarHeight - routeCardHeight - 32; // 减去margin
                    
                    if (mapWebView.getHeight() > 200) {
                        // 高度正常，直接加载地图
                        loadRouteMap(mapWebView, mapLoading, route, originAddress, destinationAddress);
                    } else {
                        // 高度仍然太小，尝试强制设置mapContainer的最小高度
                        if (expectedMapHeight > 200) {
                            ViewGroup.LayoutParams mapParams = mapContainer.getLayoutParams();
                            mapParams.height = expectedMapHeight;
                            mapContainer.setLayoutParams(mapParams);
                            mapContainer.requestLayout();
                            
                            // 等待布局完成后再次检查
                            mapContainer.post(() -> {
                                if (mapWebView.getHeight() > 200 && route != null) {
                                    loadRouteMap(mapWebView, mapLoading, route, originAddress, destinationAddress);
                                } else {
                                    if (mapLoading != null) {
                                        mapLoading.setText("地图容器尺寸异常: " + mapWebView.getWidth() + "x" + mapWebView.getHeight());
                                        mapLoading.setVisibility(View.VISIBLE);
                                    }
                                }
                            });
                        } else {
                            // 如果预期高度也不够，延迟后再次检查
                            mapWebView.postDelayed(() -> {
                                if (mapWebView.getHeight() > 200 && route != null) {
                                    loadRouteMap(mapWebView, mapLoading, route, originAddress, destinationAddress);
                                } else {
                                    if (mapLoading != null) {
                                        mapLoading.setText("地图容器尺寸异常: " + mapWebView.getWidth() + "x" + mapWebView.getHeight());
                                        mapLoading.setVisibility(View.VISIBLE);
                                    }
                                }
                            }, 200);
                        }
                    }
                }
            }
        });
    }
    
    /**
     * 加载路线地图
     */
    private void loadRouteMap(WebView webView, TextView loadingView, RouteManager.Route route, String originAddress, String destinationAddress) {
        
        if (webView == null || route == null) {
            return;
        }
        
        // 配置WebView
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);
        webSettings.setDomStorageEnabled(true);
        webSettings.setLoadWithOverviewMode(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setBuiltInZoomControls(false);
        webSettings.setDisplayZoomControls(false);
        
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (loadingView != null) {
                    loadingView.setVisibility(View.GONE);
                }
            }
            
            @Override
            public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                android.util.Log.e("Lx", "WebView加载错误: " + description + ", URL: " + failingUrl);
                if (loadingView != null) {
                    loadingView.setText("地图加载失败: " + description);
                    loadingView.setVisibility(View.VISIBLE);
                }
            }
            
            @Override
            public void onReceivedHttpError(WebView view, android.webkit.WebResourceRequest request, android.webkit.WebResourceResponse errorResponse) {
                super.onReceivedHttpError(view, request, errorResponse);
            }
        });
        
        // 获取路线的起点和终点坐标
        List<RouteManager.RouteStep> steps = route.getSteps();
        if (steps == null || steps.isEmpty()) {
            if (loadingView != null) {
                loadingView.setText("路线数据无效");
            }
            return;
        }
        
        // 获取起点坐标（第一个步骤的起点）
        RouteManager.RouteStep firstStep = steps.get(0);
        double startLat = firstStep.getStartLat();
        double startLng = firstStep.getStartLng();
        
        // 获取终点坐标（最后一个步骤的终点）
        RouteManager.RouteStep lastStep = steps.get(steps.size() - 1);
        double endLat = lastStep.getEndLat();
        double endLng = lastStep.getEndLng();
        
        // 构建polyline字符串（合并所有步骤的points）
        StringBuilder polylineBuilder = new StringBuilder();
        for (RouteManager.RouteStep step : steps) {
            String points = step.getPoints();
            if (points != null && !points.isEmpty()) {
                if (polylineBuilder.length() > 0) {
                    polylineBuilder.append(";");
                }
                polylineBuilder.append(points);
            }
        }
        
        // 如果步骤中没有points，尝试使用Route的polyline
        String finalPolyline = polylineBuilder.toString();
        if (finalPolyline.isEmpty() && route.getPolyline() != null && !route.getPolyline().isEmpty()) {
            finalPolyline = route.getPolyline();
        }
        
        // 创建HTML页面显示地图
        String html = generateMapHtml(startLat, startLng, endLat, endLng, finalPolyline, 
                                     originAddress, destinationAddress);
        
        // 等待WebView完成布局后再加载HTML（关键修复：WebView尺寸为0时无法正确加载）
        final String finalHtml = html; // 保存HTML字符串供lambda使用
        
        // 使用ViewTreeObserver监听布局完成，确保WebView有足够的高度
        webView.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                webView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                
                if (webView.getWidth() > 0 && webView.getHeight() > 100) {
                    // 使用有效的baseURL以确保外部资源可以加载
                    webView.loadDataWithBaseURL("https://webapi.amap.com/", finalHtml, "text/html", "UTF-8", null);
                } else {
                    // 如果高度太小，延迟再试
                    webView.postDelayed(() -> {
                        if (webView.getWidth() > 0 && webView.getHeight() > 100) {
                            webView.loadDataWithBaseURL("https://webapi.amap.com/", finalHtml, "text/html", "UTF-8", null);
                        } else {
                            if (loadingView != null) {
                                loadingView.setText("地图容器尺寸异常: " + webView.getWidth() + "x" + webView.getHeight());
                                loadingView.setVisibility(View.VISIBLE);
                            }
                        }
                    }, 200);
                }
            }
        });
    }
    
    /**
     * 生成地图HTML
     */
    private String generateMapHtml(double startLat, double startLng, double endLat, double endLng, 
                                   String polyline, String originAddress, String destinationAddress) {
        // 使用高德地图Web版显示路线
        // 注意：这里使用高德地图Web版，需要API Key
        String apiKey = "c00f83edd378201f75452af6d28ea58c"; // 使用RouteManager中的API Key
        
        // 转义地址中的特殊字符，避免JavaScript错误
        String safeOrigin = (originAddress != null && !originAddress.isEmpty()) 
            ? originAddress.replace("'", "\\'").replace("\"", "\\\"") : "起点";
        String safeDestination = (destinationAddress != null && !destinationAddress.isEmpty()) 
            ? destinationAddress.replace("'", "\\'").replace("\"", "\\\"") : "终点";
        
        // 转义polyline中的特殊字符
        String safePolyline = (polyline != null && !polyline.isEmpty()) 
            ? polyline.replace("'", "\\'").replace("\"", "\\\"") : "";
        
        // 构建地图中心点（起点和终点的中点）
        double centerLat = (startLat + endLat) / 2;
        double centerLng = (startLng + endLng) / 2;
        
        // 创建HTML内容
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n");
        html.append("<html>\n");
        html.append("<head>\n");
        html.append("<meta charset=\"UTF-8\">\n");
        html.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        html.append("<title>路线地图</title>\n");
        html.append("<style>\n");
        html.append("body { margin: 0; padding: 0; background: #1F232D; overflow: hidden; }\n");
        html.append("#mapContainer { width: 100%; height: 100vh; position: relative; }\n");
        html.append("</style>\n");
        html.append("<script src=\"https://webapi.amap.com/maps?v=2.0&key=").append(apiKey).append("\"></script>\n");
        html.append("</head>\n");
        html.append("<body>\n");
        html.append("<div id=\"mapContainer\"></div>\n");
        html.append("<script>\n");
        html.append("try {\n");
        html.append("    var map = new AMap.Map('mapContainer', {\n");
        html.append("        zoom: 15,\n");
        html.append("        center: [").append(centerLng).append(", ").append(centerLat).append("],\n");
        html.append("        viewMode: '2D',\n");
        html.append("        features: ['bg', 'point', 'road', 'building'],\n");
        html.append("        showBuildingBlock: true,\n");
        html.append("        showLabel: true,\n");
        html.append("        labelzIndex: 130,\n");
        html.append("        zooms: [3, 20]\n");
        html.append("    });\n");
        html.append("    \n");
        html.append("    // 添加路网图层（显示道路名称）\n");
        html.append("    var roadNet = new AMap.TileLayer.RoadNet();\n");
        html.append("    roadNet.setMap(map);\n");
        html.append("    \n");
        html.append("    // 添加交通图层（显示实时路况）\n");
        html.append("    var trafficLayer = new AMap.TileLayer.Traffic({\n");
        html.append("        zIndex: 10\n");
        html.append("    });\n");
        html.append("    trafficLayer.setMap(map);\n");
        html.append("\n");
        html.append("    // 添加起点标记\n");
        html.append("    var startMarker = new AMap.Marker({\n");
        html.append("        position: [").append(startLng).append(", ").append(startLat).append("],\n");
        html.append("        title: '").append(safeOrigin).append("',\n");
        html.append("        icon: new AMap.Icon({\n");
        html.append("            size: new AMap.Size(32, 32),\n");
        html.append("            image: 'https://webapi.amap.com/theme/v1.3/markers/n/start.png',\n");
        html.append("            imageOffset: new AMap.Pixel(0, 0),\n");
        html.append("            imageSize: new AMap.Size(32, 32)\n");
        html.append("        })\n");
        html.append("    });\n");
        html.append("    map.add(startMarker);\n");
        html.append("\n");
        html.append("    // 添加终点标记\n");
        html.append("    var endMarker = new AMap.Marker({\n");
        html.append("        position: [").append(endLng).append(", ").append(endLat).append("],\n");
        html.append("        title: '").append(safeDestination).append("',\n");
        html.append("        icon: new AMap.Icon({\n");
        html.append("            size: new AMap.Size(32, 32),\n");
        html.append("            image: 'https://webapi.amap.com/theme/v1.3/markers/n/end.png',\n");
        html.append("            imageOffset: new AMap.Pixel(0, 0),\n");
        html.append("            imageSize: new AMap.Size(32, 32)\n");
        html.append("        })\n");
        html.append("    });\n");
        html.append("    map.add(endMarker);\n");
        html.append("\n");
        
        // 如果有polyline，绘制路线
        if (safePolyline != null && !safePolyline.isEmpty()) {
            html.append("    // 解析polyline并绘制路线\n");
            html.append("    var polylineStr = '").append(safePolyline).append("';\n");
            html.append("    var path = [];\n");
            html.append("    var segments = polylineStr.split(';');\n");
            html.append("    for (var i = 0; i < segments.length; i++) {\n");
            html.append("        var points = segments[i].split(',');\n");
            html.append("        for (var j = 0; j < points.length; j += 2) {\n");
            html.append("            if (points[j] && points[j+1]) {\n");
            html.append("                path.push([parseFloat(points[j]), parseFloat(points[j+1])]);\n");
            html.append("            }\n");
            html.append("        }\n");
            html.append("    }\n");
            html.append("    \n");
            html.append("    if (path.length > 0) {\n");
            html.append("        var routePolyline = new AMap.Polyline({\n");
            html.append("            path: path,\n");
            html.append("            strokeColor: '#448AFF',\n");
            html.append("            strokeWeight: 8,\n");
            html.append("            strokeOpacity: 0.9,\n");
            html.append("            lineJoin: 'round',\n");
            html.append("            lineCap: 'round'\n");
            html.append("        });\n");
            html.append("        map.add(routePolyline);\n");
            html.append("        map.setFitView([routePolyline, startMarker, endMarker], false, [50, 50, 50, 50]);\n");
            html.append("    } else {\n");
            html.append("        map.setFitView([startMarker, endMarker], false, [50, 50, 50, 50]);\n");
            html.append("    }\n");
        } else {
            html.append("    // 没有路线数据，只显示起点和终点\n");
            html.append("    map.setFitView([startMarker, endMarker], false, [50, 50, 50, 50]);\n");
        }
        
        html.append("    // 添加地图控件\n");
        html.append("    AMap.plugin(['AMap.Scale', 'AMap.ToolBar'], function() {\n");
        html.append("        map.addControl(new AMap.Scale());\n");
        html.append("        map.addControl(new AMap.ToolBar({\n");
        html.append("            position: 'RT'\n");
        html.append("        }));\n");
        html.append("    });\n");
        
        html.append("} catch (e) {\n");
        html.append("    console.error('地图加载错误:', e);\n");
        html.append("    document.getElementById('mapContainer').innerHTML = '<div style=\"color: white; padding: 20px;\">地图加载失败: ' + e.message + '</div>';\n");
        html.append("}\n");
        html.append("</script>\n");
        html.append("</body>\n");
        html.append("</html>");
        
        return html.toString();
    }
    
    /**
     * 设置位置监听器
     */
    private void setupLocationListener() {
        locationListener = new android.location.LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                // 位置更新时，更新语音导航
                if (voiceNavigationHelper != null && voiceNavigationHelper.isNavigating()) {
                    voiceNavigationHelper.updateNavigation(location);
                }
            }
            
            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
                // 位置服务状态变化
            }
            
            @Override
            public void onProviderEnabled(String provider) {
                // 位置服务启用
            }
            
            @Override
            public void onProviderDisabled(String provider) {
                // 位置服务禁用
            }
        };
    }
    
    /**
     * 开始实时语音导航
     */
    private void startRealTimeNavigation(RouteManager.Route route, String originAddress, String destinationAddress, TextView btnNavigation, android.app.AlertDialog dialog) {
        if (route == null) {
            ModernDialog.showShort(getContext(), "路线数据无效");
            return;
        }
        
        // 检查位置权限
        if (locationManager != null && !locationManager.hasLocationPermission()) {
            ModernDialog.showShort(getContext(), "需要位置权限才能开始导航");
            return;
        }
        
        // 更新按钮状态为"停止导航"（红色）
        if (btnNavigation != null) {
            btnNavigation.setText("停止导航");
            btnNavigation.setBackgroundResource(R.drawable.btn_stop_navigation);
        }
        
        // 立即关闭对话框
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
        navigationDialog = null;
        btnNavigationButton = null;
        
        // 先播报距离和预计时间
        String distance = route.getDistance();
        String duration = route.getDuration();
        String navigationInfo = "开始导航，总距离" + distance + "，预计用时" + duration;
        
        if (ttsHelper != null) {
            // 使用回调确保播报完成后再播报路线指引
            ttsHelper.speak(navigationInfo, 0.35f, () -> {
                // 距离和时间播报完成后，播报路线指引（告诉客户怎么走）
                if (voiceNavigationHelper != null && route != null && route.getSteps() != null && !route.getSteps().isEmpty()) {
                    RouteManager.RouteStep firstStep = route.getSteps().get(0);
                    String firstInstruction = formatRouteInstruction(firstStep, 0);
                    if (ttsHelper != null && firstInstruction != null && !firstInstruction.isEmpty()) {
                        // 播报路线指引
                        ttsHelper.speak(firstInstruction, 0.35f, null);
                    }
                }
            });
        }
        
        // 开始语音导航（后台播报提示）
        voiceNavigationHelper.startNavigation(route);
        
        // 开始位置更新
        if (locationManager != null) {
            boolean started = locationManager.startLocationUpdates(locationListener);
            if (started) {
                vibrationHelper.vibrate(50);
            } else {
                ModernDialog.showShort(getContext(), "无法获取位置信息，请检查GPS是否开启");
                voiceNavigationHelper.stopNavigation();
                // 恢复按钮状态
                if (btnNavigation != null) {
                    btnNavigation.setText("开始导航");
                    btnNavigation.setBackgroundResource(R.drawable.btn_dialog_confirm);
                }
            }
        }
    }
    
    /**
     * 停止实时语音导航
     */
    private void stopRealTimeNavigation() {
        if (voiceNavigationHelper != null) {
            voiceNavigationHelper.stopNavigation();
        }
        
        // 停止位置更新
        if (locationManager != null) {
            locationManager.stopLocationUpdates();
        }
        
        // 更新按钮状态为"开始导航"（蓝色）
        if (btnNavigationButton != null) {
            btnNavigationButton.setText("开始导航");
            btnNavigationButton.setBackgroundResource(R.drawable.btn_dialog_confirm);
        }
        
        vibrationHelper.vibrate(30);
    }
    
    /**
     * 格式化路线指引（告诉客户怎么走）
     * 确保格式完整：沿XX方向步行XX米XX转
     */
    private String formatRouteInstruction(RouteManager.RouteStep step, int stepIndex) {
        if (step == null) {
            return "";
        }
        
        String instruction = step.getInstructions();
        if (instruction == null || instruction.isEmpty()) {
            return "";
        }
        
        // 清理HTML标签，但保留"沿"、"向"、"行驶"等完整表述
        instruction = instruction.replaceAll("<[^>]+>", "").trim();
        
        // 获取距离信息
        String distance = step.getDistance();
        if (distance == null || distance.isEmpty()) {
            return instruction;
        }
        
        // 提取距离数值（去掉"米"）
        String distanceValue = distance.replace("米", "").trim();
        if (distanceValue.isEmpty()) {
            return instruction;
        }
        
        // 检查指令是否已经包含完整格式
        // 如果已经包含"沿"和"方向"和距离，说明格式已经完整
        if (instruction.contains("沿") && instruction.contains("方向") && 
            (instruction.contains(distanceValue) || instruction.contains("米"))) {
            return instruction;
        }
        
        // 提取方向信息（如"东北"、"东南"等）
        String direction = null;
        String[] directions = {"东北", "东南", "西北", "西南", "东", "南", "西", "北"};
        for (String dir : directions) {
            if (instruction.contains(dir)) {
                direction = dir;
                break;
            }
        }
        
        // 提取动作和转向信息（如"步行"、"右转"、"左转"等）
        String action = "";
        String turn = "";
        
        if (instruction.contains("步行")) {
            action = "步行";
        } else if (instruction.contains("行驶")) {
            action = "行驶";
        } else {
            action = "步行"; // 默认使用"步行"
        }
        
        if (instruction.contains("右转")) {
            turn = "右转";
        } else if (instruction.contains("左转")) {
            turn = "左转";
        } else if (instruction.contains("直行")) {
            turn = "直行";
        } else if (instruction.contains("左前方")) {
            turn = "左前方";
        } else if (instruction.contains("右前方")) {
            turn = "右前方";
        } else {
            // 尝试从原始指令中提取转向信息
            String remaining = instruction;
            if (direction != null) {
                remaining = remaining.replace(direction, "");
            }
            remaining = remaining.replace("沿", "").replace("向", "").replace("方向", "")
                                 .replace("步行", "").replace("行驶", "").replace(distanceValue, "")
                                 .replace("米", "").trim();
            if (!remaining.isEmpty()) {
                turn = remaining;
            }
        }
        
        // 构建完整格式：沿XX方向步行XX米XX转
        StringBuilder result = new StringBuilder();
        if (direction != null) {
            result.append("沿").append(direction).append("方向");
        } else {
            result.append("沿");
        }
        
        result.append(action).append(distanceValue).append("米");
        
        if (!turn.isEmpty()) {
            result.append(turn);
        }
        
        return result.toString();
    }
    
    @Override
    public void onPause() {
        super.onPause();
        // 暂停时停止位置更新（但保持导航状态）
        if (locationManager != null) {
            locationManager.stopLocationUpdates();
        }
    }
    
    @Override
    public void onResume() {
        super.onResume();
        // 应用字体大小到所有TextView
        if (getView() != null) {
            FontSizeHelper.applyFontSizeToView(getView());
        }
        // 恢复时，如果正在导航，重新开始位置更新
        if (voiceNavigationHelper != null && voiceNavigationHelper.isNavigating() && locationManager != null) {
            locationManager.startLocationUpdates(locationListener);
        }
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // 停止位置更新和导航
        if (locationManager != null) {
            locationManager.stopLocationUpdates();
        }
        if (voiceNavigationHelper != null) {
            voiceNavigationHelper.stopNavigation();
        }
        // 清理对话框引用
        navigationDialog = null;
        btnNavigationButton = null;
    }

}

