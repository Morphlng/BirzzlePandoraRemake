# Birzzle Pandora 重制版

[English](README.md) | 简体中文

用**纯 Java + OpenGL ES 2.0** 从零重写《Birzzle Pandora》（ENFEEL，2013），让这款游戏能在现在的
Android 设备上重新跑起来。没有原生库、没有 NDK、没有反编译出来的引擎代码——只有一个小巧的精灵渲染器和
游戏规则，驱动原版的图集和音频。

| 主菜单 | Pandora | Classic（危险告警） |
|---|---|---|
| ![menu](docs/screenshots/menu.jpg) | ![pandora](docs/screenshots/pandora.jpg) | ![classic](docs/screenshots/classic.jpg) |

## 为什么要重写

原版 APK 在现在的 Android 上跑不起来，两个原因各自都足以致命：

1. 只有 **32 位 `armeabi-v7a`** 原生库，64 位 SoC（骁龙 8 Gen 3 / Elite、Tensor G3 之后）无法执行；
2. 这些库带 **text relocations**：`targetSdk >= 23` 时系统拒绝加载，而 Android 14+ 又拒绝安装
   `targetSdk < 23` 的应用。

原版被卡死在中间。这个项目直接丢掉二进制，用 Java 重写游戏循环：

- **零原生代码** → `arm64-v8a`、`x86_64`、32 位设备都能装；
- **没有 text relocations、没有 ABI 过滤** → Android 14 / 15 / 16+（纯 64 位设备）可用；
- 仍然使用**原版图集和音效**，外观和音色保持 2013 年的样子。

## 当前进度

已经可以完整游玩，但还没做完。

| 模块 | 状态 |
|---|---|
| GLES2 精灵渲染（640×960 虚拟画布、tint/翻转、加法混合） | ✅ |
| cocos2d plist 图集解析、纹理缓存 | ✅ |
| 主菜单（分层背景、木牌、四模式按钮、飞鸟） | ✅ |
| Pandora：2:00 计时、移动计时表、LEVEL 栏、暂停、TIME UP → 结算 | ✅ |
| Classic：树形危险条、红色告警、失败结算 | ✅ |
| 拖拽交换、3+ 四方向连通消除（L/T/十字）、连锁 Combo | ✅ |
| 逐鸟弹簧补间：交换 / 下落 / 升行 / 无效交换回弹 | ✅ |
| 消除特效：0.15s 白闪放大、白雾、星星、火鸟、分数飘字 | ✅ |
| 4 连生成 Power Bird（3×3 引爆） | ✅ |
| 定时升行（密度自适应）、死局处理、静止提示 | ✅ |
| BGM + 音效（全部来自原版 assets） | ✅ |
| Pandora 的 BIRZZLE 字母进度 + 金币结算 | ⏳ |
| Ice Break / Green Planet 模式 | ⏳ |
| 存档、OPTION、RANK、商店 | ⏳ |
| 完整特殊鸟（木鸟 / 炸弹 / 闪电 / 黑洞） | ⏳ |

## 编译

依赖：

- **JDK 17+**（建议 21，CI 用的就是 21）
- **Android SDK Platform 37** + **Build-Tools 37**（Android Studio 会提示安装）
- 不需要 NDK / CMake，没有任何平台相关配置

```bash
git clone https://github.com/Morphlng/BirzzlePandoraRemake.git
cd BirzzlePandoraRemake
./gradlew assembleDebug          # Windows 用 gradlew.bat assembleDebug
```

首次编译会自动下载原版 APK 抽取素材（约 40MB，只下一次；Gitee 优先、GitHub 兜底），详见下面的「游戏素材」。

产物在 `app/build/outputs/apk/debug/app-debug.apk`：

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

也可以直接用 Android Studio 打开这个目录然后点 Run。Gradle 由 wrapper 自动下载，SDK 位置从
`ANDROID_HOME` / `ANDROID_SDK_ROOT` 或 Android Studio 生成的 `local.properties` 读取（后者不入库）。

### 游戏素材

仓库里**只有代码**，不放原版美术和音频。首次编译会下载官方原版 APK，自动抽出 `Images/` 和 `Sounds/`
合并进 APK。下载（约 40MB）缓存在 `$GRADLE_USER_HOME/caches/birzzle`，只下一次。

两个镜像，按顺序尝试：

