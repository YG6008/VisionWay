package com.example.myqm;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 个性化语音包管理器
 * 管理语音包的下载、安装、切换等功能
 */
public class VoicePackManager {
    private static final String TAG = "VoicePackManager";
    private static final String PREFS_NAME = "voice_pack_prefs";
    private static final String KEY_CURRENT_VOICE_PACK = "current_voice_pack";
    private static final String KEY_INSTALLED_PACKS = "installed_packs";
    
    private static VoicePackManager instance;
    private final Context context;
    
    private VoicePackManager(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static synchronized VoicePackManager getInstance(Context context) {
        if (instance == null) {
            instance = new VoicePackManager(context);
        }
        return instance;
    }
    
    /**
     * 语音包信息类
     */
    public static class VoicePack {
        public String id;
        public String name;
        public String description;
        public String language; // 支持的语言
        public int price; // 价格（分）
        public boolean isFree;
        public boolean isInstalled;
        public String downloadUrl;
        public String iconUrl;
        
        public VoicePack(String id, String name, String description, String language, int price, boolean isFree) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.language = language;
            this.price = price;
            this.isFree = isFree;
            this.isInstalled = false;
        }
    }
    
    /**
     * 获取所有可用的语音包列表
     */
    public List<VoicePack> getAvailableVoicePacks() {
        List<VoicePack> packs = new ArrayList<>();
        
        // 默认语音包（免费）
        packs.add(new VoicePack("default", "默认语音", "系统默认语音包", "简体中文", 0, true));
        
        // 维吾尔语语音包（付费）
        packs.add(new VoicePack("uyghur_male", "维吾尔语男声", "专业的维吾尔语男声语音包", "维吾尔语", 990, false));
        packs.add(new VoicePack("uyghur_female", "维吾尔语女声", "专业的维吾尔语女声语音包", "维吾尔语", 990, false));
        
        // 哈萨克语语音包（付费）
        packs.add(new VoicePack("kazakh_male", "哈萨克语男声", "专业的哈萨克语男声语音包", "哈萨克语", 990, false));
        packs.add(new VoicePack("kazakh_female", "哈萨克语女声", "专业的哈萨克语女声语音包", "哈萨克语", 990, false));
        
        // 蒙古语语音包（付费）
        packs.add(new VoicePack("mongolian_male", "蒙古语男声", "专业的蒙古语男声语音包", "蒙古语", 990, false));
        packs.add(new VoicePack("mongolian_female", "蒙古语女声", "专业的蒙古语女声语音包", "蒙古语", 990, false));
        
        // 柯尔克孜语语音包（付费）
        packs.add(new VoicePack("kyrgyz_male", "柯尔克孜语男声", "专业的柯尔克孜语男声语音包", "柯尔克孜语", 990, false));
        packs.add(new VoicePack("kyrgyz_female", "柯尔克孜语女声", "专业的柯尔克孜语女声语音包", "柯尔克孜语", 990, false));
        
        // 检查已安装的语音包
        Set<String> installedPacks = getInstalledPacks();
        for (VoicePack pack : packs) {
            pack.isInstalled = installedPacks.contains(pack.id);
        }
        
        return packs;
    }
    
    /**
     * 获取当前使用的语音包ID
     */
    public String getCurrentVoicePack() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_CURRENT_VOICE_PACK, "default");
    }
    
    /**
     * 设置当前使用的语音包
     */
    public void setCurrentVoicePack(String packId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_CURRENT_VOICE_PACK, packId).apply();
        Log.d(TAG, "切换语音包: " + packId);
    }
    
    /**
     * 安装语音包（标记为已安装）
     */
    public void installVoicePack(String packId) {
        Set<String> installedPacks = getInstalledPacks();
        installedPacks.add(packId);
        saveInstalledPacks(installedPacks);
        Log.d(TAG, "安装语音包: " + packId);
    }
    
    /**
     * 卸载语音包
     */
    public void uninstallVoicePack(String packId) {
        Set<String> installedPacks = getInstalledPacks();
        installedPacks.remove(packId);
        saveInstalledPacks(installedPacks);
        
        // 如果卸载的是当前使用的语音包，切换回默认
        if (packId.equals(getCurrentVoicePack())) {
            setCurrentVoicePack("default");
        }
        Log.d(TAG, "卸载语音包: " + packId);
    }
    
    /**
     * 检查语音包是否已安装
     */
    public boolean isInstalled(String packId) {
        return getInstalledPacks().contains(packId);
    }
    
    /**
     * 获取已安装的语音包列表
     */
    private Set<String> getInstalledPacks() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getStringSet(KEY_INSTALLED_PACKS, new HashSet<>());
    }
    
    /**
     * 保存已安装的语音包列表
     */
    private void saveInstalledPacks(Set<String> packs) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putStringSet(KEY_INSTALLED_PACKS, packs).apply();
    }
    
    /**
     * 购买语音包（模拟购买流程）
     */
    public boolean purchaseVoicePack(String packId) {
        // 这里应该调用支付API
        // 目前模拟购买成功
        installVoicePack(packId);
        return true;
    }
}
