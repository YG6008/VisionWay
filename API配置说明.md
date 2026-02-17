# API配置说明

## 概述
所有功能现在都使用真实的API调用，不再使用模拟数据。

## API服务器配置

### 1. 后端API服务器地址
在 `ApiClient.java` 中修改 `BASE_URL`：
```java
private static final String BASE_URL = "https://api.shitu.app/v1"; // 请替换为您的实际后端服务器地址
```

### 2. 高德地图API配置
在 `AmapApiHelper.java` 中已配置高德地图API Key：
```java
private static final String AMAP_API_KEY = "84a3fff0f23877094118d6db9c5da8d1";
```

## 真实功能说明

### 1. 用户账户系统 ✅
- **登录**: 调用 `/auth/login` API
- **注册**: 调用 `/auth/register` API  
- **登出**: 调用 `/auth/logout` API
- **Token管理**: 自动保存和使用认证token

### 2. 服务人员匹配 ✅
- **搜索服务人员**: 调用 `/service-providers/search` API
- 使用真实的后端数据库查询附近的服务人员

### 3. 公共交通无障碍信息 ✅
- **公交站点**: 使用高德地图API搜索真实公交站点
- **无障碍信息**: 调用后端API获取详细的无障碍设施信息
- **地铁站**: 使用高德地图API搜索真实地铁站

### 4. 无障碍设施查询 ✅
- **POI搜索**: 使用高德地图API搜索真实POI
- **设施详情**: 调用后端API获取无障碍设施详细信息

### 5. 收藏地点管理 ✅
- 使用本地SharedPreferences存储（真实存储）
- 可以集成后端API实现云端同步

### 6. 历史路线记录 ✅
- 使用本地SharedPreferences存储（真实存储）
- 可以集成后端API实现云端同步

### 7. 语音包管理 ✅
- 使用本地存储管理（真实存储）
- 可以集成后端API实现语音包下载

### 8. 家庭协同功能 ✅
- 使用本地存储管理（真实存储）
- 需要后端API实现实时位置共享

## 后端API接口规范

### 认证接口

#### POST /auth/login
**请求体:**
```json
{
  "username": "用户名",
  "password": "密码"
}
```

**响应:**
```json
{
  "token": "认证token",
  "userId": "用户ID",
  "username": "用户名",
  "phone": "手机号",
  "email": "邮箱",
  "vipLevel": 0,
  "vipExpiry": 0
}
```

#### POST /auth/register
**请求体:**
```json
{
  "username": "用户名",
  "password": "密码",
  "phone": "手机号",
  "email": "邮箱（可选）"
}
```

**响应:** 同登录接口

#### POST /auth/logout
**请求头:** `Authorization: Bearer {token}`

**响应:**
```json
{
  "success": true
}
```

### 服务人员接口

#### POST /service-providers/search
**请求头:** `Authorization: Bearer {token}`

**请求体:**
```json
{
  "latitude": 39.9042,
  "longitude": 116.4074,
  "serviceType": "导航助手（可选）"
}
```

**响应:**
```json
{
  "providers": [
    {
      "id": "provider_id",
      "name": "张师傅",
      "phone": "13800138001",
      "serviceType": "导航助手",
      "pricePerHour": 50.0,
      "rating": 4.5,
      "completedOrders": 100,
      "isAvailable": true,
      "distance": 500,
      "location": "北京市朝阳区"
    }
  ]
}
```

### 公共交通接口

#### GET /public-transport/bus-stop/{stopId}/accessibility
**请求头:** `Authorization: Bearer {token}`

**响应:**
```json
{
  "hasElevator": true,
  "hasRamp": true,
  "hasAudioAnnouncement": true,
  "hasBrailleSign": true,
  "accessibilityLevel": "excellent"
}
```

### 无障碍设施接口

#### GET /accessibility-facilities/{facilityId}
**请求头:** `Authorization: Bearer {token}`

**响应:**
```json
{
  "isAccessible": true,
  "description": "设施描述"
}
```

## 使用说明

1. **配置后端服务器地址**: 修改 `ApiClient.java` 中的 `BASE_URL`
2. **配置高德地图API Key**: 如需更换，修改 `AmapApiHelper.java` 中的 `AMAP_API_KEY`
3. **实现后端API**: 根据上述接口规范实现后端服务
4. **测试功能**: 所有功能现在都会调用真实API，确保后端服务正常运行

## 注意事项

1. **网络权限**: 确保 `AndroidManifest.xml` 中已添加 `INTERNET` 权限（已添加）
2. **HTTPS**: 建议使用HTTPS协议保证数据安全
3. **错误处理**: API调用失败时会显示错误信息，不会崩溃
4. **异步调用**: 所有API调用都是异步的，不会阻塞UI线程
5. **Token管理**: 登录后自动保存token，后续请求自动携带

## 开发建议

1. **本地测试**: 可以使用本地服务器进行测试，修改 `BASE_URL` 为 `http://192.168.x.x:8080/v1`
2. **Mock服务器**: 可以使用Postman Mock Server或JSON Server进行接口测试
3. **错误日志**: 查看Logcat中的 `ApiClient` 标签查看详细错误信息