| # | 站点 | 文件 |
|---|---|---|
| 1 | Gitee（国内快） | [Birzzle_2.21_APKPure.zip](https://gitee.com/Morphlng/BirzzlePandoraRemake/releases/download/Birzzle_Official_2.21/Birzzle_2.21_APKPure.zip) |
| 2 | GitHub | [Birzzle_2.21_APKPure.apk](https://github.com/Morphlng/BirzzlePandoraRemake/releases/download/Birzzle_Official_2.21/Birzzle_2.21_APKPure.apk) |

Gitee 只允许传压缩包，所以那个文件是**包着 APK 的 zip**。不用管它：脚本会先看下载物里有没有 `.apk`，
有就先解一层，再从 APK 里抽素材——两层解压全自动。

已经有 APK，或者想完全离线：

```bash
./gradlew assembleDebug -PbirzzleApk=/path/to/Birzzle_2.21_APKPure.apk
# 或者
BIRZZLE_APK=/path/to/Birzzle_2.21_APKPure.apk ./gradlew assembleDebug
```

其他开关：`-PbirzzleSource=gitee|github` 指定镜像，`-PbirzzleApkUrl=https://…` 指向任意自建镜像
（原版 `.apk` 或包含它的 `.zip` 都行）。

素材最终落在 `app/build/generated/birzzleAssets/`，不会入库，版权仍归 ENFEEL，见 [NOTICE.md](NOTICE.md)。

## 目录结构

```
app/src/main/java/com/birzzle/remake/
├─ MainActivity.java     Activity + 全屏 GLSurfaceView
├─ GameView.java         触摸桥接
├─ GameRenderer.java     场景切换、640×960 letterbox 视口、60fps 上限
├─ Gfx.java              批量 GLES2 精灵渲染（tint/翻转/XY 缩放/加法混合）
├─ PlistAtlas.java       cocos2d plist 解析 + 图集纹理上传
├─ Textures.java         独立 PNG 加载、1×1 白纹理
├─ Assets.java           图集 / 纹理缓存
├─ Region.java           单个精灵帧（uv + 原始尺寸）
├─ Scene.java            enter / update / draw / onTouch
├─ MenuScene.java        主菜单
├─ PandoraScene.java     Pandora + Classic 规则与绘制
└─ Audio.java            MediaPlayer BGM + SoundPool 音效

gradle/birzzle-assets.gradle   下载官方 APK 并抽出 Images/ + Sounds/
docs/screenshots/              README 用图
```

### 棋盘模型

棋盘不是 `int[][]`，而是 `Bird[][]` 对象。每只鸟同时持有**逻辑格**（`gx, gy`）和**独立的视觉位置**
（`x, y`），每帧用弹簧把视觉位置拉向逻辑格（K=720、D=26、1/120s 子步、限速 880px/s）。
所以下落、升行、交换、无效交换回弹共用同一条动画路径，永远不会瞬移。

消除是一个小状态机：`PH_CLEAR`（0.15s 放大 + 加法白闪）→ 列内压实 → `PH_FALL`（0.20s，鸟落稳就提前结束）
→ 判定下一层连锁。

## 设计决策

所有非显然的选择都写在 [`docs/adr/`](docs/adr/)：画布与帧循环、鸟的模型、消除流水线、升行节奏、HUD 尺寸、
素材获取、特效时序。改一个看起来莫名其妙的常量之前先读那里——它多半是量出来的。

开发时尽管写注释。源码已经清理过一轮（122 → 0），`./gradlew commentReport` 会显示之后又攒了多少，
需要时用 `delete-comment` 技能再扫一遍。这是节奏，不是规则（ADR 0001）。待办的重构在
[`docs/tech-debt.md`](docs/tech-debt.md)。

## Roadmap

大致按“离原版还差多少”排序：

1. **补完 Pandora**：BIRZZLE 字母进度条、金币总结页（现在复用 Classic 的结算面板）、关卡推进；
2. **补模式**：Ice Break（冰块 + 波浪）、Green Planet，目前菜单按钮点了没反应；
3. **特殊鸟**：原版 4/5 连有木鸟、炸弹、闪电、黑洞，现在只有火鸟；
4. **存档与外围**：`SharedPreferences` 存档、音效/音乐开关、RANK、商店、金币；
5. **还原度**：消除应该是白色放射星芒（现在是白雾+星星），结算页仍是占位；
6. **发布工程**：release 签名、去掉调试日志、3:2 平板真机验证。

## 和原版的已知差异

- 升行是**定时 + 密度自适应**。实测原版静置时棋盘完全不升行，这里是为了让 Classic 有可读的失败条件
  而做的设计，参数经过调校，但并不等同原版。
- 死局时先顶一行新鸟，顶两次仍无解才带动画重排；原版似乎根本不做重排。
- 只有 8 种鸟、1 种特殊鸟，没有字母/商店等外围系统。

## 参与

欢迎 issue 和 PR。目前最有价值的方向：对齐原版的节奏与特效、补完 Pandora 的 UI、补齐缺失的模式。
请保持**纯 Java + GLES2**，不要引入原生库——这样 64 位兼容性才不会丢。

需要参考素材时，请从你自己的原版游戏里截取，不要提交仓库里本来没有的素材。

## 许可

代码：[MIT](LICENSE)。原版美术/音频：© 2013 ENFEEL INC.，不在 MIT 范围内，见 [NOTICE.md](NOTICE.md)。
本项目为非商业性质的存档 / 移植项目。
