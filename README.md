# Ncnew Music

一款 Material You（谷歌 Material 3 风格）的 **安卓本地音乐播放器**，用 Kotlin + Jetpack Compose 从零自研。
界面气质参考了 RHYTHM，但所有界面、动效、图标与代码均为原创实现。

> 本项目是**纯本地播放器**：只播放用户自己导入 / 授权文件夹 / 系统媒体库里的音频，不抓取、不下载、不分发任何在线版权音乐，也不包含任何第三方音乐平台的接口。

- 应用名：**Ncnew Music**　包名：`com.liuguang.music`
- 当前版本：**v1.0.6（versionCode 7）**
- 最低系统：Android 8.0（API 26）　目标：Android 15（API 35）
- 许可协议：[MIT + NO CLAUDE (MITNC-1.0)](LICENSE)

---

## 功能

**曲库来源（三种方式）**
1. 导入歌曲：系统文件选择器一次多选音频文件（mp3 / flac / wav / m4a / aac / ogg / opus / mka 等）。
2. 添加文件夹：用系统目录选择器（SAF）授权整个文件夹，自动递归扫描子目录里的音频，同一首歌不会重复收录；已授权文件夹可随时重新扫描或移除。
3. 扫描本机音乐：读取系统媒体库，把手机里的音频按目录自动整理。

**播放**
- 后台播放服务（Media3 MediaSession + ExoPlayer）：通知栏 / 锁屏控制、耳机拔出自动暂停、音频焦点、后台持续播放。
- 随机、单曲循环 / 列表循环、上一首 / 下一首、拖动进度条（松手才跳转，拖动时滑块放大）。
- 播放队列：查看、点播、移除、下一首播放、加入队尾。
- 睡眠定时：10 / 20 / 30 / 45 / 60 分钟后自动暂停。
- 自动读取同名 `.lrc` 歌词并逐行滚动高亮；没有歌词时给出空态提示。
- 自动提取音频内嵌封面与标签；无封面时按歌曲哈希生成渐变封面并按封面主色给播放页取色。

**曲库管理**
- 歌曲 / 专辑 / 艺术家 / 歌单 四个分区；按名称、艺术家、专辑、时长、添加时间、文件夹排序。
- 歌单：新建、重命名、删除、添加歌曲、从歌单移除。
- 收藏、播放次数统计（首页「常听歌曲」）、最近添加。
- 搜索：实时按歌名 / 艺术家 / 专辑 / 文件夹过滤。

**个性化**
- 动态取色（Material You，Android 12+ 跟随壁纸；低版本或关闭时用内置 6 套主题色）。
- 深色模式：跟随系统 / 浅色 / 深色。
- 动效节奏：标准 / 轻快。

**动效（Material 3 弹簧体系）**
- 全 App 统一一套 M3 动效 token：速度档 Fast / Default / Slow（刚度 1400 / 700 / 300）、回弹档 None / Subtle / Bouncy，以及 Google 的强调曲线（Emphasized 0.2, 0, 0, 1 等），由「动效节奏」统一缩放。
- 页面切换统一为 M3「共享轴 X」（同向位移 + 淡入淡出 + 轻微缩放）；搜索页、迷你播放条为「共享轴 Y」从下方托起；二级页为容器变换（滑入 + 缩放 + 淡入）。
- 弹窗入场带轻微回弹、退场不过冲；底部面板可下拉关闭；遮罩明暗用强调曲线。
- 所有列表项（歌曲、专辑、艺术家、歌单、搜索结果、播放队列）用 `animateItem` 平滑补位。
- 播放页整层上滑弹出并可下拉收起、封面切换缩放淡入 + 播放时呼吸、爱心 / 图标状态变化弹一下、极光光斑缓慢漂移、声波条与均衡器柱弹簧起伏、进度条滑块放大、底部导航选中项胶囊展开。

**页面**
- 首页 / 曲库 / 文件夹 / 设置 四个标签页；全屏播放页；搜索页；专辑 / 艺术家 / 文件夹 / 歌单 / 收藏 / 贡献者 二级页；13 种底部面板与弹窗。

---

## 截图

全部截图由自动化测试在 Robolectric 真实 Android 图形栈下渲染输出，位于 [`docs/screenshots/`](docs/screenshots/)。

| 首页（浅色） | 曲库 · 专辑 | 播放页（深色） | 贡献者 |
| --- | --- | --- | --- |
| ![](docs/screenshots/05_home_songs.png) | ![](docs/screenshots/07_library_albums.png) | ![](docs/screenshots/np_dark_playing.png) | ![](docs/screenshots/21_contributors_page.png) |

---

## 技术栈

- Kotlin 2.0.21 + Jetpack Compose（Compose BOM 2024.12.01，Material 3）
- Android Gradle Plugin 8.7.3 / Gradle 8.9 / JDK 17
- Media3 1.5.0（ExoPlayer + MediaSession）
- Coil 2.7.0（封面加载）、Palette 1.0.0（封面取色）
- DocumentFile（SAF 文件夹授权）
- 测试：JUnit4 + Robolectric 4.14.1 + Compose UI Test（JVM 上跑真实 Android 图形栈并输出截图）

---

## 目录结构

