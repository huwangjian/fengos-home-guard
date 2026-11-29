# FengOS Home Guard

把 **HOME 键还给 FengOS 原生桌面** 的 8KB 无障碍服务。适用于小明（Xiaoming）/峰米（Formovie）等 FengOS 投影仪，在固件把桌面锁死为爱奇艺（银河奇异果）的情况下，让遥控器 HOME 键直达系统自带的 LaunchBoard 磁贴桌面。

- ✅ 按遥控器 HOME → 瞬间回到 LaunchBoard 磁贴桌面
- ✅ 开机自动进入 LaunchBoard（跳过固件的 FallbackHome 空白页）
- ✅ 不需要 root，不需要改系统分区
- ✅ 仅 8KB，无任何敏感权限，核心代码不到 200 行

## 背景

FengOS（小明/峰米投影仪系统，Android 9）的 OTA 更新会推送大量视频/商店类预装应用，并把默认桌面切到 `com.tvfengmi.launcher`（银河奇艺 EPG）。更麻烦的是固件对 PackageManagerService 做了手脚：

1. **HOME intent 解析白名单**：只认 `com.tvfengmi.launcher` 和 `com.android.tv.settings`，任何第三方桌面/转发器都无法通过 `set-home-activity` 当选默认桌面（实测新装 APK 在 HOME 候选里直接消失）。
2. **原生桌面 LaunchBoard（`com.formovie.launchboard`）没有声明 HOME category**（只有 LEANBACK_LAUNCHER），天生无法参与桌面解析。
3. 禁用爱奇艺桌面后，按 HOME 会卡在 `com.android.tv.settings.system.FallbackHome` 的空白 logo 页。

**解法**：绕开桌面解析机制 —— 用无障碍服务的全局按键过滤（`FLAG_REQUEST_FILTER_KEY_EVENTS`）在输入层拦截 HOME 键，直接拉起 LaunchBoard；同时监听 FallbackHome 窗口出现事件自动转发。这也是 [aerial-tv](https://github.com/pengchujin/aerial-tv) 项目在其 Home Guard 中使用的成熟机制。

## 使用前提：开启网络 ADB

FengOS 藏起了开发者选项，工厂菜单键序（上上下下左右左右）在新固件上无效。可用 [BuddhaYi/android-tv-developer-enabler](https://github.com/BuddhaYi/android-tv-developer-enabler)：

1. 下载其 `apk/android-tv-developer-enabler.apk` 到 U 盘，插入投影仪，用文件管理器安装
2. 打开 **DevEnabler**，依次尝试按钮 1 → 3 → 4（直接跳转开发者选项），不行就按 **8** 打开原生设置 → 关于 → 连点"内部版本号" 7 次 → 返回 → 开发者选项
3. 打开 **USB 调试** 和 **网络 ADB 调试**
4. 首次连接时投影仪屏幕会弹 RSA 授权框，选允许（没弹就断开重连一次）

```bash
adb connect <投影仪IP>:5555
```

## 安装（使用预构建 APK）

```bash
adb install apk/fengos-home.apk
adb shell settings put secure enabled_accessibility_services "tv.fengos.home/tv.fengos.home.HomeGuardService"
adb shell settings put secure accessibility_enabled 1
```

然后拿遥控器按 HOME 键验证：应直接进入 LaunchBoard 磁贴桌面。重启投影仪，应自动进入 LaunchBoard。

> 如果安装后服务未生效（`dumpsys accessibility` 里 services 为空），执行一遍 `adb uninstall tv.fengos.home` 再重装并重写上面两条 settings —— 固件的 AccessibilityManagerService 在应用更新后不重绑，全新安装才会触发。

## 恢复爱奇艺桌面 / 卸载

```bash
# 恢复原厂爱奇艺桌面
adb shell pm enable com.tvfengmi.launcher
adb shell settings delete secure enabled_accessibility_services

# 彻底移除 Home Guard
adb uninstall tv.fengos.home
```

## 自行构建

无需 Android Studio / Gradle，只要 JDK 11+ 和平台工具（脚本会自动下载 build-tools 与 android.jar）：

```bash
./build.sh
# 产物：build/fengos-home.apk
```

详见 [build.sh](build.sh)。macOS（含 Apple Silicon）与 Linux x86_64 可用。

## 已知坑（改代码前必读）

1. 无障碍 meta-data 必须同时声明 `canRequestFilterKeyEvents` **和** `canRetrieveWindowContent`（后者默认 false，缺了开机探测拿不到窗口内容）
2. `<service>` 必须加 `android:directBootAware="true"`，否则开机阶段 AMS 打出 "Ignoring non-encryption-aware service" 且之后不再绑定
3. `adb shell input keyevent` 注入的事件**绕过**无障碍按键过滤 —— 测试 HOME 拦截必须用真遥控器
4. 应用更新（`install -r`）后 AMS 不重绑服务，见上文重装流程
5. **不要改 `screen_brightness`**：olaf 等机型上写入非出厂值会导致光机待机后不亮（黑屏），卸载应用也不恢复
6. LaunchBoard 出厂版 v2.0.0 比 OTA 版 v2.10.05 多一个二维码广告卡，不要回滚

## 配套清理

预装垃圾应用（视频平台/商店/推广组件）的对照表与恢复命令见 [docs/cleanup-guide.md](docs/cleanup-guide.md)。

## 致谢

- [pengchujin/aerial-tv](https://github.com/pengchujin/aerial-tv) —— Home Guard 机制来源，对国产电视适配极深
- [BuddhaYi/android-tv-developer-enabler](https://github.com/BuddhaYi/android-tv-developer-enabler) —— 开启被隐藏的开发者选项

## 免责声明

仅供在自己的设备上使用。修改预装应用与桌面行为可能影响部分功能（如语音点播内容入口），风险自负。删应用前先看清理指南里的说明。

## License

[MIT](LICENSE)
