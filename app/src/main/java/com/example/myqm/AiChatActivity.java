package com.example.myqm;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.LocationListener;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * AI语音对话界面
 * 支持语音输入、AI回复、文字显示、语音播放
 */
public class AiChatActivity extends BaseActivity {
    private static final int REQUEST_RECORD_AUDIO_PERMISSION = 200;
    
    private RecyclerView rvMessages;
    private TextView btnVoiceInput;
    private TextView btnTest;
    private TextView tvStatus;
    private ImageView btnBack;
    private TextView btnClear;
    
    private AiChatAdapter adapter;
    private List<AiChatMessage> messages;
    private AiChatManager aiChatManager;
    private TtsHelper ttsHelper;
    private VibrationHelper vibrationHelper;
    private LocationManager locationManager;
    
    private boolean isRecording = false;
    private Handler mainHandler;
    
    // 语音识别相关（使用Android原生，但可配置引擎）
    private android.speech.SpeechRecognizer speechRecognizer;
    private android.content.Intent speechRecognizerIntent;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_chat);
        
        mainHandler = new Handler(Looper.getMainLooper());
        
        initViews();
        initData();
        setupListeners();
        checkPermissions();
        
        // 初始化位置管理器
        locationManager = LocationManager.getInstance(this);
        
        // 初始化AI对话管理器（传入位置管理器）
        aiChatManager = AiChatManager.getInstance(this);
        aiChatManager.setLocationManager(locationManager);
        
        // 初始化TTS
        ttsHelper = TtsHelper.getInstance(this);
        
        // 初始化震动
        vibrationHelper = new VibrationHelper(this);
        
        // 初始化语音识别（不使用Google服务）
        initSpeechRecognizer();
        
        // 尝试获取当前位置并更新AI上下文
        updateLocationContext();
        
        // 应用字体大小
        applyFontSize();
    }
    
    private void initViews() {
        rvMessages = findViewById(R.id.rv_messages);
        btnVoiceInput = findViewById(R.id.btn_voice_input);
        btnTest = findViewById(R.id.btn_test);
        tvStatus = findViewById(R.id.tv_status);
        btnBack = findViewById(R.id.btn_back);
        btnClear = findViewById(R.id.btn_clear);
    }
    
    private void initData() {
        messages = new ArrayList<>();
        adapter = new AiChatAdapter(messages);
        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        rvMessages.setAdapter(adapter);
        
        // 添加欢迎消息
        AiChatMessage welcomeMsg = new AiChatMessage(
                AiChatMessage.TYPE_AI,
                "您好！我是视途AI助手，很高兴为您服务。按住下方按钮说话，我会尽力帮助您。"
        );
        messages.add(welcomeMsg);
        adapter.notifyItemInserted(0);
    }
    
    private void setupListeners() {
        // 返回按钮
        btnBack.setOnClickListener(v -> finish());
        
        // 清空对话
        btnClear.setOnClickListener(v -> clearConversation());
        
        // 测试按钮：点击发送"你好"
        btnTest.setOnClickListener(v -> {
            vibrationHelper.vibrate(30);
            onVoiceRecognized("你好");
        });
        
        // 按住说话按钮
        btnVoiceInput.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startVoiceInput();
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        stopVoiceInput();
                        return true;
                }
                return false;
            }
        });
    }
    
    /**
     * 检查权限
     */
    private void checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQUEST_RECORD_AUDIO_PERMISSION);
        }
    }
    
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_RECORD_AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // 权限已授予
            } else {
                Toast.makeText(this, "需要录音权限才能使用语音功能", Toast.LENGTH_LONG).show();
            }
        }
    }
    
    /**
     * 初始化语音识别
     */
    private void initSpeechRecognizer() {
        if (!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
            showStatus("设备不支持语音识别");
            Toast.makeText(this, "设备不支持语音识别，请检查系统设置或安装语音识别服务", Toast.LENGTH_LONG).show();
            return;
        }
        
        try {
            speechRecognizer = android.speech.SpeechRecognizer.createSpeechRecognizer(this);
            if (speechRecognizer == null) {
                Toast.makeText(this, "创建语音识别器失败，请检查系统设置", Toast.LENGTH_LONG).show();
                return;
            }
            
            speechRecognizerIntent = new android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            speechRecognizerIntent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            
            java.util.Locale locale = java.util.Locale.SIMPLIFIED_CHINESE;
            speechRecognizerIntent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, locale.toString());
            speechRecognizerIntent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale.toString());
            speechRecognizerIntent.putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 5);
            speechRecognizerIntent.putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            speechRecognizerIntent.putExtra("android.speech.extra.DICTATION_MODE", false);
            
            speechRecognizer.setRecognitionListener(new android.speech.RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                    mainHandler.post(() -> {
                        showStatus("正在聆听...");
                        vibrationHelper.vibrate(50);
                    });
                }
                
                @Override
                public void onBeginningOfSpeech() {
                    mainHandler.post(() -> showStatus("正在识别..."));
                }
                
                @Override
                public void onRmsChanged(float rmsdB) {}
                
                @Override
                public void onBufferReceived(byte[] buffer) {}
                
                @Override
                public void onEndOfSpeech() {
                    mainHandler.post(() -> showStatus("正在处理..."));
                }
                
                @Override
                public void onError(int error) {
                    String errorMsg = getErrorText(error);
                    mainHandler.post(() -> {
                        hideStatus();
                        isRecording = false;
                        btnVoiceInput.setText("按住我说话");
                        btnVoiceInput.setBackgroundResource(R.drawable.btn_login_rounded);
                        
                        if (error != android.speech.SpeechRecognizer.ERROR_CLIENT) {
                            String userFriendlyMsg = errorMsg;
                            if (error == android.speech.SpeechRecognizer.ERROR_NO_MATCH) {
                                userFriendlyMsg = "未识别到语音，请清晰地说普通话，并确保环境安静";
                            } else if (error == android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                                userFriendlyMsg = "未检测到语音，请按住按钮后开始说话";
                            } else if (error == android.speech.SpeechRecognizer.ERROR_NETWORK || 
                                      error == android.speech.SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
                                userFriendlyMsg = "网络错误，请检查网络连接";
                            } else if (error == android.speech.SpeechRecognizer.ERROR_SERVER) {
                                userFriendlyMsg = "语音识别服务暂时不可用，请稍后重试";
                            }
                            Toast.makeText(AiChatActivity.this, userFriendlyMsg, Toast.LENGTH_LONG).show();
                        }
                    });
                }
                
                @Override
                public void onResults(Bundle results) {
                    java.util.ArrayList<String> matches = results.getStringArrayList(
                            android.speech.SpeechRecognizer.RESULTS_RECOGNITION);
                    
                    if (matches != null && !matches.isEmpty()) {
                        String recognizedText = matches.get(0);
                        mainHandler.post(() -> {
                            hideStatus();
                            onVoiceRecognized(recognizedText);
                        });
                    } else {
                        mainHandler.post(() -> {
                            hideStatus();
                            Toast.makeText(AiChatActivity.this, "未识别到语音，请重试", Toast.LENGTH_LONG).show();
                        });
                    }
                }
                
                @Override
                public void onPartialResults(Bundle partialResults) {}
                
                @Override
                public void onEvent(int eventType, Bundle params) {}
            });
            
        } catch (Exception e) {
            showStatus("语音识别初始化失败");
        }
    }
    
    /**
     * 获取错误文本
     */
    private String getErrorText(int errorCode) {
        switch (errorCode) {
            case android.speech.SpeechRecognizer.ERROR_AUDIO:
                return "音频错误";
            case android.speech.SpeechRecognizer.ERROR_CLIENT:
                return "客户端错误";
            case android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                return "权限不足";
            case android.speech.SpeechRecognizer.ERROR_NETWORK:
                return "网络错误";
            case android.speech.SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                return "网络超时";
            case android.speech.SpeechRecognizer.ERROR_NO_MATCH:
                return "未识别到匹配结果";
            case android.speech.SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                return "识别器忙碌";
            case android.speech.SpeechRecognizer.ERROR_SERVER:
                return "服务器错误";
            case android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                return "未检测到语音";
            default:
                return "未知错误";
        }
    }
    
    /**
     * 开始语音输入
     */
    private void startVoiceInput() {
        if (isRecording) {
            return;
        }
        
        if (speechRecognizer == null) {
            Toast.makeText(this, "语音识别未初始化", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // 检查权限
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "需要录音权限才能使用语音功能", Toast.LENGTH_LONG).show();
            checkPermissions();
            return;
        }
        
        isRecording = true;
        btnVoiceInput.setText("正在聆听...");
        btnVoiceInput.setBackgroundColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));
        
        // 震动反馈
        vibrationHelper.vibrate(100);
        
        speechRecognizerIntent.putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, 
                java.util.Locale.SIMPLIFIED_CHINESE.toString());
        
        try {
            speechRecognizer.startListening(speechRecognizerIntent);
        } catch (Exception e) {
            isRecording = false;
            btnVoiceInput.setText("按住我说话");
            btnVoiceInput.setBackgroundResource(R.drawable.btn_login_rounded);
            Toast.makeText(this, "启动语音识别失败", Toast.LENGTH_LONG).show();
        }
    }
    
    /**
     * 停止语音输入
     */
    private void stopVoiceInput() {
        if (!isRecording) {
            return;
        }
        
        isRecording = false;
        btnVoiceInput.setText("按住我说话");
        btnVoiceInput.setBackgroundResource(R.drawable.btn_login_rounded);
        
        if (speechRecognizer != null) {
            try {
                speechRecognizer.stopListening();
            } catch (Exception e) {
                // 忽略停止错误
            }
        }
        
        hideStatus();
    }
    
    /**
     * 语音识别完成回调
     */
    private void onVoiceRecognized(String text) {
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        
        AiChatMessage userMessage = new AiChatMessage(AiChatMessage.TYPE_USER, text);
        messages.add(userMessage);
        adapter.notifyItemInserted(messages.size() - 1);
        scrollToBottom();
        
        showStatus("AI正在思考...");
        
        aiChatManager.sendMessage(text, new AiChatManager.AiResponseCallback() {
            @Override
            public void onResponse(String response) {
                mainHandler.post(() -> {
                    hideStatus();
                    AiChatMessage aiMessage = new AiChatMessage(AiChatMessage.TYPE_AI, response);
                    messages.add(aiMessage);
                    adapter.notifyItemInserted(messages.size() - 1);
                    scrollToBottom();
                    playAiVoice(response);
                });
            }
            
            @Override
            public void onError(String error) {
                mainHandler.post(() -> {
                    hideStatus();
                    Toast.makeText(AiChatActivity.this, "AI回复失败: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
    
    /**
     * 播放AI语音回复
     */
    private void playAiVoice(String text) {
        if (ttsHelper != null) {
            ttsHelper.speak(text);
        }
    }
    
    /**
     * 滚动到底部
     */
    private void scrollToBottom() {
        if (messages.size() > 0) {
            rvMessages.post(() -> {
                rvMessages.smoothScrollToPosition(messages.size() - 1);
            });
        }
    }
    
    /**
     * 显示状态提示
     */
    private void showStatus(String status) {
        tvStatus.setText(status);
        tvStatus.setVisibility(View.VISIBLE);
    }
    
    /**
     * 隐藏状态提示
     */
    private void hideStatus() {
        tvStatus.setVisibility(View.GONE);
    }
    
    /**
     * 清空对话
     */
    private void clearConversation() {
        messages.clear();
        adapter.notifyDataSetChanged();
        aiChatManager.clearHistory();
        
        // 重新添加欢迎消息
        AiChatMessage welcomeMsg = new AiChatMessage(
                AiChatMessage.TYPE_AI,
                "对话已清空。您好！我是视途AI助手，很高兴为您服务。"
        );
        messages.add(welcomeMsg);
        adapter.notifyItemInserted(0);
    }
    
    /**
     * 应用字体大小
     */
    private void applyFontSize() {
        FontSizeHelper.applyFontSizeToView(findViewById(android.R.id.content));
    }
    
    /**
     * 更新位置上下文
     */
    private void updateLocationContext() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    1001);
            return;
        }
        
        new Thread(() -> {
            try {
                if (locationManager != null && locationManager.hasLocationPermission()) {
                    LocationListener locationListener = new LocationListener() {
                        @Override
                        public void onLocationChanged(android.location.Location location) {
                            if (location != null) {
                                String address = locationManager.getCurrentAddress();
                                double lat = location.getLatitude();
                                double lng = location.getLongitude();
                                
                                if (aiChatManager != null) {
                                    aiChatManager.updateLocationContext(lat, lng, address);
                                }
                                locationManager.stopLocationUpdates();
                            }
                        }
                    };
                    
                    boolean started = locationManager.startLocationUpdates(locationListener);
                    if (started) {
                        Thread.sleep(5000);
                        android.location.Location lastKnown = locationManager.getCurrentLocation();
                        if (lastKnown != null) {
                            String address = locationManager.getCurrentAddress();
                            double lat = lastKnown.getLatitude();
                            double lng = lastKnown.getLongitude();
                            if (aiChatManager != null) {
                                aiChatManager.updateLocationContext(lat, lng, address);
                            }
                        }
                        locationManager.stopLocationUpdates();
                    }
                }
            } catch (Exception e) {
                // 忽略位置获取错误
            }
        }).start();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        if (locationManager != null) {
            locationManager.stopLocationUpdates();
        }
    }
}
