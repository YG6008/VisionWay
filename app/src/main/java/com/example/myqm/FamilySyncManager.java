package com.example.myqm;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 家庭端协同管理器
 * 实现位置共享、远程协助等功能
 */
public class FamilySyncManager {
    private static final String TAG = "FamilySyncManager";
    private static final String PREFS_NAME = "family_sync_prefs";
    private static final String KEY_FAMILY_MEMBERS = "family_members";
    private static final String KEY_LOCATION_SHARING_ENABLED = "location_sharing_enabled";
    private static final String KEY_REMOTE_ASSISTANCE_ENABLED = "remote_assistance_enabled";
    
    private static FamilySyncManager instance;
    private final Context context;
    
    private FamilySyncManager(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static synchronized FamilySyncManager getInstance(Context context) {
        if (instance == null) {
            instance = new FamilySyncManager(context);
        }
        return instance;
    }
    
    /**
     * 家庭成员信息类
     */
    public static class FamilyMember {
        public String id;
        public String name;
        public String phone;
        public String relationship; // 关系：父亲、母亲、子女等
        public boolean isOnline;
        public Location lastLocation;
        public long lastUpdateTime;
        
        public FamilyMember(String id, String name, String phone, String relationship) {
            this.id = id;
            this.name = name;
            this.phone = phone;
            this.relationship = relationship;
            this.isOnline = false;
            this.lastUpdateTime = 0;
        }
    }
    
    /**
     * 添加家庭成员
     */
    public boolean addFamilyMember(String name, String phone, String relationship) {
        try {
            // 参数验证
            if (name == null || name.trim().isEmpty()) {
                Log.e(TAG, "添加家庭成员失败: 姓名为空");
                return false;
            }
            if (phone == null || phone.trim().isEmpty()) {
                Log.e(TAG, "添加家庭成员失败: 手机号为空");
                return false;
            }
            if (context == null) {
                Log.e(TAG, "添加家庭成员失败: Context为null");
                return false;
            }
            
            name = name.trim();
            phone = phone.trim();
            relationship = relationship != null ? relationship.trim() : "其他";
            
            Set<String> members = getFamilyMemberIds();
            if (members == null) {
                members = new HashSet<>();
            }
            
            // 检查手机号是否已存在（直接比较手机号，而不是memberId）
            // 因为memberId使用hashCode可能产生冲突
            List<FamilyMember> existingMembers = getFamilyMembers();
            for (FamilyMember existingMember : existingMembers) {
                if (existingMember != null && existingMember.phone != null && existingMember.phone.equals(phone)) {
                    Log.w(TAG, "家庭成员已存在: " + name + ", 手机号: " + phone);
                    return false;
                }
            }
            
            String memberId = generateMemberId(phone);
            if (memberId == null || memberId.isEmpty()) {
                Log.e(TAG, "添加家庭成员失败: 生成memberId失败");
                return false;
            }
            
            // 双重检查：也检查memberId是否已存在
            if (members.contains(memberId)) {
                Log.w(TAG, "家庭成员ID已存在: " + memberId);
                return false;
            }
            
            // 修复：创建新的Set对象，避免SharedPreferences.putStringSet()的bug
            Set<String> newMembers = new HashSet<>(members);
            newMembers.add(memberId);
            saveFamilyMemberIds(newMembers);
            
            // 保存成员详细信息
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs == null) {
                Log.e(TAG, "添加家庭成员失败: SharedPreferences为null");
                return false;
            }
            
            SharedPreferences.Editor editor = prefs.edit();
            if (editor == null) {
                Log.e(TAG, "添加家庭成员失败: Editor为null");
                return false;
            }
            
            editor.putString("member_" + memberId + "_name", name)
                  .putString("member_" + memberId + "_phone", phone)
                  .putString("member_" + memberId + "_relationship", relationship)
                  .apply();
            
            Log.d(TAG, "添加家庭成员成功: " + name + ", 手机号: " + phone);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "添加家庭成员异常: " + e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * 移除家庭成员
     */
    public void removeFamilyMember(String memberId) {
        try {
            if (memberId == null || memberId.isEmpty()) {
                Log.e(TAG, "removeFamilyMember: memberId为空");
                return;
            }
            if (context == null) {
                Log.e(TAG, "removeFamilyMember: Context为null");
                return;
            }
            
            Set<String> members = getFamilyMemberIds();
            if (members == null) {
                members = new HashSet<>();
            }
            
            // 修复：创建新的Set对象，避免SharedPreferences.putStringSet()的bug
            Set<String> newMembers = new HashSet<>(members);
            newMembers.remove(memberId);
            saveFamilyMemberIds(newMembers);
            
            // 清除成员详细信息
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs != null) {
                SharedPreferences.Editor editor = prefs.edit();
                if (editor != null) {
                    editor.remove("member_" + memberId + "_name")
                          .remove("member_" + memberId + "_phone")
                          .remove("member_" + memberId + "_relationship")
                          .apply();
                }
            }
            
            Log.d(TAG, "移除家庭成员: " + memberId);
        } catch (Exception e) {
            Log.e(TAG, "removeFamilyMember异常: " + e.getMessage(), e);
        }
    }
    
    /**
     * 获取所有家庭成员
     */
    public List<FamilyMember> getFamilyMembers() {
        List<FamilyMember> members = new ArrayList<>();
        try {
            if (context == null) {
                Log.e(TAG, "getFamilyMembers: Context为null");
                return members;
            }
            Set<String> memberIds = getFamilyMemberIds();
            if (memberIds == null) {
                Log.w(TAG, "getFamilyMembers: memberIds为null");
                return members;
            }
        
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs == null) {
                Log.e(TAG, "getFamilyMembers: SharedPreferences为null");
                return members;
            }
            
            for (String memberId : memberIds) {
                try {
                    if (memberId == null || memberId.isEmpty()) {
                        Log.w(TAG, "getFamilyMembers: memberId为空，跳过");
                        continue;
                    }
                    Log.d(TAG, "getFamilyMembers: 处理memberId: " + memberId);
                    String name = prefs.getString("member_" + memberId + "_name", null);
                    String phone = prefs.getString("member_" + memberId + "_phone", null);
                    String relationship = prefs.getString("member_" + memberId + "_relationship", "其他");
                    
                    Log.d(TAG, "getFamilyMembers: memberId=" + memberId + ", name=" + name + ", phone=" + phone + ", relationship=" + relationship);
                    
                    if (name != null && phone != null && !name.isEmpty() && !phone.isEmpty()) {
                        FamilyMember member = new FamilyMember(memberId, name, phone, relationship);
                        members.add(member);
                        Log.d(TAG, "getFamilyMembers: 成功添加成员 - " + name);
                    } else {
                        Log.w(TAG, "getFamilyMembers: 成员数据不完整，跳过 - name=" + name + ", phone=" + phone);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "获取成员信息异常 (memberId: " + memberId + "): " + e.getMessage(), e);
                }
            }
            
            Log.d(TAG, "getFamilyMembers: 最终返回 " + members.size() + " 个成员");
        } catch (Exception e) {
            Log.e(TAG, "getFamilyMembers异常: " + e.getMessage(), e);
        }
        
        return members;
    }
    
