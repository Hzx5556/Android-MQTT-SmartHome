# Android-MQTT-SmartHome

基于 **Android + MQTT + ThingsBoard** 的智能家居 / 宿舍能耗监控与设备控制客户端。原生 App 使用 Java 实现，包含登录配置、后台 MQTT 常驻服务、实时环境/用电数据展示、设备远程控制与个人中心；仓库内另附一个 Flutter MQTT 连接/订阅/发布的最小演示原型。

> 说明：仓库为学习与实践记录，服务器地址、账号密码、设备 ID 等均已脱敏为 `YOUR_*` 占位符，运行时需按自己的 ThingsBoard / MQTT 环境填写。

---

## 功能概览

| 模块 | 对应代码 | 实现内容 |
| --- | --- | --- |
| **登录与服务器配置** | `LoginActivity` | 账号密码登录 MQTT；配置弹窗可动态修改服务器 IP、MQTT 端口、Client ID、ThingsBoard 账号密码；登录成功后订阅主题并跳转主界面 |
| **常驻 MQTT 服务** | `AndroidApplication`、`MqttService`、`MqttListener` | Application 启动时 `startService` + `bindService`；自定义 `Binder` 与异步连接回调队列解决绑定时序问题；Paho MQTT Android 客户端实现 TCP 连接、心跳保活、网络可用性检测、主题订阅（QoS 1）、消息发布与连接/消息回调 |
| **实时数据监测** | `DataDisplayFragment` | 解析 MQTT JSON 报文，展示温度、湿度、光照，以及照明 / 风机 / 宿舍用电三路的电压、电流、功率、累计电量（共 15 项指标），在 UI 线程刷新 TextView |
| **设备远程控制** | `DeviceControlFragment`、`OkHttpManager` | 通过 ThingsBoard REST API 获取 JWT（`POST /api/auth/login`），再调用单向 RPC（`POST /api/plugins/rpc/oneway/{deviceId}`，方法 `setValue`）控制 3 路灯光开关、4 路风扇按钮及批量开关；同时接收 MQTT 设备状态反馈同步开关 UI |
| **个人中心与会话管理** | `ProfileFragment` | 设备统计展示、设置/关于菜单占位、退出登录（停止 MQTT 服务并返回登录页） |
| **Flutter 演示原型** | `flutter_app/lib/main.dart` | 使用 `mqtt_client` 实现可配置 Host/Port/Topic 的连接、断开、订阅、发布与实时日志面板 |

---

## 技术栈

- **语言 / 平台**：Java 11、Android（compileSdk 36 / minSdk 24 / targetSdk 33）、Gradle Kotlin DSL + Version Catalog
- **UI**：AppCompat、Material Components、ConstraintLayout、`BottomNavigationView` + Fragment（`hide/show` 复用）
- **网络通信**：Eclipse Paho MQTT v3 + `paho.mqtt.android`（hannesa2）、OkHttp 4.11.0 + Logging Interceptor
- **数据格式**：`org.json` 解析遥测与控制报文
- **后端对接**：ThingsBoard（MQTT 遥测/属性订阅 + HTTP JWT 登录 + One-way RPC 设备控制）
- **跨端实验**：Flutter / Dart + `mqtt_client`

---

## 关键实现细节

1. **异步服务绑定与消息分发**
   `AndroidApplication` 维护 `ServiceConnectionCallback` 队列：服务尚未绑定时先缓存回调，绑定完成后统一派发；`MainActivity` 注册全局 MQTT 监听器，按当前显示的 Fragment tag 将 `(topic, msg)` 分发给对应页面，避免多个 Fragment 重复订阅。

2. **MQTT + HTTP RPC 双通道**
   遥测数据与设备状态走 MQTT 订阅（`v1/devices/me/attributes` 及 `/{project}/{clientId}/properties/write`），控制指令走 ThingsBoard HTTP 单向 RPC（携带 `X-Authorization: Bearer <JWT>`）。`OkHttpManager` 采用单例 + 异步 `enqueue` 回调，超时 30s，避免阻塞主线程。

3. **网络自检与失败回滚**
   下发控制前先用后台线程 `Socket.connect` 检测服务器 IP/端口可达性，不可达时弹出包含 WiFi 网段、AP 隔离、防火墙等排查建议的对话框；JWT 为空时自动重新登录获取；灯光开关控制失败时移除监听器、回滚 Switch 状态后再重新绑定，防止 UI 与实际设备状态不一致。

4. **兼容多种设备状态值**
   `DeviceControlFragment.get_device_json()` 遍历状态 JSON，兼容 `Boolean`、字符串 `"true"/"1"` 与数值 `1` 三种表达，再映射回对应开关控件，且更新前临时移除监听器以避免循环触发 RPC。

---

## 整理与修正记录

上传版本在原代码基础上做了以下处理（原始工程未改动）：

- **敏感信息脱敏**：`MsgData.java` 中的内网 IP、MQTT 账号密码、ThingsBoard 邮箱与登录密码，`dialog_config.xml` 的账号密码默认值，`fragment_profile.xml` 的示例邮箱，以及网关设备 UUID，全部替换为 `YOUR_*` 占位符。
- **修复 Flutter 语法错误**：`flutter_app/lib/main.dart` 第 3 行 import 语句末尾多余字符 `n` 已删除，原文件无法编译。
- **收紧 Manifest 权限**：删除重复声明的 `INTERNET`、`ACCESS_NETWORK_STATE` 权限；应用内 `MqttService` 的 `android:exported` 由 `true` 改为 `false`，避免被外部应用任意绑定。
- **清理冗余分支**：移除 `LoginActivity` 中已绑定服务时的空回调块（回调逻辑已由 `addServiceConnectionCallback` 统一处理）。
- **修复退出登录**：`ProfileFragment` 中 `mainActivity` 此前未赋值，导致点击退出登录时无法停止 MQTT 服务；已在 `onViewCreated` 中初始化。

---

## 当前边界与待完善项

为保持真实，以下未完成或未验证的部分如实列出：

- `ProfileFragment` 的设备统计（15 / 15 / 0）为静态示例值，尚未从服务器实时拉取；「系统设置」「关于我们」为 TODO 占位。
- 「全部开启 / 全部关闭」按钮当前只下发 `deng_4` 一个标签，未覆盖全部设备。
- `network_security_config.xml` 全局允许明文 HTTP，用于局域网内直连 ThingsBoard；若部署到公网应改为 HTTPS 并收紧域名白名单。
- 网络请求日志拦截器为 `Level.BODY`，调试方便但生产环境需降级或关闭。
- `flutter_app` 是基于 `mqtt_client` 的最小功能演示（连接/订阅/发布/日志），并非原生 App 的完整 Flutter 复刻，未集成后台常驻服务与 ThingsBoard RPC。
- 项目为课程/实训性质的学习实现，控制逻辑依赖具体网关设备标签与 ThingsBoard 实例，公开仓库不含真实服务器凭据。

---

## 运行方式

1. 用 Android Studio 打开 `android/` 目录，同步 Gradle 依赖。
2. 在 `android/app/src/main/java/com/example/project_mqtt/mqttService/data/MsgData.java` 中填入实际的 `cloudIp`、`cloudPort`、`cloudUserName`、`cloudPass`、`clientId`、`prjectName`，并在 `DeviceControlFragment.java` 中填入 `GATEWAY_DEVICE_ID`（也可在 App 的「MQTT 配置」弹窗中动态填写）。
3. 保证手机与 ThingsBoard/MQTT 服务器处于同一局域网，运行 `LoginActivity` 启动页。

Flutter 演示：

```bash
cd flutter_app
flutter pub get
flutter run
```
