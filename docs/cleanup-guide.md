# FengOS / 小明 / 峰米 投影仪预装清理指南

适用于小明（Xiaoming）、峰米（Formovie）等 FengOS 投影仪（Android 9，Amlogic）。
所有操作均为 **用户级卸载**（`--user 0`），不破坏系统分区，随时可恢复。

> ⚠️ 动手前先备份本页：固件 OTA 可能重新推装这些应用。
> ⚠️ **不要修改 `screen_brightness`**：部分机型（如 olaf）写入非出厂值会导致光机待机后不亮（黑屏）。

## 连接

```bash
adb connect <投影仪IP>:5555     # 需先开启网络 ADB，见 README
adb shell pm list packages -3    # 用户安装的应用
adb shell pm list packages -s    # 系统预装
```

## 常见垃圾应用对照表

| 包名 | 应用 | 说明 |
|---|---|---|
| com.mgtv.tv | 芒果TV | vendor priv-app，路径 /vendor/priv-app/MangoTv |
| com.ktcp.video | 云视听极光（腾讯视频） | /vendor/priv-app/qqvideo |
| com.ktcp.csvideo | 腾讯视频 newTV | /system/priv-app/qq-newtv |
| com.tencent.qqmusictv | QQ音乐TV | /vendor/priv-app/qqmusic |
| com.xiaodianshi.tv.yst | 影视大全 | 用户级 |
| com.xunlei.downloadprovider.hd | 迅雷TV | 用户级 |
| jd.video.basecomponent | 京东视频 | /system/app/JDVIDEO |
| cn.formovie.fengos.jdiot | 京东小家（京东 IoT 插件） | 与米家 IoT（fengos.iot）独立，互不影响 |
| com.shafa.market | 沙发管家 | 老应用商店 |
| com.dbappstore.lite | 当贝市场极速版 | 用户级 |
| com.dangbei.lerad.videoposter | 当贝海报/屏保推送 | 推广组件 |
| cn.formovie.fengcenter | Feng Center（客服/反馈） | 桌面上的"用户反馈"磁贴会变死磁贴 |
| com.hpplay.happyplay.aw | 乐播投屏 | LD 协议投屏接收；Miracast/AirPlayer 不受影响 |
| cn.formovie.fengos.usermanual | 用户手册（cn 版） | 桌面磁贴由 com.formovie.userguide 渲染，删后仍在 |
| com.fengmi.testsuite | 工厂测试套件 | 无用 |
| com.xiaomi.smarthome.tv | 米家TV | **可选**：不用米家联动再删 |

## 卸载与恢复

```bash
# 卸载（用户级，可逆）
adb shell pm uninstall --user 0 <包名>

# 恢复（仅限 /system 预装）
adb shell cmd package install-existing <包名>
```

> 注意：用户级安装的（如迅雷TV、影视大全）卸载后无法 `install-existing`，需要重装 APK。

## 建议同时停用（防复发）

```bash
# OTA 应用更新器 —— 垃圾应用的推送渠道；不影响系统大版本升级的获取
adb shell pm disable-user --user 0 com.formovie.apps.update
# 恢复
adb shell pm enable com.formovie.apps.update
```

## 关于爱奇艺桌面

- 桌面本体是 `com.tvfengmi.launcher`（`/system/priv-app/GitvVideo`，银河奇艺 EPG）
- LaunchBoard（`com.formovie.launchboard`）只是桌面内的应用磁贴页，**没有 HOME 声明**，无法直接设为桌面
- 停用爱奇艺桌面后按 HOME 会卡 FallbackHome 空白页 —— 用本仓库的 [Home Guard](../README.md) 解决
- LaunchBoard 出厂 v2.0.0 比 OTA 版 v2.10.05 多一个"峰米小程序"二维码广告卡，**不要回滚**

## 保留清单（别删！）

| 包名 | 功能 |
|---|---|
| com.fengmi.autofocustest | 自动对焦 |
| com.fengmi.projector.imaging | 画面引擎 |
| cn.formovie.fengos.miracast / AirPlayer | 无线投屏 |
| cn.formovie.fengos.assist | 语音助手 |
| cn.formovie.fengos.videoplayer / playerservice | 本地播放 |
| com.fengos.fmexplorer | 文件管理器 |
| com.formovie.fmsettings / com.fengmi.fmsettings | 设置 |
| com.formovie.screensaver | 屏保 |
| cn.formovie.fengos.iot | 米家 IoT 联动 |
| com.xiaomi.account(.auth) | 账号登录（语音/IoT 依赖） |
| com.sohu.inputmethod.sogou.tv | 搜狗输入法TV（搜索/输密码用） |
| com.android.tv.settings | 原生设置/FallbackHome（删了开机黑屏） |
| com.droidlogic.* | Amlogic 硬件栈 |
