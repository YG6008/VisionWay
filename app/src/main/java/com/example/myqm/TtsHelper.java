package com.example.myqm;

import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.speech.tts.TextToSpeech;
import android.util.Log;

import java.util.List;
import java.util.Locale;

/**
 * 文本转语音（TTS）辅助类，用于无障碍语音播报
 */
public class TtsHelper {
    private static final String TAG = "TtsHelper";
    private static TtsHelper instance;
    private TextToSpeech tts;
    private boolean isInitialized = false;
    private Context context;
    private int initRetryCount = 0; // 初始化重试计数器
    private static final int MAX_INIT_RETRIES = 3; // 最大重试次数
    private Runnable onSpeakCompleteCallback; // 播报完成回调

    private TtsHelper(Context context) {
        this.context = context.getApplicationContext();
        // 延迟初始化，确保应用完全启动后再初始化TTS
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            initTts();
        }, 500);
    }

    /**
     * 获取TtsHelper实例（单例模式）
     */
    public static synchronized TtsHelper getInstance(Context context) {
        if (instance == null) {
            instance = new TtsHelper(context);
        }
        return instance;
    }

    /**
     * 初始化TTS引擎
     * 使用系统默认TTS引擎，不强制使用Google TTS
     */
    private void initTts() {
        initRetryCount = 0; // 重置重试计数器
        Log.d(TAG, "开始初始化TTS引擎");
        Log.d(TAG, "当前线程: " + Thread.currentThread().getName());
        
        // 先检查TTS引擎是否可用
        Intent checkIntent = new Intent();
        checkIntent.setAction(TextToSpeech.Engine.ACTION_CHECK_TTS_DATA);
        android.content.pm.ResolveInfo resolveInfo = context.getPackageManager().resolveActivity(checkIntent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
        if (resolveInfo == null) {
            Log.e(TAG, "未找到可用的TTS引擎，请检查系统设置");
            isInitialized = false;
            return;
        }
        Log.d(TAG, "找到TTS引擎: " + resolveInfo.activityInfo.packageName);
        
        // 先尝试使用系统默认引擎（不指定引擎名称，让系统自动选择）
        // 这样可以适配不同设备上的不同TTS引擎
        Log.d(TAG, "尝试1: 使用系统默认引擎（不指定引擎名称）");
        try {
            tts = new TextToSpeech(context, status -> {
            if (status == TextToSpeech.SUCCESS) {
                // 获取当前使用的TTS引擎信息
                String engineName = tts.getDefaultEngine();
                Log.d(TAG, "TTS引擎初始化成功（系统默认），默认引擎: " + engineName);
                
                // 列出所有可用引擎
                logAvailableEngines();
                
                // 根据当前语言设置TTS语言
                setLanguage();
                isInitialized = true;
                initRetryCount = 0; // 重置计数器
                Log.d(TAG, "TTS初始化成功，已准备就绪，isInitialized=" + isInitialized);
                
                // 检查音频设置
                checkAudioSettings();
            } else {
                Log.e(TAG, "尝试1失败，状态码: " + status + " (ERROR=" + TextToSpeech.ERROR + ")");
                isInitialized = false;
                
                // 检查是否是权限问题（小米MIUI可能阻止访问TTS）
                if (status == TextToSpeech.ERROR) {
                    Log.e(TAG, "TTS初始化失败 - 可能是MIUI应用过滤器阻止了访问Google TTS");
                    Log.e(TAG, "建议：1) 在MIUI设置中允许应用访问Google TTS 2) 或使用其他TTS引擎");
                }
                
                // 如果系统默认引擎失败，先尝试小米TTS，再尝试Google TTS
                if (initRetryCount < MAX_INIT_RETRIES) {
                    // 优先尝试小米小爱语音TTS（MIUI系统自带，不会被阻止）
                    Log.d(TAG, "尝试使用小米小爱语音TTS引擎");
                    tryInitWithEngine("com.xiaomi.mibrain.speech");
                } else {
                    Log.e(TAG, "已达到最大重试次数，TTS初始化失败");
                    // 尝试列出所有可用引擎，看看是否有其他选择
                    if (tts != null) {
                        logAvailableEngines();
                    }
                }
            }
        });
        
        // 添加超时检查：如果5秒后还没有初始化完成，尝试其他引擎
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (!isInitialized && tts != null) {
                Log.w(TAG, "TTS初始化超时，尝试使用小米TTS引擎");
                if (initRetryCount < MAX_INIT_RETRIES) {
                    tryInitWithEngine("com.xiaomi.mibrain.speech");
                }
            }
        }, 5000);
    } catch (Exception e) {
            Log.e(TAG, "TTS初始化异常: " + e.getMessage(), e);
            isInitialized = false;
            // 如果初始化失败，尝试使用小米TTS引擎
            if (initRetryCount < MAX_INIT_RETRIES) {
                tryInitWithEngine("com.xiaomi.mibrain.speech");
            }
        }
        
        // 添加超时检查：如果5秒后还没有初始化完成，尝试其他引擎
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (!isInitialized && tts != null) {
                Log.w(TAG, "TTS初始化超时，尝试使用小米TTS引擎");
                if (initRetryCount < MAX_INIT_RETRIES) {
                    tryInitWithEngine("com.xiaomi.mibrain.speech");
                }
            }
        }, 5000);
    }
    
    /**
     * 使用指定的TTS引擎重新初始化
     */
    private void tryInitWithEngine(String engineName) {
        initRetryCount++;
        Log.d(TAG, "尝试使用指定引擎初始化: " + engineName + " (重试次数: " + initRetryCount + "/" + MAX_INIT_RETRIES + ")");
        
        if (initRetryCount > MAX_INIT_RETRIES) {
            Log.e(TAG, "已达到最大重试次数，停止尝试");
            return;
        }
        
        // 先释放之前的TTS实例
        if (tts != null) {
            try {
                tts.shutdown();
            } catch (Exception e) {
                Log.w(TAG, "释放TTS实例时出错: " + e.getMessage());
            }
            tts = null;
        }
        
        // 使用指定引擎初始化
        tts = new TextToSpeech(context, status -> {
            if (status == TextToSpeech.SUCCESS) {
                String currentEngine = tts.getDefaultEngine();
                Log.d(TAG, "TTS引擎初始化成功（指定引擎），当前引擎: " + currentEngine);
                
                // 列出所有可用引擎
                logAvailableEngines();
                
                // 根据当前语言设置TTS语言
                setLanguage();
                isInitialized = true;
                initRetryCount = 0; // 重置计数器
                Log.d(TAG, "TTS初始化成功，已准备就绪，isInitialized=" + isInitialized);
                
                // 检查音频设置
                checkAudioSettings();
            } else {
                Log.e(TAG, "使用指定引擎初始化失败，状态码: " + status);
                isInitialized = false;
                
                // 尝试列出可用的TTS引擎
                if (tts != null && initRetryCount < MAX_INIT_RETRIES) {
                    List<TextToSpeech.EngineInfo> engines = tts.getEngines();
                    if (engines != null && !engines.isEmpty()) {
                        Log.d(TAG, "可用的TTS引擎列表:");
                        for (TextToSpeech.EngineInfo engine : engines) {
                            Log.d(TAG, "  - " + engine.name + " (" + engine.label + ")");
                        }
                        
                        // 按优先级尝试：1) 小米TTS 2) Google TTS 3) 其他引擎
                        String nextEngine = null;
                        for (TextToSpeech.EngineInfo engine : engines) {
                            if (!engine.name.equals(engineName)) {
                                if (engine.name.equals("com.xiaomi.mibrain.speech")) {
                                    nextEngine = engine.name;
                                    Log.d(TAG, "找到小米TTS引擎，优先尝试");
                                    break;
                                } else if (engine.name.equals("com.google.android.tts") && nextEngine == null) {
                                    nextEngine = engine.name;
                                } else if (nextEngine == null) {
                                    nextEngine = engine.name;
                                }
                            }
                        }
                        
                        if (nextEngine != null) {
                            Log.d(TAG, "尝试使用引擎: " + nextEngine);
                            tryInitWithEngine(nextEngine);
                        } else {
                            Log.w(TAG, "没有其他可用的TTS引擎可以尝试");
                            Log.e(TAG, "TTS功能无法使用 - 请检查MIUI权限设置");
                            // 所有引擎都失败，尝试打开TTS设置页面
                            openTtsSettings();
                        }
                    } else {
                        Log.w(TAG, "未找到可用的TTS引擎，请检查系统设置");
                        openTtsSettings();
                    }
                } else if (initRetryCount >= MAX_INIT_RETRIES) {
                    Log.e(TAG, "已达到最大重试次数，TTS初始化失败");
                    Log.e(TAG, "最终错误：无法初始化TTS引擎，可能是MIUI权限限制");
                    // 尝试打开TTS设置页面
                    openTtsSettings();
                }
            }
        }, engineName);
    }

    /**
     * 检查音频设置
     */
    private void checkAudioSettings() {
        AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audioManager != null) {
            int musicVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
            int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            int ringerMode = audioManager.getRingerMode();
            
            Log.d(TAG, "音频检查 - 媒体音量: " + musicVolume + "/" + maxVolume + 
                  ", 铃声模式: " + (ringerMode == AudioManager.RINGER_MODE_SILENT ? "静音" : 
                                   ringerMode == AudioManager.RINGER_MODE_VIBRATE ? "震动" : "正常"));
            
            if (musicVolume == 0) {
                Log.w(TAG, "警告：媒体音量为0，TTS可能无法听到声音，请调高媒体音量");
            }
            if (ringerMode == AudioManager.RINGER_MODE_SILENT) {
                Log.w(TAG, "警告：设备处于静音模式，TTS可能无法听到声音");
            }
        }
    }
    
    /**
     * 根据当前应用语言设置TTS语言
     */
    private void setLanguage() {
        if (tts == null) {
            Log.e(TAG, "setLanguage: TTS对象为null");
            return;
        }

        String currentLang = LayoutResourceManager.getCurrentLanguage(context);
        Locale locale = Locale.SIMPLIFIED_CHINESE; // 默认中文
        Log.d(TAG, "setLanguage: 当前应用语言=" + currentLang + ", 设置TTS语言为=" + locale);

        if (currentLang != null) {
            switch (currentLang) {
                case "维吾尔语":
                    // 维吾尔语可能不支持，使用中文
                    locale = Locale.SIMPLIFIED_CHINESE;
                    break;
                case "哈萨克语":
                    // 哈萨克语可能不支持，使用中文
                    locale = Locale.SIMPLIFIED_CHINESE;
                    break;
                case "蒙古语":
                    // 蒙古语可能不支持，使用中文
                    locale = Locale.SIMPLIFIED_CHINESE;
                    break;
                case "柯尔克孜语":
                    // 柯尔克孜语可能不支持，使用中文
                    locale = Locale.SIMPLIFIED_CHINESE;
                    break;
                case "简体中文":
                default:
                    locale = Locale.SIMPLIFIED_CHINESE;
                    break;
            }
        }

        int result = tts.setLanguage(locale);
        Log.d(TAG, "setLanguage: setLanguage结果=" + result + 
              " (LANG_AVAILABLE=" + TextToSpeech.LANG_AVAILABLE + 
              ", LANG_COUNTRY_AVAILABLE=" + TextToSpeech.LANG_COUNTRY_AVAILABLE + 
              ", LANG_MISSING_DATA=" + TextToSpeech.LANG_MISSING_DATA + 
              ", LANG_NOT_SUPPORTED=" + TextToSpeech.LANG_NOT_SUPPORTED + ")");
        
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "TTS语言不支持: " + locale + "，尝试使用默认语言");
            int fallbackResult = tts.setLanguage(Locale.SIMPLIFIED_CHINESE);
            Log.d(TAG, "setLanguage: 回退到简体中文，结果=" + fallbackResult);
        }
        
        // 验证当前语言设置
        Locale currentLocale = tts.getLanguage();
        Log.d(TAG, "setLanguage: 当前TTS语言=" + (currentLocale != null ? currentLocale.toString() : "null"));
    }

    /**
     * 设置TTS语言（公共方法，用于试听等功能）
     * @param locale 要设置的语言Locale
     */
    public void setLanguage(Locale locale) {
        if (tts == null || !isInitialized) {
            Log.w(TAG, "setLanguage: TTS未初始化，无法设置语言");
            return;
        }
        
        if (locale == null) {
            locale = Locale.SIMPLIFIED_CHINESE;
        }
        
        int result = tts.setLanguage(locale);
        Log.d(TAG, "setLanguage: 设置语言=" + locale + ", 结果=" + result);
        
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(TAG, "TTS语言不支持: " + locale + "，回退到简体中文");
            tts.setLanguage(Locale.SIMPLIFIED_CHINESE);
        }
    }
    
    /**
     * 播报文本
     * @param text 要播报的文本
     */
    public void speak(String text) {
        speak(text, 0.35f); // 默认使用35%音量，避免声音太炸
    }
    
    /**
     * 播报文本（带音量控制和完成回调）
     * @param text 要播报的文本
     * @param volumeScale 音量比例（0.0-1.0），1.0为最大音量
     * @param onComplete 播报完成回调
     */
    public void speak(String text, float volumeScale, Runnable onComplete) {
        onSpeakCompleteCallback = onComplete;
        speak(text, volumeScale);
    }
    
    /**
     * 播报文本（带音量控制）
     * @param text 要播报的文本
     * @param volumeScale 音量比例（0.0-1.0），1.0为最大音量
     */
    public void speak(String text, float volumeScale) {
        if (text == null || text.isEmpty()) {
            Log.w(TAG, "TTS播报：文本为空，跳过播报");
            return;
        }

        Log.d(TAG, "TTS播报请求: " + text + ", 初始化状态: " + isInitialized);

        if (!isInitialized || tts == null) {
            Log.w(TAG, "TTS未初始化，无法播报: " + text);
            // 如果未初始化，尝试重新初始化
            if (tts == null) {
                initTts();
            }
            return;
        }

        // 停止之前的播报
        stop();

        // 设置播报参数
        tts.setSpeechRate(0.95f); // 稍微慢一点的语速，更清晰
        tts.setPitch(0.9f); // 稍微低一点的音调，更柔和，不会太炸

        // 检查音频设置并请求音频焦点
        AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        android.os.Bundle params = new android.os.Bundle();
        
        // 使用唯一的utteranceId来标识这次播报
        String utteranceId = "tts_" + System.currentTimeMillis();
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId);
        
        // 设置音频流类型为通知流（音量更合适，不会太炸）
        params.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_NOTIFICATION);
        
        // 设置音量比例（降低音量，避免声音太炸）
        // volumeScale范围：0.0-1.0，默认0.35（35%音量）
        if (volumeScale < 0.0f) volumeScale = 0.0f;
        if (volumeScale > 1.0f) volumeScale = 1.0f;
        // 进一步降低音量，使用更小的音量值
        float adjustedVolume = volumeScale * 0.7f; // 再降低30%，让声音更柔和
        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, adjustedVolume);
        
        // 设置播报完成监听器（必须在speak之前设置）
        tts.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {
                Log.d(TAG, "TTS播报开始: " + utteranceId);
            }
            
            @Override
            public void onDone(String utteranceId) {
                Log.d(TAG, "TTS播报完成: " + utteranceId);
                // 在主线程执行回调
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    if (onSpeakCompleteCallback != null) {
                        Runnable callback = onSpeakCompleteCallback;
                        onSpeakCompleteCallback = null; // 清除回调，避免重复调用
                        callback.run();
                    }
                });
            }
            
            @Override
            public void onError(String utteranceId) {
                Log.e(TAG, "TTS播报错误: " + utteranceId);
                // 即使出错也执行回调，避免卡住
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    if (onSpeakCompleteCallback != null) {
                        Runnable callback = onSpeakCompleteCallback;
                        onSpeakCompleteCallback = null;
                        callback.run();
                    }
                });
            }
        });
        
        // 检查音频设置
        if (audioManager != null) {
            int notificationVolume = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION);
            int maxNotificationVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION);
            
            Log.d(TAG, "当前通知音量: " + notificationVolume + "/" + maxNotificationVolume + 
                  ", TTS音量比例: " + volumeScale + " (" + (int)(volumeScale * 100) + "%)" +
                  ", 调整后音量: " + adjustedVolume + " (" + (int)(adjustedVolume * 100) + "%)");
            
            // 请求音频焦点（某些设备需要这个才能播放声音）
            int focusResult = audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_NOTIFICATION,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            );
            Log.d(TAG, "请求音频焦点结果: " + focusResult + " (AUDIOFOCUS_REQUEST_GRANTED=" + AudioManager.AUDIOFOCUS_REQUEST_GRANTED + ")");
        }
        
        if (audioManager != null) {
            int musicVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC);
            int maxMusicVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            int notificationVolume = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION);
            int maxNotificationVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION);
            int systemVolume = audioManager.getStreamVolume(AudioManager.STREAM_SYSTEM);
            int maxSystemVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_SYSTEM);
            
            Log.d(TAG, "音频音量检查 - 媒体: " + musicVolume + "/" + maxMusicVolume + 
                  ", 通知: " + notificationVolume + "/" + maxNotificationVolume +
                  ", 系统: " + systemVolume + "/" + maxSystemVolume);
        }

        // 使用通知流播报（音量更合适，不会太炸）
        Log.d(TAG, "speak: 使用STREAM_NOTIFICATION音频流，文本长度=" + text.length() + ", utteranceId=" + utteranceId);
        
        int result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId);
        
        // 如果失败，尝试不使用参数（系统默认）
        if (result == TextToSpeech.ERROR) {
            Log.w(TAG, "speak: 尝试1失败，尝试不使用音频流参数（系统默认）");
            result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
        }
        
        // 如果还是失败，尝试使用STREAM_MUSIC（但音量可能较大）
        if (result == TextToSpeech.ERROR) {
            Log.w(TAG, "speak: 尝试2失败，尝试使用STREAM_MUSIC");
            params = new android.os.Bundle();
            params.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC);
            result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, null);
        }
        
        // 将result保存为final变量，供lambda表达式使用
        final int finalResult = result;
        
        Log.d(TAG, "speak: tts.speak()返回结果=" + finalResult + 
              " (SUCCESS=" + TextToSpeech.SUCCESS + ", ERROR=" + TextToSpeech.ERROR + ")");
        
        if (finalResult == TextToSpeech.ERROR) {
            Log.e(TAG, "TTS播报失败，错误码: " + finalResult + ", 文本: " + text);
        } else {
            Log.d(TAG, "TTS播报请求成功: " + text);
            // 检查TTS是否真的在播放
            boolean isSpeaking = tts.isSpeaking();
            Log.d(TAG, "speak: 调用后isSpeaking()=" + isSpeaking);
            
            // 多次检查播放状态，确认是否真的在播放
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                boolean stillSpeaking = tts != null && tts.isSpeaking();
                Log.d(TAG, "speak: 500ms后isSpeaking()=" + stillSpeaking);
                if (!stillSpeaking && finalResult != TextToSpeech.ERROR) {
                    Log.w(TAG, "speak: 警告 - TTS请求成功但500ms后已停止播放，可能没有声音输出");
                }
            }, 500);
            
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                boolean stillSpeaking = tts != null && tts.isSpeaking();
                Log.d(TAG, "speak: 2000ms后isSpeaking()=" + stillSpeaking);
                if (stillSpeaking) {
                    Log.d(TAG, "speak: TTS仍在播放中，说明播放正常");
                } else {
                    Log.w(TAG, "speak: TTS已停止播放");
                    // 检查是否是Google TTS且缺少Google Play Store的问题
                    String currentEngine = tts != null ? tts.getDefaultEngine() : null;
                    if (currentEngine != null && currentEngine.contains("google") && currentEngine.contains("tts")) {
                        Log.e(TAG, "speak: 警告 - Google TTS可能需要Google Play Store才能正常工作");
                        Log.e(TAG, "speak: 建议：1) 安装Google Play Store 2) 或使用其他TTS引擎");
                    }
                }
            }, 2000);
        }
    }

    /**
     * 停止播报
     */
    public void stop() {
        if (tts != null && tts.isSpeaking()) {
            tts.stop();
        }
    }

    /**
     * 检查TTS是否正在播报
     */
    public boolean isSpeaking() {
        return tts != null && tts.isSpeaking();
    }

    /**
     * 更新语言设置（当用户切换语言时调用）
     */
    public void updateLanguage() {
        if (tts != null && isInitialized) {
            setLanguage();
        }
    }

    /**
     * 获取当前使用的TTS引擎名称
     */
    public String getCurrentEngine() {
        if (tts != null) {
            return tts.getDefaultEngine();
        }
        return null;
    }
    
    /**
     * 获取所有可用的TTS引擎列表
     */
    public void logAvailableEngines() {
        if (tts != null) {
            List<TextToSpeech.EngineInfo> engines = tts.getEngines();
            if (engines != null && !engines.isEmpty()) {
                Log.d(TAG, "可用的TTS引擎列表:");
                for (TextToSpeech.EngineInfo engine : engines) {
                    Log.d(TAG, "  - " + engine.name + " (" + engine.label + ")");
                }
            } else {
                Log.w(TAG, "未找到可用的TTS引擎");
            }
        }
    }

    /**
     * 释放资源
     */
    public void release() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
            isInitialized = false;
        }
    }
    
    /**
     * 打开TTS设置页面，引导用户配置TTS权限
     */
    private void openTtsSettings() {
        try {
            Intent intent = new Intent();
            intent.setAction("com.android.settings.TTS_SETTINGS");
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            Log.d(TAG, "已打开TTS设置页面");
        } catch (Exception e) {
            Log.e(TAG, "无法打开TTS设置页面: " + e.getMessage());
            // 如果无法打开TTS设置，尝试打开系统设置
            try {
                Intent intent = new Intent(android.provider.Settings.ACTION_SETTINGS);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                Log.d(TAG, "已打开系统设置页面");
            } catch (Exception e2) {
                Log.e(TAG, "无法打开系统设置页面: " + e2.getMessage());
            }
        }
    }
    
    /**
     * 检查TTS是否已初始化
     */
    public boolean isInitialized() {
        return isInitialized;
    }
}