```
.
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/liuguang/music/
│       │   │   ├── MainActivity.kt / MusicApp.kt / AppViewModel.kt
│       │   │   ├── data/        Models、LibraryStore、MediaScanner、LrcParser、SongSorting
│       │   │   ├── play/        PlaybackService（前台服务/通知）、PlayerController
│       │   │   └── ui/
│       │   │       ├── AppRoot.kt、Overlays.kt、SearchOverlay.kt、NavModels.kt、SigningInfo.kt
│       │   │       ├── components/  Common（Artwork / 按钮 / 分段控件…）、MiniPlayer、SongRow
│       │   │       ├── motion/      Motion.kt（弹簧参数 + M3 动效 token + 转场）
│       │   │       ├── screens/     Home / Library / Folders / Detail / NowPlaying / Settings / Contributors
│       │   │       └── theme/       Theme、LiuguangTheme、ArtColors
│       │   └── res/             图标、主题、字符串
│       └── test/java/com/liuguang/music/
│           ├── CoreLogicTest.kt         核心逻辑（歌词/排序/搜索/JSON/格式化）
│           ├── AppUiScreenshotTest.kt   真实启动 MainActivity 的界面遍历 + 截图
│           ├── OverlayShowcaseTest.kt   播放页与 13 种弹窗 × 深浅色渲染
│           └── ModalMotionTest.kt       弹窗 / 面板入场动效逐帧回归
├── docs/screenshots/        测试输出的界面截图
├── signing/                keystore.properties.example（示例，不含任何真实密钥）
├── tools/make_icons.py     图标生成脚本
├── build.gradle.kts / settings.gradle.kts / gradle.properties
└── gradlew / gradlew.bat / gradle/wrapper/
```

---

## 构建

环境要求：JDK 17、Android SDK（platform 35 + build-tools 35）、联网拉取依赖。

```bash
# 1) 告诉 Gradle SDK 在哪（或者设置 ANDROID_HOME 环境变量）
echo "sdk.dir=/你的/Android/Sdk" > local.properties

# 2) 构建 Release 包
./gradlew :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

### 签名

- 仓库**不包含任何真实签名密钥**。
- 没有 `signing/keystore.properties` 时，release 会自动退回 debug 签名，方便本地直接构建试装。
- 要发布自己的正式版：参考 `signing/keystore.properties.example`，复制为 `signing/keystore.properties` 并填入你自己的 keystore（`.jks` 和 `keystore.properties` 已在 `.gitignore` 中，不会误提交）。
- **如果你只是给已有的 Ncnew Music 安装升级，必须继续使用同一把发布密钥签名**，否则手机会提示签名不一致无法覆盖安装。

### 版本号规则

每修复一轮 bug 或每做一次更新，`app/build.gradle.kts` 里的 `versionCode` +1、`versionName` 递增（如 1.0.6(7) → 1.0.7(8)）。

---

## 测试

```bash
./gradlew :app:testDebugUnitTest
# 截图输出：app/build/test-shots/
```

共 23 项测试，全部通过：

| 测试类 | 数量 | 内容 |
| --- | --- | --- |
| `CoreLogicTest` | 9 | LRC 解析与索引、六种排序、搜索过滤、歌曲/歌单/文件夹/设置 JSON 往返、时间与体积格式化 |
| `AppUiScreenshotTest` | 5 | 真实启动 MainActivity：空曲库四页、有数据各页、深浅色、歌曲菜单/添加到歌单/搜索、专辑与歌单详情、贡献者入口与专页 |
| `OverlayShowcaseTest` | 7 | 播放页播放/暂停/空态 × 深浅色、13 种弹窗 × 深浅色（共 32 张截图） |
| `ModalMotionTest` | 2 | 底部面板与弹窗入场动效逐帧回归（内容第一次出现的位置必须明显低于最终位置） |

说明：Robolectric 测试跑在 JVM 上，首次运行会自动下载 `android-all` 依赖；离线环境可把对应 jar 放进工程根目录的 `robolectric-deps/` 文件夹（该目录已在 `.gitignore` 中）。

---

## 已知限制

- 歌词目前只支持与音频同名的 `.lrc` 文件（文件夹扫描时自动缓存），不支持内嵌歌词标签。
- 本次发布在无 KVM 的云端 Linux 环境完成测试（编译、签名、核心逻辑、全部界面与弹窗渲染、动效逐帧回归）；**实际出声播放、系统文件/文件夹选择器、通知栏控制需要真机验证**。
- 应用不联网：不请求 INTERNET 权限（清单里的 `ACCESS_NETWORK_STATE` 来自依赖库清单合并，代码未使用）。
- 应用内部包名 `com.liuguang.music` 为历史命名，为保持可覆盖升级未改动。

---

## 贡献者

感谢两位来自哔哩哔哩的贡献者：

| 贡献者 | 角色 |
| --- | --- |
| [@Mini30933](https://github.com/Mini30933)（哔哩哔哩） | 创作者（写代码） |
| [@XNSaien](https://github.com/XNSaien)（哔哩哔哩 @小恩Saien_Official） | 创作者（写代码） |

App 内「设置 → 贡献者」也有专属展示页。

---

## 许可协议

本项目基于 [MIT + NO CLAUDE License (MITNC-1.0)](LICENSE) 发布：所有人可自由使用，唯独 Anthropic 除外。