    /**
     * 启用/禁用位置共享
     */
    public void setLocationSharingEnabled(boolean enabled) {
        try {
            if (context == null) {
                Log.e(TAG, "setLocationSharingEnabled: Context为null");
                return;
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs == null) {
                Log.e(TAG, "setLocationSharingEnabled: SharedPreferences为null");
                return;
            }
            SharedPreferences.Editor editor = prefs.edit();
            if (editor != null) {
                editor.putBoolean(KEY_LOCATION_SHARING_ENABLED, enabled).apply();
                Log.d(TAG, "位置共享: " + (enabled ? "启用" : "禁用"));
            }
        } catch (Exception e) {
            Log.e(TAG, "setLocationSharingEnabled异常: " + e.getMessage(), e);
        }
    }
    
    /**
     * 检查位置共享是否启用
     */
    public boolean isLocationSharingEnabled() {
        try {
            if (context == null) {
                Log.e(TAG, "isLocationSharingEnabled: Context为null");
                return false;
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs == null) {
                Log.e(TAG, "isLocationSharingEnabled: SharedPreferences为null");
                return false;
            }
            return prefs.getBoolean(KEY_LOCATION_SHARING_ENABLED, false);
        } catch (Exception e) {
            Log.e(TAG, "isLocationSharingEnabled异常: " + e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * 启用/禁用远程协助
     */
    public void setRemoteAssistanceEnabled(boolean enabled) {
        try {
            if (context == null) {
                Log.e(TAG, "setRemoteAssistanceEnabled: Context为null");
                return;
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs == null) {
                Log.e(TAG, "setRemoteAssistanceEnabled: SharedPreferences为null");
                return;
            }
            SharedPreferences.Editor editor = prefs.edit();
            if (editor != null) {
                editor.putBoolean(KEY_REMOTE_ASSISTANCE_ENABLED, enabled).apply();
                Log.d(TAG, "远程协助: " + (enabled ? "启用" : "禁用"));
            }
        } catch (Exception e) {
            Log.e(TAG, "setRemoteAssistanceEnabled异常: " + e.getMessage(), e);
        }
    }
    
    /**
     * 检查远程协助是否启用
     */
    public boolean isRemoteAssistanceEnabled() {
        try {
            if (context == null) {
                Log.e(TAG, "isRemoteAssistanceEnabled: Context为null");
                return false;
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs == null) {
                Log.e(TAG, "isRemoteAssistanceEnabled: SharedPreferences为null");
                return false;
            }
            return prefs.getBoolean(KEY_REMOTE_ASSISTANCE_ENABLED, false);
        } catch (Exception e) {
            Log.e(TAG, "isRemoteAssistanceEnabled异常: " + e.getMessage(), e);
            return false;
        }
    }
    
    /**
     * 发送位置信息给家庭成员（模拟）
     */
    public void shareLocationToFamily(Location location) {
        if (!isLocationSharingEnabled()) {
            return;
        }
        
        // 这里应该调用后端API发送位置信息
        Log.d(TAG, "向家庭成员共享位置: " + location.getLatitude() + ", " + location.getLongitude());
    }
    
    /**
     * 请求远程协助
     */
    public void requestRemoteAssistance(String message) {
        if (!isRemoteAssistanceEnabled()) {
            return;
        }
        
        // 这里应该调用后端API发送协助请求
        Log.d(TAG, "请求远程协助: " + message);
    }
    
    /**
     * 获取家庭成员ID列表
     */
    private Set<String> getFamilyMemberIds() {
        try {
            if (context == null) {
                Log.e(TAG, "getFamilyMemberIds: Context为null");
                return new HashSet<>();
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs == null) {
                Log.e(TAG, "getFamilyMemberIds: SharedPreferences为null");
                return new HashSet<>();
            }
            Set<String> result = prefs.getStringSet(KEY_FAMILY_MEMBERS, null);
            // 修复：如果返回null，创建新的HashSet；如果返回Set，创建新的副本避免bug
            if (result == null) {
                return new HashSet<>();
            }
            return new HashSet<>(result);
        } catch (Exception e) {
            Log.e(TAG, "getFamilyMemberIds异常: " + e.getMessage(), e);
            return new HashSet<>();
        }
    }
    
    /**
     * 保存家庭成员ID列表
     * 修复：确保传入的是新的Set对象，避免SharedPreferences.putStringSet()的bug
     */
    private void saveFamilyMemberIds(Set<String> memberIds) {
        try {
            if (context == null) {
                Log.e(TAG, "saveFamilyMemberIds: Context为null");
                return;
            }
            if (memberIds == null) {
                Log.e(TAG, "saveFamilyMemberIds: memberIds为null");
                return;
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs == null) {
                Log.e(TAG, "saveFamilyMemberIds: SharedPreferences为null");
                return;
            }
            // 创建新的HashSet，确保SharedPreferences能正确保存
            Set<String> newSet = new HashSet<>(memberIds);
            SharedPreferences.Editor editor = prefs.edit();
            if (editor == null) {
                Log.e(TAG, "saveFamilyMemberIds: Editor为null");
                return;
            }
            editor.putStringSet(KEY_FAMILY_MEMBERS, newSet).commit(); // 使用commit确保立即保存
        } catch (Exception e) {
            Log.e(TAG, "saveFamilyMemberIds异常: " + e.getMessage(), e);
        }
    }
    
    /**
     * 生成成员ID
     * 使用手机号作为唯一标识，避免hashCode冲突
     */
    private String generateMemberId(String phone) {
        if (phone == null || phone.isEmpty()) {
            return null;
        }
        // 直接使用手机号作为ID的一部分，确保唯一性
        // 使用MD5或SHA1会更安全，但为了简单起见，我们直接使用手机号
        // 添加前缀避免与其他key冲突
        return "member_" + phone;
    }
}
