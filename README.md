# N3Deck · Compose

**把妙联宝 N3 变成 Android 手机 / 平板的控制面板。**

[![Android CI](https://github.com/Mccreetan/N3Deck-Compose/actions/workflows/android.yml/badge.svg)](https://github.com/Mccreetan/N3Deck-Compose/actions/workflows/android.yml) [![License: MIT](https://img.shields.io/github/license/Mccreetan/N3Deck-Compose)](https://github.com/Mccreetan/N3Deck-Compose/blob/main/LICENSE)

N3Deck 是一个用 Kotlin 与 Jetpack Compose 编写的 Android 原生应用。手机或平板通过 OTG 接入妙联宝 N3 后，由 App 直接驱动六块 64×64 LCD 按键、三颗无屏实体按键、三个旋钮，并把按键动作映射到 Android 的媒体播放、系统导航、效率工具、实时信息卡片和 N3 自身。运行时不依赖电脑端软件。

> 社区第三方工具，与妙联宝官方无关联。应用未使用妙联宝的商标素材或官方图标。

| 控制台 | 场景 | 动作编辑 |
| :---: | :---: | :---: |
| <img src="docs/screenshots/01-home.png" width="240" alt="控制台"/> | <img src="docs/screenshots/02-scenes.png" width="240" alt="场景"/> | <img src="docs/screenshots/04-editor.png" width="240" alt="动作编辑"/> |

## 直接安装

- **APK**：[从 GitHub Release 下载 N3Deck-v1.0.2.apk](https://github.com/Mccreetan/N3Deck-Compose/releases/download/v1.0.2/N3Deck-v1.0.2.apk)（约 10.9 MB）
- **源码**：[Mccreetan/N3Deck-Compose](https://github.com/Mccreetan/N3Deck-Compose)
- **包名 / 版本**：`io.github.mccreetan.n3deck` / `1.0.2`（versionCode 3）
- **系统要求**：Android 8.0（API 26）及以上；设备必须支持 **USB Host / OTG**。界面面向手机或平板，当前固定为竖屏。
- **签名**：为方便直接侧载，Release APK 使用本机 Android Debug 证书签名，已通过 APK Signature Scheme v2 校验。它可以安装、覆盖升级同签名的调试包；**上架应用商店或面向公众长期分发前，请换用你自己的正式签名密钥重新打包**。
- **APK SHA-256**：`3D6E1B64EFE4A6BA0611095BDD53C6EFD80B0A73B0B26FF809E2C8BCD453B9B4`

在手机上打开「允许安装未知来源应用」后安装 APK；或通过 adb 安装：

```powershell
adb install -r .\N3Deck-v1.0.2.apk
```

## 更新记录

### v1.0.2 — 独立包名

- **更换 `applicationId` / `namespace`**：由 `com.n3deck.app` 迁移为 `io.github.mccreetan.n3deck`，避免与同一仓库账号下 `Mccreetan/N3Deck` 现有应用的包名冲突，可与原 `com.n3deck.app` 应用同时安装。
- **完整迁移**：Kotlin 源码目录、全部 `package` / `import`、`BuildConfig` / `R`、USB 动态权限 action 与无障碍组件注册均改用新包名；APK 的 DEX、manifest 与资源中不再包含旧包名。
- **版本**：`versionName` `1.0.1` → `1.0.2`，`versionCode` `2` → `3`。
- **升级注意**：更换包名后这是 Android 眼中的全新应用，不能覆盖安装旧包名版本；旧包的本地场景、设置与活动记录不会自动迁移。旧包已授权的 USB 访问权限、无障碍服务与相机权限，需要在新包中重新授权或开启。
- **校验**：模拟器中与原 `com.n3deck.app` 应用同时存在、互不覆盖；新包冷启动正常，媒体音量试运行与回执记录正常。完整 APK 的 SHA-256 见上方「直接安装」。

### v1.0.1 — 真机握手修复

- **修复 `IllegalArgumentException: tag too long`**：v1.0.0 的 `N3Protocol.command()` 错误地把厂商 tag 限制为最多 3 字节，导致真机握手时 `QUCMD`（5 字节）以及后续心跳 `CONNECT`（7 字节）抛异常。现在按厂商协议布局 `CRT\0\0 + tag + tail` 零填充到 1024 字节，不再错误限制 tag 长度。
- **异常降级**：握手或渲染/上传中的未预期异常现在记录到 `logcat`（`N3Session` / `DeckRuntime`）并转为界面的可重试 USB 错误，不再从协程抛出导致 App 崩溃。
- **协议回归测试**：新增 7 个 JVM 单元测试，锁定 `STP` / `CONNECT` / `QUCMD` / `LIG` / `BAT` 帧的精确字节布局、JPEG 分片填充，以及按键与旋钮事件解码。
- **安装**：可直接覆盖安装旧版（同 debug 签名，versionCode 1 → 2）。旧版 v1.0.0 APK 因握手抛异常已从交付目录移除。

## 快速开始

1. **先关闭电脑端的妙联宝 / Stream Dock 软件**。N3 的 HID 接口同一时刻只能由一个主机驱动；电脑端占用接口时，Android 可能无法占用 HID 接口并给出错误提示。
2. 用 OTG 转接头 / OTG 数据线把 N3 接到手机或平板的 USB 口。手机需要支持 USB Host；若手机供电不足，使用带供电的 OTG Hub，并先确认 N3 已正常亮起。
3. 打开 N3Deck → 在「控制台」点「连接」，或到「设置」点「连接 N3」。首次连接会弹出 Android 的 **USB 访问授权**，勾选始终允许后确认。
4. 连接成功后：
   - 六块 LCD 键会渲染当前场景的按键画面；
   - 在「控制台」点一个屏幕键 / 旋钮，或在「设置」里拖动亮度条，即可测试与设备之间的连接；
   - 「设置 → 插入时自动连接」默认开启：已授权过的 N3 重新插入时，会尝试自动拉起连接。
5. 按需开启两个可选权限：
   - **无障碍服务**：设置页「去开启无障碍」→ 在系统已下载应用中找到 N3Deck 并启用。用于返回、主屏、最近任务、通知栏、快捷设置、手势宏、填入文本和截屏。其他动作无需开启。
   - **相机权限**：只在你第一次试运行 / 触发「手电筒」时申请，仅用于 `CameraManager.setTorchMode` 控制后置闪光灯。Android 的系统弹窗是通用的「拍照 / 录像」文案，N3Deck 不会用该权限拍照或录像；授权后 App 会自动重试并切换手电筒。

> 关于 Android 13+：若希望 USB 前台服务的常驻通知显示在通知栏，可在系统设置中为 N3Deck 打开通知权限。部分厂商系统对后台 USB 保活较激进，若锁屏或切到后台后连接中断，请在系统电池设置中将 N3Deck 设为不限制 / 允许后台运行。锁屏保活、断线自动重连的稳定性仍需按你的目标机型实测。

## 已实现的功能

### 1. 控制台与 N3 设备预览

- 实时显示 USB 连接状态：未连接、等待 USB 授权、连接中、已连接、权限被拒绝或具体错误。
- 根据当前场景实时绘制 **N3 设备预览**：六个方形 LCD 屏幕键、底部三个无屏实体键、三个旋钮；点任意按键区域即可进入对应动作的编辑页。
- 与已连接的 N3 同步状态：连接握手、定时通信保活、空闲周期刷新按键画面、亮度调整与息屏 / 唤醒。
- 「最近活动」实时记录物理触发与编辑器试运行结果（成功 / 失败与回执文案）。

<img src="docs/screenshots/05-settings.png" width="270" alt="设置页"/>

### 2. 可绑定的 18 个控件

| 控件 | 数量 | 可绑定操作 |
| --- | ---: | --- |
| 带 LCD 的屏幕键 K1–K6 | 6 | 整块 64×64 按键，支持独立动作、名称、图标和主题色 |
| 无屏实体键 B7–B9 | 3 | 按下触发 |
| 左小旋钮 / 右小旋钮 / 大旋钮 | 3 | **左旋、右旋、按下**三种手势分别绑定，共 9 个动作槽 |

合计 **18 个可绑定槽位**。物理控件与 N3 的映射定义在 [N3Protocol.kt](app/src/main/java/io/github/mccreetan/n3deck/protocol/N3Protocol.kt)。

### 3. 场景、模板与持久化

- **场景即配置集**：每个场景包含自己的 18 个动作、LCD 配色；有一套内置「影音娱乐」，开箱即可用。
- **新建场景**：自定义名称、主题色，可选「带走现有配置」复制当前场景的 18 个按键。
- **切换、重命名、复制、删除场景**；始终保留至少一个场景，删除正在使用的场景会自动切到其余场景。
- **三套灵感模板**：影音娱乐、高效办公、状态看板。套用后会创建成独立场景，不覆盖你已有的自定义配置。
- **一键恢复初始**：清空自定义场景与绑定，恢复默认亮度、自动连接等设置。
- 配置以 JSON 持久化到应用私有的 SharedPreferences，重启 App / 重启手机后保留；最近活动日志只保存在内存中，最多 36 条。
- 任何配置变更保存后，若 N3 已连接，应用逻辑会在下一轮渲染中自动重新生成并上传六块 LCD 画面。

<div>
<img src="docs/screenshots/02-scenes.png" width="31%" alt="场景列表"/>
<img src="docs/screenshots/03-templates.png" width="31%" alt="模板"/>
<img src="docs/screenshots/04-editor.png" width="31%" alt="动作编辑"/>
</div>

### 4. 动作编辑与 31 种动作

在「控制台」点一个屏幕键 / 实体键 / 旋钮进入全屏编辑器。可以：

- 点击「动作类型」从 5 个分类中更换动作（媒体、导航与系统、效率与自动化、实时卡片、N3 设备）；
- 设置显示名称（最多 12 字符）、Emoji / 符号图标、LCD 主题色；
- 填写动作参数（如宏步骤、文本、网址、目标应用、城市、场景等）；
- **试运行当前动作**：不保存、不改变已有配置，直接在当前手机/平板上执行并记录结果；
- 点「保存」持久化，并同步到已连接的 N3。

动作以 [ActionModels.kt](app/src/main/java/io/github/mccreetan/n3deck/model/ActionModels.kt) 为准，共 31 种（包含「未绑定 / 清空」）：

| 分类 | 动作 |
| --- | --- |
| 媒体 | 播放/暂停、下一曲、上一曲、音量 +、音量 −、静音切换 |
| 导航与系统 | 返回、主屏、最近任务、通知栏、快捷设置、电源菜单、切换分屏（依赖无障碍服务；不同系统对分屏 / 电源菜单支持可能不同） |
| 效率与自动化 | 截屏、填入文本（无障碍不可用时自动复制到剪贴板）、打开指定 App、打开网址 / 邮件 / 电话链接、**组合动作**、手电筒、语音助手 |
| 实时卡片 | 时钟、日期、系统信息（电量 / 充电等）、天气卡片（Open-Meteo，免费无需 API Key，按城市名查询，在线时自动刷新并每 15 分钟更新） |
| N3 设备 | N3 亮度 +、N3 亮度 −、N3 息屏 / 唤醒、下一个场景、上一个场景、打开指定场景（选择当前已有场景作为目标） |

系统动作：

- 时钟打开系统闹钟，日期打开系统日历，系统信息打开系统电量页面；
- 截屏需要 **Android 11+ 且开启无障碍服务**；首次使用时由系统截屏授权流程确认；系统限制下截屏失败会通过 Toast 回执，不一定会写回活动日志的成功状态；
- 手电筒只使用带闪光灯的后置摄像头；没有闪光灯或相机被占用时会显示明确错误。

### 5. 组合动作（宏）

「组合动作」可以把一组步骤串成一次按键触发，支持 **19 种步骤**：

- 延时等待（可设毫秒数）；
- 点击指定屏幕坐标（0–100 百分比坐标），以及上 / 下 / 左 / 右滑动手势；
- 填入文本、打开 App、打开链接；
- 返回 / 主屏 / 最近任务 / 通知栏；
- 媒体播放 / 下一曲 / 上一曲、音量 + / −、手电筒；
- 每个步骤可单独配置参数；某一步失败会中止并报告「第 N 步失败：…」。手势、导航和填入文本类步骤需要无障碍服务。

<img src="docs/screenshots/07-torch-permission.png" width="270" alt="手电筒首次授权"/>

## 权限与隐私

| 权限 / 能力 | 用途 | 是否必须 |
| --- | --- | --- |
| USB Host | 打开 N3 HID 接口、收发帧、读写 LCD 按键画面 | 必须（系统在首次连接时为该 USB 设备授权） |
| 无障碍服务 | 执行返回 / 主屏 / 最近任务 / 系统面板、手势宏、向焦点输入框填字、截屏 | 可选；不用这些动作就无需开启 |
| 相机 `CAMERA` | **仅**控制手电筒（`setTorchMode`） | 可选；只在使用手电筒时申请 |
| 互联网 `INTERNET` | 仅天气卡片访问 Open-Meteo 的地理编码与天气接口 | 可选；不用天气卡则不需要联网 |
| 通知 `POST_NOTIFICATIONS` | 显示 USB 前台保活通知（Android 13+ 可在系统设置中允许） | 可选 |

- 无账号、无登录、无广告、无统计或埋点，不上传场景、按键配置、日志或屏幕内容。
- 所有按键映射、场景、动作和日志均保存在设备本地。
- App 仅在按键被触发（物理触发或编辑器「试运行」）时执行对应 Android 动作，不读取其它界面内容用于上传。

## 技术实现

```
app/src/main/java/io/github/mccreetan/n3deck/
├── MainActivity.kt              单 Activity，Compose 四 Tab + 编辑器，权限请求接线
├── N3Application.kt             应用级 Repository / Runtime / USB 会话初始化
├── DeckViewModel.kt             UI 状态桥接
├── protocol/N3Protocol.kt       妙联宝 N3 HID 协议帧、事件解码、控件映射
├── usb/N3Session.kt             Android USB Host 传输、授权、热插拔、握手、心跳、空闲刷新
├── render/TileRenderer.kt       把动作绘制成 64×64 LCD 位图并编码 JPEG
├── runtime/DeckRuntime.kt       渲染循环、上传、天气、日志、物理事件派发
├── action/ActionExecutor.kt     动作、宏、无障碍与系统 Intent、手电筒权限流程
├── accessibility/N3AccessibilityService.kt  全局导航、手势、填字、截屏
├── data/DeckRepository.kt       场景与设置的 JSON 持久化
├── model/                       动作、控件、场景模型与默认配置 / 模板
├── service/N3ConnectionService.kt  connectedDevice 前台服务
└── ui/                          主题、通用组件、5 个界面
```

- 语言 / UI：Kotlin 2.0.21、Jetpack Compose（BOM 2024.12.01）、Material 3、Navigation 采用单 Activity 状态管理、Coroutines / StateFlow。
- 构建：Gradle 8.11.1、Android Gradle Plugin 8.7.3、compileSdk / targetSdk 35、minSdk 26、JDK 17。
- 依赖仅有 AndroidX / Compose / Kotlin Coroutines / kotlinx.serialization / JUnit（测试依赖）；无第三方广告或分析 SDK。

### N3 USB 协议实现说明

协议实现位于 [N3Protocol.kt](app/src/main/java/io/github/mccreetan/n3deck/protocol/N3Protocol.kt) 与 [N3Session.kt](app/src/main/java/io/github/mccreetan/n3deck/usb/N3Session.kt)，基于对妙联宝 N3 电脑端 USB / HID 行为的分析：

- 匹配 `VID = 0x6603`、`PID = 0x1002` 的 USB 设备；
- 找到 HID 接口的输入 / 输出端点，以原始 USB 传输发送 **1024 字节 OUT 报告**、读取 **512 字节 IN 报告**，不经过 Android HID 高层封装，也不附加 report ID；
- 写入 `C`+`R`+`T` 前缀的厂商命令：`DIS` 唤醒、`LIG` 亮度、`QUCMD` 设备查询 / 配置、`CONNECT` 保活、`HAN` 息屏、`CLE` 清除、`BAT` 按键图像流起始、`STP` 刷新显示；
- 图像流：每块 LCD 键一张 **64×64 JPEG**（发送前旋转 90°），先发 `BAT`（原始 JPEG 字节长度 + 按键编号），随后以 1024 字节为单位发送 JPEG 数据块，最后一帧发送 `STP` 让设备显示；
- 输入解码：读取 `ACK` + `OK` 事件包，将 code / state 映射成 K1–K6、B7–B9、三个旋钮的左/右旋转和按下事件，再按当前场景派发动作；
- 保活：连接后立即握手，定时心跳，并按空闲刷新周期重绘 / 重传按键图像；断线、写超时或 USB 拔出会清理资源并更新界面状态。

> 这套时序、事件码和图像旋转方向是从桌面端行为与协议数据推导出的独立实现，并非官方 SDK。请务必在真实 N3 上完成下方的验收清单。

## 验证情况

以下验证在 **Android 15（API 35）x86_64 模拟器，1080×2400** 上完成；除特别说明外，测试来自同源代码构建的 release 风格 APK，最终重建的 APK 还重新执行了安装、冷启动、编辑器与手电筒权限全链路：

| 项目 | 结果 |
| --- | --- |
| `assembleRelease` 完整构建 | v1.0.2 成功；`lintVitalRelease` 通过 |
| 协议回归测试 | `N3ProtocolTest` 7/7 通过：命令帧字节、变长 tag、亮度钳位、LCD 头、图片分片、按键/旋钮解码、非法输入 |
| v1.0.2 独立安装与共存（模拟器） | `applicationId=io.github.mccreetan.n3deck`，`versionCode=3` / `versionName=1.0.2`；安装后与已装的原 `com.n3deck.app` 应用同时存在，互不覆盖，新包冷启动正常 |
| APK 校验 | `apksigner verify` 通过，APK Signature Scheme v2 为 true |
| APK 包名扫描 | DEX 中只存在 `io.github.mccreetan.n3deck`，不包含 `com.n3deck.app`；manifest 的启动 Activity、Application 与 USB 组件均为新包名 |
| 冷启动 / 四个 Tab / 动作编辑器 / 动作类型面板 | 正常渲染，无崩溃；动作类型面板显示「31 种动作 · 6 个分类」 |
| 场景（同源代码构建阶段） | 新建场景并复制当前 18 个绑定，创建后成为当前场景；再次启动仍保留（确认写入私有 preferences） |
| 媒体动作（最终 v1.0.2） | 编辑器「试运行」音量 +：模拟器系统媒体音量实际 9 → 10，Toast 显示当前百分比，设置页记录为成功 |
| v1.0.1 安装覆盖升级（模拟器） | `versionCode=2` / `versionName=1.0.1`，覆盖安装旧版成功（历史验证；v1.0.2 因换包名改为独立安装） |
| 手电筒授权链路（最终 APK，模拟器虚拟相机） | 首次点击 → 系统相机权限弹窗 → 允许 → 自动执行 → Toast「手电筒已开启」；再次点击 → 「手电筒已关闭」；两条成功日志可见 |
| 无设备时点击连接 | 控制台显示「未检测到 N3，请通过 OTG 连接后重试」，无崩溃 |
| 日志 | 全流程 `logcat` 未出现 `FATAL EXCEPTION` |
| 未逐项端到端验证 | 天气在线请求、所有 App / 链接 / 助手 / 日历等 Intent 分支、无障碍手势 / 截屏 / 填字派发；这些已实现但需在真机按需验收 |

<img src="docs/screenshots/08-torch-enabled.png" width="270" alt="手电筒试运行成功"/> <img src="docs/screenshots/06-activity-log.png" width="270" alt="执行力回执"/>

### 必须了解的限制

**本机开发环境没有把 N3 直接接到运行 App 的 Android 设备上**：N3 连接在这台 Windows 电脑上，而构建 / 验证是在 Android 模拟器里完成的。模拟器没有真实 USB N3；手电筒测试走的是模拟器的虚拟相机，能证明权限链与开关流程，但不能覆盖所有真机相机被占用等兼容情况。因此，Android 模拟器能证明 UI、存储、动作执行、权限链、编译打包，但**不能替代真实 N3 的端到端验收**。

v1.0.0 的首轮真机反馈暴露了 `QUCMD` / `CONNECT` 的长度校验缺陷，已在 v1.0.1 修复并加入字节级单测；v1.0.2 只迁移包名和版本号，协议与动作逻辑不变。USB 枚举、握手与图像回显仍需要你在真实 N3 上复测。请在真机安装后按清单测试：

1. **USB 枚举、授权与握手**：OTG 接入后允许权限，观察六块 LCD 是否点亮并出现当前场景；确认拔插重新枚举正常。
2. **图像显示**：六块键的内容是否为正立、正确按键、正确颜色；若整体方向不一致，只需调整 [TileRenderer.kt](app/src/main/java/io/github/mccreetan/n3deck/render/TileRenderer.kt) 的旋转方向后重新打包。
3. **物理事件**：逐一按 K1–K6、B7–B9、三个旋钮的左右旋转与按下，观察「最近活动」记录是否对应预期动作；若某个事件码不符，在 [N3Protocol.kt](app/src/main/java/io/github/mccreetan/n3deck/protocol/N3Protocol.kt) 的 `decodeInput` 调整映射。
4. **场景与亮度**：切换场景、改键保存后 N3 是否重新渲染；亮度滑块、调暗 / 调亮、息屏 / 唤醒是否生效。
5. **后台保活**：连接后锁屏、切换 App、长时间待机，确认 USB 链路与前景服务在你的机型上稳定；若被系统杀掉，尝试放宽电池优化限制。
6. **依赖权限的动作**：开启无障碍后实际触发返回 / 主屏 / 截屏 / 填入文本 / 手势宏；在真机相机上试手电筒；填写真实城市验证天气卡片（天气代码已包含，但未完成在线接口与逐城实测）。

如果真机联调发现偏差：电脑端连接 N3 后可用 `adb logcat -s N3Session` 查看输入事件日志；修好对应的映射或时序后重新构建。你在真机上遇到的具体现象会决定要不要改协议常量。

## 从源码构建

需要：JDK 17、Android SDK Platform 35、Build-Tools 35.0.0。工程已包含 Gradle Wrapper（Gradle 8.11.1）。

```powershell
git clone https://github.com/Mccreetan/N3Deck-Compose.git
cd N3Deck-Compose

$env:JAVA_HOME = "C:\Path\To\jdk-17"
$env:ANDROID_HOME = "C:\Path\To\android-sdk"

# Windows 下也可使用 Android Studio 自动生成的 local.properties 指定 sdk.dir（该文件不入库）
.\gradlew.bat assembleRelease --console=plain

# 运行协议回归测试
.\gradlew.bat testDebugUnitTest --console=plain
```

构建产物默认在 `app/build/outputs/apk/release/app-release.apk`；也可在 Android Studio 中打开工程根目录并运行 `app`。首次构建需联网下载 Gradle 与依赖。

> 当前 `app/build.gradle.kts` 的 release 构建使用 Android Debug 证书签名，便于直接侧载验收。若计划上架应用商店或面向公众长期分发，建议配置自己的正式 keystore 并妥善保管密钥。`tools/make_icons.py` 是用于生成启动图标的辅助脚本。

## 路线图（后续可在真机验收基础上增强）

- 真机反馈驱动的协议事件码 / 旋转方向 / JPEG 编码参数校准；
- 将截屏实际操作结果（而非仅 Toast）写回活动日志；
- 更多预设模板、场景导入导出；
- 通知权限引导、按机型适配的后台保活设置页；
- 正式发布签名与可选的发布 CI。

## 许可与归属

- 本项目以 [MIT License](LICENSE) 开源，欢迎 Issue、Pull Request 与真机兼容性反馈。
- N3Deck 为社区第三方项目，与妙联宝及其电脑端软件的权利人无隶属或背书关系。
- 使用前请自行确认对设备进行互操作控制符合当地法律及你的设备使用条款。
