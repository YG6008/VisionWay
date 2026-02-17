package com.example.myqm;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import androidx.core.app.ActivityCompat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class Sy extends Fragment {

    private PopupWindow callMenuPopup;
    private String routeText;
    private int count;
    private MediaPlayer mediaPlayer;
    private VibrationHelper vibrationHelper;
    private TtsHelper ttsHelper;
    private BreathingLightHelper breathingLightHelper; // 呼吸灯效果

    private ImageView sh;

    private RelativeLayout sh1qb, sh2qb, sh3qb, sh4qb;
    private ProgressBar progressBar;
    private Button azsh;
    private ScheduledExecutorService executor;
    private Handler handler; // 延迟初始化，使用主线程Handler
    
    // 呼叫相关
    private PopupWindow countdownPopup;
    private CountDownTimer countDownTimer;
    private String pendingPhoneNumber;
    private static final String PREFS_NAME = "account_security_prefs";
    private static final String KEY_FAMILY_CONTACT_1 = "family_contact_1"; // 妈妈
    private static final String KEY_FAMILY_CONTACT_2 = "family_contact_2"; // 爸爸




    @SuppressLint("ClickableViewAccessibility")
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // 性能优化：缓存Context，避免重复调用requireContext()
        android.content.Context context = requireContext();
        
        // 根据当前语言加载对应的布局文件
        View view = inflater.inflate(LayoutResourceManager.getSyLayout(context), container, false);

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
        
        // 初始化呼吸灯效果辅助类
        breathingLightHelper = new BreathingLightHelper();
        
        // 初始化Handler（使用主线程的Looper）
        handler = new Handler(context.getMainLooper());
        
        // #region agent log - Debug container sizes
        view.post(() -> {
            try {
                View yjhj = view.findViewById(R.id.yjhj);
                View yyqh = view.findViewById(R.id.yyqh);
                View sosQZ = view.findViewById(R.id.sosQZ);
                View cydd = view.findViewById(R.id.cydd);
                
                if (yjhj != null && yyqh != null && sosQZ != null && cydd != null) {
                    java.io.FileWriter fw = new java.io.FileWriter(
                            "d:\\Android Studio Space\\MyQM\\.cursor\\debug.log", true);
                    fw.write(String.format(
                            "{\"id\":\"log_%d_%s\",\"timestamp\":%d,\"location\":\"Sy.java:72\"," +
                            "\"message\":\"Container dimensions\",\"data\":{" +
                            "\"yjhj_width\":%d,\"yjhj_height\":%d,\"yyqh_width\":%d,\"yyqh_height\":%d," +
                            "\"sosQZ_width\":%d,\"sosQZ_height\":%d,\"cydd_width\":%d,\"cydd_height\":%d," +
                            "\"yjhj_layout_width\":%d,\"yjhj_layout_height\":%d," +
                            "\"yyqh_layout_width\":%d,\"yyqh_layout_height\":%d," +
                            "\"sosQZ_layout_width\":%d,\"sosQZ_layout_height\":%d," +
                            "\"cydd_layout_width\":%d,\"cydd_layout_height\":%d}," +
                            "\"sessionId\":\"debug-session\",\"runId\":\"run1\",\"hypothesisId\":\"A\"}\n",
                            System.currentTimeMillis(),
                            java.util.UUID.randomUUID().toString().substring(0, 8),
                            System.currentTimeMillis(),
                            yjhj.getWidth(), yjhj.getHeight(),
                            yyqh.getWidth(), yyqh.getHeight(),
                            sosQZ.getWidth(), sosQZ.getHeight(),
                            cydd.getWidth(), cydd.getHeight(),
                            yjhj.getLayoutParams().width, yjhj.getLayoutParams().height,
                            yyqh.getLayoutParams().width, yyqh.getLayoutParams().height,
                            sosQZ.getLayoutParams().width, sosQZ.getLayoutParams().height,
                            cydd.getLayoutParams().width, cydd.getLayoutParams().height));
                    fw.close();
                }
            } catch (Exception e) {}
        });
        // #endregion

       /* Vibrator  vibrator = (Vibrator) requireActivity().getSystemService(Context.VIBRATOR_SERVICE);
           view.findViewById(R.id.azsh).setOnClickListener(v -> {
            ModernDialog.showShort(getContext(), "语音功能正在初始化");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // 对于 API 26 及以上
                VibrationEffect vibrationEffect = VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE);
                vibrator.vibrate(vibrationEffect); }
            else {
                // 对于低于 API 26 的版本
                vibrator.vibrate(50);// 震动持续时间为50毫秒 }
            }
        });*/

        sh1qb = view.findViewById(R.id.sh1qb);
        sh1qb.setVisibility(View.INVISIBLE);
        sh2qb = view.findViewById(R.id.sh2qb);
        sh2qb.setVisibility(View.INVISIBLE);
        sh3qb = view.findViewById(R.id.sh3qb);
        sh3qb.setVisibility(View.INVISIBLE);
        sh4qb = view.findViewById(R.id.sh4qb);
        sh4qb.setVisibility(View.INVISIBLE);

        progressBar = view.findViewById(R.id.progressBar);
        progressBar.setMax(10000);

        azsh = view.findViewById(R.id.azsh);

// 设置按钮点击事件
        azsh.setOnTouchListener((v, event) -> {
            float startY = event.getY();

            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    progressBar.setProgress(0);
                    progressBar.setVisibility(View.VISIBLE);
                    return true; // 事件被消费

                case MotionEvent.ACTION_MOVE:
                    // 获取当前触摸位置
                    float currentY = event.getY();
                    // 计算滑动距离
                    float deltaY = startY - currentY;

                    // 设置一个阈值来判断是否触发点击事件
                    if (deltaY > 100) { // THRESHOLD 是一个预定义的阈值，比如 100 像素
                        // 触发点击事件
                        progressBar.setProgress(0);
                        progressBar.setVisibility(View.INVISIBLE);
                        return true;
                    }
                    break;

                case MotionEvent.ACTION_UP:
                    if (count == 0) {
                        // 第一次点击
                        sh1qb.setVisibility(View.VISIBLE);
                        count++;
                        if (handler != null) {
                            handler.postDelayed(() -> {
                                if (sh2qb != null && progressBar != null) {
                            sh2qb.setVisibility(View.VISIBLE);
                            progressBar.setVisibility(View.INVISIBLE);
                                }
                        }, 1500);
                        }
                    } else {
                        // 后续点击
                        sh3qb.setVisibility(View.VISIBLE);
                        if (handler != null) {
                            handler.postDelayed(() -> {
                                if (sh4qb != null && progressBar != null) {
                            sh4qb.setVisibility(View.VISIBLE);
                            progressBar.setVisibility(View.INVISIBLE);
                                }
                        }, 2500);
                        }
                    }


                    progressBar.setVisibility(View.INVISIBLE);
                    break;

                case MotionEvent.ACTION_CANCEL:
                    // 松手或取消时隐藏 ProgressBar
                    progressBar.setVisibility(View.INVISIBLE);
                    return true; // 事件被消费
            }
            return true;
        });




        // 初始化视图
        sh = view.findViewById(R.id.sh);

        sh.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            // 启动AI语音对话界面
            Intent intent = new Intent(requireContext(), AiChatActivity.class);
            startActivity(intent);
        });

        view.findViewById(R.id.fh).setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            view.findViewById(R.id.sh1).setVisibility(View.VISIBLE);
            view.findViewById(R.id.sh2).setVisibility(View.GONE);

            sh1qb.setVisibility(View.INVISIBLE);
            sh2qb.setVisibility(View.INVISIBLE);
            sh3qb.setVisibility(View.INVISIBLE);
            sh4qb.setVisibility(View.INVISIBLE);
            count = 0;

        });

        view.findViewById(R.id.yyqh).setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            
            // 显示语言选择对话框
            showLanguageSelectionDialog();
        });
        // 延迟初始化MediaPlayer，避免在onCreateView中创建
        view.findViewById(R.id.sosQZ).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    vibrationHelper.vibrate(100);
                    
                    // 启动呼吸灯效果
                    View sosQZView = view.findViewById(R.id.sosQZ);
                    if (sosQZView != null && breathingLightHelper != null) {
                        breathingLightHelper.startBreathing(sosQZView);
                    }
                    
                    // 释放旧的MediaPlayer
                    if (mediaPlayer != null) {
                        try {
                            if (mediaPlayer.isPlaying()) {
                                mediaPlayer.stop();
                            }
                            mediaPlayer.release();
                        } catch (Exception e) {
                            // 忽略异常
                        }
                        mediaPlayer = null;
                    }
                    
                    // 创建新的MediaPlayer
                    try {
                    mediaPlayer = MediaPlayer.create(getContext(), R.raw.sos);
                    view.findViewById(R.id.sh1).setVisibility(View.GONE);
                    view.findViewById(R.id.overlay).setVisibility(View.VISIBLE);
                        if (handler != null) {
                            handler.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            if (mediaPlayer != null && !mediaPlayer.isPlaying()) {
                                        try {
                                mediaPlayer.setLooping(true);
                                mediaPlayer.start(); // 开始播放音乐
                                PlaybackParams playbackParams = new PlaybackParams();
                                            // 设置播放速度为 1.25 倍速
                                playbackParams.setSpeed(1.25f);
                                mediaPlayer.setPlaybackParams(playbackParams);
                                        } catch (Exception e) {
                                            // 忽略播放异常
                                        }
                            }
                        }
                    }, 500);
                        }
                    } catch (Exception e) {
                        ModernDialog.showShort(getContext(), "音频播放失败");
                    }
                }
            });

        view.findViewById(R.id.jjqzqx).setOnClickListener(v->{
            vibrationHelper.vibrate(30);
            // 停止呼吸灯效果
            if (breathingLightHelper != null) {
                breathingLightHelper.stopBreathing();
            }
            view.findViewById(R.id.overlay).setVisibility(View.GONE);
            view.findViewById(R.id.sh1).setVisibility(View.VISIBLE);
            if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
                mediaPlayer.release();
                mediaPlayer = null;
            }
        });

        view.findViewById(R.id.cydd).setOnClickListener(v->{
            vibrationHelper.vibrate(30);
            view.findViewById(R.id.sh1).setVisibility(View.GONE);
            view.findViewById(R.id.cyddjm).setVisibility(View.VISIBLE);
        });
        view.findViewById(R.id.cyddfh).setOnClickListener(v->{
            vibrationHelper.vibrate(30);
            view.findViewById(R.id.sh1).setVisibility(View.VISIBLE);
            view.findViewById(R.id.cyddjm).setVisibility(View.GONE);
        });


        initCallMenuPopup();

        View yjhj = view.findViewById(R.id.yjhj);

        ImageView ldwz = view.findViewById(R.id.ldwz);
        TextView ldwz1 = view.findViewById(R.id.ldwz1);
        TextView sshj = view.findViewById(R.id.sshj);
        TextView sshj1 = view.findViewById(R.id.sshj1);
        // 性能优化：根据当前语言使用对应的提示语
        String prefix = getEnvironmentAnnouncementPrefix(context);
        routeText = prefix + ",,," + sshj.getText().toString().replace("实时环境描述", "") + sshj1.getText().toString() + "，";
        setOnClickListener(ldwz, ldwz1);
        
        // 为导航文本添加双击放大功能
        setupDoubleClickZoom(sshj1);
        
        // 确保下面两个容器与上面两个容器尺寸一致
        ensureContainerSizesConsistent(view);

        yjhj.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);  // 点击一键呼叫时震动反馈
            showCallMenu(v);
        });

        // applyLanguage方法已删除，现在通过XML文件实现语言切换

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
    }

    private void setOnClickListener(View... views) {
        for (View v : views) {
            v.setOnClickListener(v1 -> {
                vibrationHelper.vibrate(30);
                readEnvironmentText();
            });
        }
    }

    /**
     * 朗读实时环境描述
     * 性能优化：根据当前语言使用对应的提示语
     */
    private void readEnvironmentText() {
        View view = getView();
        if (view == null) return;
        
        TextView sshj = view.findViewById(R.id.sshj);
        TextView sshj1 = view.findViewById(R.id.sshj1);
        
        if (sshj != null && sshj1 != null && ttsHelper != null) {
            // 获取当前语言对应的提示语
            String prefix = getEnvironmentAnnouncementPrefix(requireContext());
            String text = prefix + 
                         sshj.getText().toString().replace("实时环境描述", "") + 
                         sshj1.getText().toString();
            ttsHelper.speak(text);
        }
    }
    
    /**
     * 根据当前语言获取环境播报提示语
     * @param context Context对象
     * @return 对应语言的提示语
     */
    private String getEnvironmentAnnouncementPrefix(Context context) {
        String currentLang = LayoutResourceManager.getCurrentLanguage(context);
        
        switch (currentLang) {
            case LayoutResourceManager.LANG_UY:
                // 维吾尔语：即将为您描述当前环境，在您当前所处的位置中
                return "ھازىر سىزگە مۇھىتنى چۈشەندۈرۈپ بېرىش، سىز ھازىر تۇرۇۋاتقان ئورۇندا، ";
            case LayoutResourceManager.LANG_KK:
                // 哈萨克语：即将为您描述当前环境，在您当前所处的位置中
                return "Сізге қазіргі ортаны сипаттап беру, сіз қазір тұрған орында, ";
            case LayoutResourceManager.LANG_MN:
                // 蒙古语：即将为您描述当前环境，在您当前所处的位置中
                return "Таныг одоогийн орчныг тайлбарлаж өгөх, та одоо байрлаж буй газарт, ";
            case LayoutResourceManager.LANG_KY:
                // 柯尔克孜语：即将为您描述当前环境，在您当前所处的位置中
                return "Сизге азыркы айлана-чөйрөнү сүрөттөп берүү, сиз азыр турган жерде, ";
            case LayoutResourceManager.LANG_ZH:
            default:
                // 简体中文：即将为您描述当前环境，在您当前所处的位置中
                return "即将为您描述当前环境，在您当前所处的位置中，";
        }
    }

    /**
     * 设置双击放大功能
     */
    private void setupDoubleClickZoom(TextView textView) {
        final long[] lastClickTime = {0};
        final int DOUBLE_CLICK_TIME_DELTA = 300; // 双击时间间隔（毫秒）

        textView.setOnClickListener(v -> {
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastClickTime[0] < DOUBLE_CLICK_TIME_DELTA) {
                // 双击事件
                vibrationHelper.vibrate(50);
                showZoomDialog(textView.getText().toString());
                lastClickTime[0] = 0; // 重置，避免连续触发
            } else {
                lastClickTime[0] = currentTime;
            }
        });
    }

    /**
     * 确保容器尺寸一致
     * 性能优化：减少嵌套调用，缓存findViewById结果，减少重复检查
     */
    private void ensureContainerSizesConsistent(View view) {
        if (view == null) {
            return;
        }
        
        // 性能优化：缓存Context检查结果
        android.content.Context context = getContext();
        if (context == null || !isAdded()) {
            return;
        }
        
        // 使用View的post方法，更安全
        view.post(() -> {
            try {
                // 检查Fragment是否仍然attached
                if (getContext() == null || !isAdded() || view == null) {
                    return;
                }
                
                // 性能优化：缓存findViewById结果
                View yjhj = view.findViewById(R.id.yjhj);
                View yyqh = view.findViewById(R.id.yyqh);
                View sosQZ = view.findViewById(R.id.sosQZ);
                View cydd = view.findViewById(R.id.cydd);
                
                if (yjhj == null || yyqh == null || sosQZ == null || cydd == null) {
                    return;
                }
                
                // 性能优化：减少嵌套，使用单个postDelayed，并缓存View引用
                final View finalYjhj = yjhj;
                final View finalYyqh = yyqh;
                final View finalSosQZ = sosQZ;
                final View finalCydd = cydd;
                
                view.postDelayed(() -> {
                    try {
                        // 检查Fragment是否仍然attached
                        if (getContext() == null || !isAdded() || view == null) {
                            return;
                        }
                        
                        int yjhjWidth = finalYjhj.getWidth();
                        int yjhjHeight = finalYjhj.getHeight();
                        int yyqhWidth = finalYyqh.getWidth();
                        int yyqhHeight = finalYyqh.getHeight();
                        
                        if (yjhjWidth > 0 && yjhjHeight > 0 && yyqhWidth > 0 && yyqhHeight > 0) {
                            // 直接使用LayoutParams设置固定尺寸
                            android.view.ViewGroup.LayoutParams sosQZParamsRaw = finalSosQZ.getLayoutParams();
                            android.view.ViewGroup.LayoutParams cyddParamsRaw = finalCydd.getLayoutParams();
                            
                            if (sosQZParamsRaw == null || cyddParamsRaw == null) {
                                return;
                            }
                            
                            // 检查类型转换
                            if (!(sosQZParamsRaw instanceof androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) ||
                                !(cyddParamsRaw instanceof androidx.constraintlayout.widget.ConstraintLayout.LayoutParams)) {
                                return;
                            }
                            
                            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams sosQZParams = 
                                (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) sosQZParamsRaw;
                            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams cyddParams = 
                                (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) cyddParamsRaw;
                            
                            // 设置固定宽度和高度（使用实际测量的值）
                            sosQZParams.width = yjhjWidth;
                            sosQZParams.height = yjhjHeight;
                            cyddParams.width = yyqhWidth;
                            cyddParams.height = yyqhHeight;
                            
                            finalSosQZ.setLayoutParams(sosQZParams);
                            finalCydd.setLayoutParams(cyddParams);
                        }
                    } catch (Exception e) {
                        // 静默处理错误，避免崩溃
                    }
                }, 500);
            } catch (Exception e) {
                // 静默处理错误，避免崩溃
            }
        });
    }

    /**
     * 显示放大文本对话框（使用自定义美观布局）
     */
    private void showZoomDialog(String text) {
        // 加载自定义布局
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_text_content, null);
        
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setView(dialogView);
        builder.setCancelable(true);
        
        // 创建对话框
        android.app.AlertDialog dialog = builder.create();
        
        // 设置对话框窗口
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            // 设置对话框宽度为屏幕宽度的90%，高度为屏幕高度的85%
            android.util.DisplayMetrics displayMetrics = new android.util.DisplayMetrics();
            requireActivity().getWindowManager().getDefaultDisplay().getMetrics(displayMetrics);
            int screenWidth = displayMetrics.widthPixels;
            int screenHeight = displayMetrics.heightPixels;
            
            android.view.WindowManager.LayoutParams params = window.getAttributes();
            params.width = (int) (screenWidth * 0.9);
            params.height = (int) (screenHeight * 0.85);
            params.gravity = android.view.Gravity.CENTER;
            window.setAttributes(params);
        }
        
        // 设置文本内容
        TextView tvContent = dialogView.findViewById(R.id.tv_content);
        if (tvContent != null) {
            tvContent.setText(text);
        }
        
        // 关闭按钮点击事件
        TextView btnClose = dialogView.findViewById(R.id.btn_close);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 确定按钮点击事件
        TextView btnConfirm = dialogView.findViewById(R.id.btn_confirm);
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                vibrationHelper.vibrate(30);
                dialog.dismiss();
            });
        }
        
        // 显示对话框
        dialog.show();
    }


    private void initCallMenuPopup() {
        View popupView = LayoutInflater.from(getContext()).inflate(LayoutResourceManager.getSyYjhjLayout(requireContext()), null);

        callMenuPopup = new PopupWindow(popupView,
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);  // 全屏显示，背景虚化

        callMenuPopup.setBackgroundDrawable(ContextCompat.getDrawable(requireContext(), android.R.color.transparent));
        callMenuPopup.setOutsideTouchable(true);
        callMenuPopup.setFocusable(true);  // 允许获取焦点，确保可以点击
        callMenuPopup.setTouchable(true);  // 允许触摸交互
        
        // 点击背景（虚化区域）关闭菜单
        View rootView = popupView;
        rootView.setOnClickListener(v -> {
            // 点击根布局（背景虚化区域）时关闭菜单
            if (v == rootView) {
                callMenuPopup.dismiss();
            }
        });
        
        // 阻止菜单容器内的点击事件冒泡到根布局
        View menuContainer = popupView.findViewById(R.id.menu_container);
        if (menuContainer != null) {
            menuContainer.setOnClickListener(v -> {
                // 阻止事件冒泡，防止点击菜单内容时关闭菜单
            });
            menuContainer.setClickable(true);
            menuContainer.setFocusable(false);
        }

        setOnClickListenersForPopupItems(popupView);
    }

    private void setOnClickListenersForPopupItems(View popupView) {
        // 使用ConstraintLayout作为点击区域，支持更好的点击效果
        View hjjhc = popupView.findViewById(R.id.hjjhc);
        View hjjc = popupView.findViewById(R.id.hjjc);
        View hjbb = popupView.findViewById(R.id.hjbb);
        View hjmm = popupView.findViewById(R.id.hjmm);

        // 呼叫120（救护车）
        hjjhc.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            callMenuPopup.dismiss();
            startCallWithCountdown("120", "120");
        });

        // 呼叫110（警察）
        hjjc.setOnClickListener(v -> {
            vibrationHelper.vibrate(50);
            callMenuPopup.dismiss();
            startCallWithCountdown("110", "110");
        });

        // 呼叫爸爸
        hjbb.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            callMenuPopup.dismiss();
            checkAndCallFamilyContact("爸爸", KEY_FAMILY_CONTACT_2);
        });

        // 呼叫妈妈
        hjmm.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            callMenuPopup.dismiss();
            checkAndCallFamilyContact("妈妈", KEY_FAMILY_CONTACT_1);
        });
    }
    
    /**
     * 检查亲情号是否设置，如果设置了则呼叫，否则提示设置
     */
    private void checkAndCallFamilyContact(String contactName, String contactKey) {
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String phoneNumber = prefs.getString(contactKey, "");
        
        if (phoneNumber == null || phoneNumber.isEmpty() || phoneNumber.length() != 11) {
            // 亲情号未设置，提示用户
            ModernDialog.showShort(requireContext(), "请先设置" + contactName + "的亲情号后才能启用该功能");
        } else {
            // 亲情号已设置，开始呼叫
            startCallWithCountdown(phoneNumber, contactName);
        }
    }
    
    /**
     * 开始呼叫，显示4秒倒计时
     */
    private void startCallWithCountdown(String phoneNumber, String displayName) {
        pendingPhoneNumber = phoneNumber;
        
        // 创建倒计时对话框
        View countdownView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_call_countdown, null);
        TextView tvCountdown = countdownView.findViewById(R.id.tv_countdown);
        TextView tvCallInfo = countdownView.findViewById(R.id.tv_call_info);
        TextView btnCancel = countdownView.findViewById(R.id.btn_cancel_call);
        
        tvCallInfo.setText("正在呼叫 " + displayName);
        
        // 创建PopupWindow
        countdownPopup = new PopupWindow(countdownView,
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        countdownPopup.setBackgroundDrawable(ContextCompat.getDrawable(requireContext(), android.R.color.transparent));
        countdownPopup.setOutsideTouchable(false);
        countdownPopup.setFocusable(true);
        
        // 取消按钮点击事件
        btnCancel.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            cancelCall();
        });
        
        // 点击背景也可以取消
        countdownView.setOnClickListener(v -> {
            if (v == countdownView) {
                cancelCall();
            }
        });
        
        // 显示倒计时对话框
        View rootView = requireActivity().getWindow().getDecorView();
        countdownPopup.showAtLocation(rootView, Gravity.CENTER, 0, 0);
        
        // 开始倒计时
        startCountDownTimer(tvCountdown);
    }
    
    /**
     * 开始倒计时
     */
    private void startCountDownTimer(TextView tvCountdown) {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        
        countDownTimer = new CountDownTimer(4000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long secondsRemaining = millisUntilFinished / 1000;
                tvCountdown.setText(String.valueOf(secondsRemaining));
                // 震动反馈
                vibrationHelper.vibrate(50);
            }

            @Override
            public void onFinish() {
                // 倒计时结束，开始拨打电话
                makePhoneCall(pendingPhoneNumber);
                // 关闭倒计时对话框
                if (countdownPopup != null && countdownPopup.isShowing()) {
                    countdownPopup.dismiss();
                }
            }
        };
        countDownTimer.start();
    }
    
    /**
     * 取消呼叫
     */
    private void cancelCall() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
        if (countdownPopup != null && countdownPopup.isShowing()) {
            countdownPopup.dismiss();
        }
        pendingPhoneNumber = null;
    }
    
    /**
     * 拨打电话
     */
    private void makePhoneCall(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            return;
        }
        
        // 检查拨打电话权限
        if (ActivityCompat.checkSelfPermission(requireContext(), android.Manifest.permission.CALL_PHONE) 
                != PackageManager.PERMISSION_GRANTED) {
            ModernDialog.showShort(requireContext(), "需要拨打电话权限");
            return;
        }
        
        try {
            Intent intent = new Intent(Intent.ACTION_CALL);
            intent.setData(Uri.parse("tel:" + phoneNumber));
            startActivity(intent);
        } catch (Exception e) {
            ModernDialog.showShort(requireContext(), "拨打电话失败: " + e.getMessage());
        }
    }

    public void showCallMenu(View view) {
        // 显示弹出菜单，使用CENTER定位，确保背景虚化效果
        callMenuPopup.showAtLocation(view, Gravity.CENTER, 0, 0);
        // 确保PopupWindow获取焦点，以便正常交互
        callMenuPopup.update();
    }



    // applyLanguage方法已删除，现在通过XML文件实现语言切换

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // 停止呼吸灯效果，避免内存泄漏
        if (breathingLightHelper != null) {
            breathingLightHelper.stopBreathing();
        }
        // 清理倒计时
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
        if (countdownPopup != null && countdownPopup.isShowing()) {
            countdownPopup.dismiss();
        }
        // 释放MediaPlayer资源
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception e) {
                // 忽略异常
            }
            mediaPlayer = null;
        }
        // 清理Handler中的回调
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
    }
    
    /**
     * 显示语言选择对话框
     */
    private void showLanguageSelectionDialog() {
        // 获取当前语言
        String currentLang = LayoutResourceManager.getCurrentLanguage(requireContext());
        android.util.Log.d("Sy", "当前语言: " + currentLang);
        
        // 语言列表（排除简体中文）
        String[] languages = {"维吾尔语", "哈萨克语", "蒙古语", "柯尔克孜语"};
        
        // 加载自定义布局
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(requireContext());
        android.view.View dialogView = inflater.inflate(R.layout.dialog_language_selection, null);
        
        // 获取标题和按钮视图
        android.widget.TextView tvTitle = dialogView.findViewById(R.id.tv_title);
        android.widget.TextView btnCancel = dialogView.findViewById(R.id.btn_cancel);
        
        // 获取各个选项视图
        androidx.cardview.widget.CardView optionChinese = dialogView.findViewById(R.id.option_chinese);
        androidx.cardview.widget.CardView optionUyghur = dialogView.findViewById(R.id.option_uyghur);
        androidx.cardview.widget.CardView optionKazakh = dialogView.findViewById(R.id.option_kazakh);
        androidx.cardview.widget.CardView optionMongolian = dialogView.findViewById(R.id.option_mongolian);
        androidx.cardview.widget.CardView optionKyrgyz = dialogView.findViewById(R.id.option_kyrgyz);
        
        // 获取选项文本视图
        android.widget.TextView tvChineseLabel = dialogView.findViewById(R.id.tv_chinese_label);
        android.widget.TextView tvUyghurLabel = dialogView.findViewById(R.id.tv_uyghur_label);
        android.widget.TextView tvKazakhLabel = dialogView.findViewById(R.id.tv_kazakh_label);
        android.widget.TextView tvMongolianLabel = dialogView.findViewById(R.id.tv_mongolian_label);
        android.widget.TextView tvKyrgyzLabel = dialogView.findViewById(R.id.tv_kyrgyz_label);
        
        // 获取选中标记视图
        android.view.View checkChinese = dialogView.findViewById(R.id.iv_chinese_check);
        android.view.View checkUyghur = dialogView.findViewById(R.id.iv_uyghur_check);
        android.view.View checkKazakh = dialogView.findViewById(R.id.iv_kazakh_check);
        android.view.View checkMongolian = dialogView.findViewById(R.id.iv_mongolian_check);
        android.view.View checkKyrgyz = dialogView.findViewById(R.id.iv_kyrgyz_check);
        
        // 根据当前语言设置文本内容
        if ("维吾尔语".equals(currentLang)) {
            tvTitle.setText("تىل تاللاش");
            btnCancel.setText("ئەمەلدىن قالدۇرۇش");
            tvChineseLabel.setText("جۇڭگوچە");
            tvUyghurLabel.setText("ئۇيغۇرچە");
            tvKazakhLabel.setText("قازاقچە");
            tvMongolianLabel.setText("موڭغۇلچە");
            tvKyrgyzLabel.setText("قىرغىزچە");
        } else if ("哈萨克语".equals(currentLang)) {
            tvTitle.setText("Тілді таңдау");
            btnCancel.setText("Болдырмау");
            tvChineseLabel.setText("Қытайша");
            tvUyghurLabel.setText("Ұйғырша");
            tvKazakhLabel.setText("Қазақша");
            tvMongolianLabel.setText("Моңғолша");
            tvKyrgyzLabel.setText("Қырғызша");
        } else if ("蒙古语".equals(currentLang)) {
            tvTitle.setText("Хэл сонгох");
            btnCancel.setText("Цуцлах");
            tvChineseLabel.setText("Хятад");
            tvUyghurLabel.setText("Уйгур");
            tvKazakhLabel.setText("Хасаг");
            tvMongolianLabel.setText("Монгол");
            tvKyrgyzLabel.setText("Киргиз");
        } else if ("柯尔克孜语".equals(currentLang)) {
            tvTitle.setText("Тил тандап");
            btnCancel.setText("Жокко чыгаруу");
            tvChineseLabel.setText("Кытай");
            tvUyghurLabel.setText("Уйгур");
            tvKazakhLabel.setText("Казак");
            tvMongolianLabel.setText("Монгол");
            tvKyrgyzLabel.setText("Кыргыз");
        } else {
            // 简体中文
            tvTitle.setText("选择语言");
            btnCancel.setText("取消");
            tvChineseLabel.setText("简体中文");
            tvUyghurLabel.setText("维吾尔语");
            tvKazakhLabel.setText("哈萨克语");
            tvMongolianLabel.setText("蒙古语");
            tvKyrgyzLabel.setText("柯尔克孜语");
        }
        
        // 根据当前语言设置选中状态
        checkChinese.setVisibility(android.view.View.GONE);
        checkUyghur.setVisibility(android.view.View.GONE);
        checkKazakh.setVisibility(android.view.View.GONE);
        checkMongolian.setVisibility(android.view.View.GONE);
        checkKyrgyz.setVisibility(android.view.View.GONE);
        
        if ("简体中文".equals(currentLang) || (currentLang == null || currentLang.isEmpty())) {
            checkChinese.setVisibility(android.view.View.VISIBLE);
        } else if ("维吾尔语".equals(currentLang)) {
            checkUyghur.setVisibility(android.view.View.VISIBLE);
        } else if ("哈萨克语".equals(currentLang)) {
            checkKazakh.setVisibility(android.view.View.VISIBLE);
        } else if ("蒙古语".equals(currentLang)) {
            checkMongolian.setVisibility(android.view.View.VISIBLE);
        } else if ("柯尔克孜语".equals(currentLang)) {
            checkKyrgyz.setVisibility(android.view.View.VISIBLE);
        }
        
        // 创建对话框
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
        builder.setView(dialogView);
        android.app.AlertDialog dialog = builder.create();
        
        // 设置选项点击事件
        optionChinese.setOnClickListener(v -> {
            handleLanguageSelection(dialog, "简体中文", currentLang);
        });
        
        optionUyghur.setOnClickListener(v -> {
            handleLanguageSelection(dialog, "维吾尔语", currentLang);
        });
        
        optionKazakh.setOnClickListener(v -> {
            handleLanguageSelection(dialog, "哈萨克语", currentLang);
        });
        
        optionMongolian.setOnClickListener(v -> {
            handleLanguageSelection(dialog, "蒙古语", currentLang);
        });
        
        optionKyrgyz.setOnClickListener(v -> {
            handleLanguageSelection(dialog, "柯尔克孜语", currentLang);
        });
        
        // 设置关闭按钮
        android.widget.TextView btnClose = dialogView.findViewById(R.id.btn_close);
        btnClose.setOnClickListener(v -> dialog.dismiss());
        
        // 设置取消按钮
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        
        // 显示对话框
        dialog.show();
        
        // 设置对话框窗口属性
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            android.view.WindowManager.LayoutParams params = window.getAttributes();
            params.width = (int) (getResources().getDisplayMetrics().widthPixels * 0.85);
            params.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT;
            window.setAttributes(params);
        }
    }
    
    /**
     * 处理语言选择
     */
    private void handleLanguageSelection(android.app.AlertDialog dialog, String selectedLanguage, String currentLang) {
        android.util.Log.d("Sy", "选择的语言: " + selectedLanguage);
        
        // 检查是否选择了相同的语言
        String actualCurrentLang = (currentLang == null || currentLang.isEmpty()) ? "简体中文" : currentLang;
        if (selectedLanguage.equals(actualCurrentLang)) {
            String message;
            if ("维吾尔语".equals(actualCurrentLang)) {
                message = "ھازىر " + getLanguageNameInCurrentLang(selectedLanguage, actualCurrentLang) + " تىلىدا";
            } else if ("哈萨克语".equals(actualCurrentLang)) {
                message = "Қазір " + getLanguageNameInCurrentLang(selectedLanguage, actualCurrentLang) + " тілінде";
            } else if ("蒙古语".equals(actualCurrentLang)) {
                message = "Одоо " + getLanguageNameInCurrentLang(selectedLanguage, actualCurrentLang) + " хэл дээр";
            } else if ("柯尔克孜语".equals(actualCurrentLang)) {
                message = "Азыр " + getLanguageNameInCurrentLang(selectedLanguage, actualCurrentLang) + " тилинде";
            } else {
                message = "当前已经是" + selectedLanguage;
            }
            ModernDialog.showShort(getContext(), message);
            dialog.dismiss();
            return;
        }
        
        // 保存新语言
        LayoutResourceManager.setCurrentLanguage(requireContext(), selectedLanguage);
        
        // 验证是否保存成功
        String savedLang = LayoutResourceManager.getCurrentLanguage(requireContext());
        android.util.Log.d("Sy", "保存后的语言: " + savedLang);
        
        // 如果保存失败，提示用户
        if (!selectedLanguage.equals(savedLang)) {
            android.util.Log.e("Sy", "语言保存失败！");
            String errorMessage;
            if ("维吾尔语".equals(actualCurrentLang)) {
                errorMessage = "تىل تەڭشىكى مەغلۇپ بولدى، قايتا سىناڭ";
            } else if ("哈萨克语".equals(actualCurrentLang)) {
                errorMessage = "Тіл баптауы сәтсіз аяқталды, қайталаңыз";
            } else if ("蒙古语".equals(actualCurrentLang)) {
                errorMessage = "Хэл тохиргоо амжилтгүй боллоо, дахин оролдоно уу";
            } else if ("柯尔克孜语".equals(actualCurrentLang)) {
                errorMessage = "Тил жөндөө ишке ашкан жок, кайра аракет кылыңыз";
            } else {
                errorMessage = "语言设置失败，请重试";
            }
            ModernDialog.showShort(getContext(), errorMessage);
            dialog.dismiss();
            return;
        }
        
        // 显示提示
        String switchMessage;
        if ("维吾尔语".equals(actualCurrentLang)) {
            switchMessage = getLanguageNameInCurrentLang(selectedLanguage, actualCurrentLang) + " تىلىغا ئالماشتۇرۇۋاتىدۇ...";
        } else if ("哈萨克语".equals(actualCurrentLang)) {
            switchMessage = getLanguageNameInCurrentLang(selectedLanguage, actualCurrentLang) + " тіліне ауыстырылуда...";
        } else if ("蒙古语".equals(actualCurrentLang)) {
            switchMessage = getLanguageNameInCurrentLang(selectedLanguage, actualCurrentLang) + " хэл рүү шилжүүлж байна...";
        } else if ("柯尔克孜语".equals(actualCurrentLang)) {
            switchMessage = getLanguageNameInCurrentLang(selectedLanguage, actualCurrentLang) + " тилине которулуп жатат...";
        } else {
            switchMessage = "正在切换到" + selectedLanguage + "...";
        }
        ModernDialog.showShort(getContext(), switchMessage);
        
        // 关闭对话框
        dialog.dismiss();
        
        // 延迟重新创建Activity以加载新布局
        if (getActivity() != null && getView() != null) {
            getView().postDelayed(() -> {
                if (getActivity() != null) {
                    android.util.Log.d("Sy", "准备recreate Activity");
                    getActivity().recreate();
                }
            }, 300);
        }
    }
    
    /**
     * 获取语言在当前语言下的名称
     */
    private String getLanguageNameInCurrentLang(String language, String currentLang) {
        if ("维吾尔语".equals(currentLang)) {
            if ("简体中文".equals(language)) {
                return "جۇڭگوچە";
            } else if ("维吾尔语".equals(language)) {
                return "ئۇيغۇرچە";
            } else if ("哈萨克语".equals(language)) {
                return "قازاقچە";
            } else if ("蒙古语".equals(language)) {
                return "موڭغۇلچە";
            } else if ("柯尔克孜语".equals(language)) {
                return "قىرغىزچە";
            }
        } else if ("哈萨克语".equals(currentLang)) {
            if ("简体中文".equals(language)) {
                return "Қытайша";
            } else if ("维吾尔语".equals(language)) {
                return "Ұйғырша";
            } else if ("哈萨克语".equals(language)) {
                return "Қазақша";
            } else if ("蒙古语".equals(language)) {
                return "Моңғолша";
            } else if ("柯尔克孜语".equals(language)) {
                return "Қырғызша";
            }
        } else if ("蒙古语".equals(currentLang)) {
            if ("简体中文".equals(language)) {
                return "Хятад";
            } else if ("维吾尔语".equals(language)) {
                return "Уйгур";
            } else if ("哈萨克语".equals(language)) {
                return "Хасаг";
            } else if ("蒙古语".equals(language)) {
                return "Монгол";
            } else if ("柯尔克孜语".equals(language)) {
                return "Киргиз";
            }
        } else if ("柯尔克孜语".equals(currentLang)) {
            if ("简体中文".equals(language)) {
                return "Кытай";
            } else if ("维吾尔语".equals(language)) {
                return "Уйгур";
            } else if ("哈萨克语".equals(language)) {
                return "Казак";
            } else if ("蒙古语".equals(language)) {
                return "Монгол";
            } else if ("柯尔克孜语".equals(language)) {
                return "Кыргыз";
            }
        }
        return language;
    }
}


