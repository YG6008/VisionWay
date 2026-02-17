package com.example.myqm;

import android.content.Context;
import android.content.Intent;
import android.speech.RecognizerIntent;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Locale;

/**
 * 语音输入助手
 * 提供语音搜索目的地等功能
 */
public class VoiceInputHelper {
    private static final String TAG = "VoiceInputHelper";
    private static final int REQUEST_CODE_SPEECH_INPUT = 1000;
    
    private static VoiceInputHelper instance;
    private final Context context;
    
    private VoiceInputHelper(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static synchronized VoiceInputHelper getInstance(Context context) {
        if (instance == null) {
            instance = new VoiceInputHelper(context);
        }
        return instance;
    }
    
    /**
     * 语音识别结果回调接口
     */
    public interface VoiceRecognitionCallback {
        void onResult(String recognizedText);
        void onError(String error);
    }
    
    /**
     * 启动语音输入
     */
    public void startVoiceInput(AppCompatActivity activity, VoiceRecognitionCallback callback) {
        // 检查是否支持语音识别
        if (!isSpeechRecognitionAvailable(activity)) {
            if (callback != null) {
                callback.onError("设备不支持语音识别");
            }
            return;
        }
        
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        
        // 根据当前应用语言设置识别语言
        String currentLang = LayoutResourceManager.getCurrentLanguage(context);
        Locale locale = getLocaleForLanguage(currentLang);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toString());
        
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "请说出您的目的地");
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        
        try {
            // 使用ActivityResultLauncher启动语音识别
            // 注意：这需要在Activity中注册ActivityResultLauncher
            activity.startActivityForResult(intent, REQUEST_CODE_SPEECH_INPUT);
            Log.d(TAG, "启动语音输入");
        } catch (Exception e) {
            Log.e(TAG, "启动语音输入失败", e);
            if (callback != null) {
                callback.onError("启动语音输入失败: " + e.getMessage());
            }
        }
    }
    
    /**
     * 处理语音识别结果
     */
    public void handleVoiceResult(int requestCode, int resultCode, Intent data, VoiceRecognitionCallback callback) {
        if (requestCode == REQUEST_CODE_SPEECH_INPUT && resultCode == AppCompatActivity.RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String recognizedText = results.get(0);
                Log.d(TAG, "语音识别结果: " + recognizedText);
                if (callback != null) {
                    callback.onResult(recognizedText);
                }
            } else {
                if (callback != null) {
                    callback.onError("未识别到语音");
                }
            }
        } else {
            if (callback != null) {
                callback.onError("语音识别取消或失败");
            }
        }
    }
    
    /**
     * 检查是否支持语音识别
     */
    private boolean isSpeechRecognitionAvailable(AppCompatActivity activity) {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        return intent.resolveActivity(activity.getPackageManager()) != null;
    }
    
    /**
     * 根据应用语言获取Locale
     */
    private Locale getLocaleForLanguage(String language) {
        switch (language) {
            case "维吾尔语":
                return new Locale("ug", "CN"); // 维吾尔语
            case "哈萨克语":
                return new Locale("kk", "CN"); // 哈萨克语
            case "蒙古语":
                return new Locale("mn", "CN"); // 蒙古语
            case "柯尔克孜语":
                return new Locale("ky", "CN"); // 柯尔克孜语
            case "简体中文":
            default:
                return Locale.SIMPLIFIED_CHINESE;
        }
    }
    
    /**
     * 创建语音输入ActivityResultLauncher
     * 注意：这需要在Activity的onCreate中调用
     */
    public ActivityResultLauncher<Intent> createVoiceInputLauncher(AppCompatActivity activity, VoiceRecognitionCallback callback) {
        return activity.registerForActivityResult(
            new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == AppCompatActivity.RESULT_OK && result.getData() != null) {
                    handleVoiceResult(REQUEST_CODE_SPEECH_INPUT, result.getResultCode(), result.getData(), callback);
                } else {
                    if (callback != null) {
                        callback.onError("语音识别取消");
                    }
                }
            }
        );
    }
}
