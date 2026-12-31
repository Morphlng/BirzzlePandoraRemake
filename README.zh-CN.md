# Birzzle Pandora 重制版

[English](README.md) | 简体中文

用**纯 Java + OpenGL ES 2.0** 从零重写《Birzzle Pandora》（ENFEEL，2013），让这款游戏能在现在的
Android 设备上重新跑起来。没有原生库、没有 NDK、没有反编译出来的引擎代码——只有一个小巧的精灵渲染器和
游戏规则，驱动原版的图集和音频。

| 主菜单 | Pandora | Classic（危险告警） |
|---|---|---|
| ![menu](docs/screenshots/menu.jpg) | ![pandora](docs/screenshots/pandora.jpg) | ![classic](docs/screenshots/classic.jpg) |

## 为什么要重写

本地 2.21 原版 APK 打包了 32 位 `armeabi` 库。旧目录下 `project` 的调试 APK
打包了 `armeabi-v7a` 库。两者都依赖能运行 32 位 ARM 代码的环境。

当前版本的应用代码以 Java 字节码打包，通过系统 GLES2 绘制，APK 内没有原生库。
目前已在 Android 11 x86 模拟器验证部分交互。纯 64 位手机和目标平板仍待真机验收。

## 当前进度

| 模块 | 状态 |
|---|---|
| GLES2 渲染、640×960 虚拟画布、图集与音频 | 已实现 |
| Classic 堆叠危险、Pandora 2:00 前台计时 | 已实现 |
| 抓取任意无阻挡鸟、投掷到其他列顶（搭积木）、连通消除、手动连击与按消除组推进的等级压力 | 已实现 |
| Pandora 六格收集、等级推进、金币结算 | 已实现 |
| Frost Waves 冰层波次、Canopy 多色生长 | 已实现 |
| 炸弹、火鸟、闪电、黑洞（原版道具帧，消除同色触发）和 Canopy 荆棘 | 已实现 |
| 本地排行、音效/震动开关（存档）、原版样式 Options（无登录/内购） | 已实现 |
| 签名配置与发布验证 | 已接入签名配置，待目标设备验收 |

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

### 验证与签名

`./gradlew checkBoardRules lintDebug assembleDebug` 运行规则回归、Android lint 和调试构建。
运行 `./gradlew check test lintDebug lintRelease assembleDebug assembleRelease` 可验证两个构建版本。
也可以在 Android Studio 中运行 `GameRegressionTest`，检查菜单交互、Classic 场景和棋盘规则。
如需签名 release，设置 `BIRZZLE_KEYSTORE`、`BIRZZLE_STORE_PASSWORD`、`BIRZZLE_KEY_ALIAS`、
`BIRZZLE_KEY_PASSWORD`，再运行 `./gradlew assembleRelease`。未设置时生成未签名包。
CI 只在仓库变量 `BIRZZLE_DISTRIBUTABLE_ASSETS` 为 `true` 时上传 APK，
请在素材得到外部分发许可后设置该变量。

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

项目镜像按 APK 的 SHA-256 校验。其他开关：`-PbirzzleSource=gitee|github` 指定镜像，`-PbirzzleApkUrl=https://…` 指向任意自建镜像
（原版 `.apk` 或包含它的 `.zip` 都行）。

素材最终落在 `app/build/generated/birzzleAssets/`，不会入库，版权仍归 ENFEEL，见 [NOTICE.md](NOTICE.md)。

## 目录结构

```
app/src/main/java/com/birzzle/remake/
├─ MainActivity.java     Activity + 全屏 GLSurfaceView
├─ GameView.java         触摸桥接
├─ GameRenderer.java     场景与 GL 生命周期、640×960 视口
├─ Gfx.java              GLES2 精灵绘制（tint/翻转/XY 缩放/加法混合）
├─ PlistAtlas.java       cocos2d plist 解析 + 图集纹理上传
├─ Textures.java         独立 PNG 加载、1×1 白纹理
├─ Assets.java           图集 / 纹理缓存
├─ Region.java           单个精灵帧（uv + 原始尺寸）
├─ Scene.java            enter / update / draw / onTouch
├─ MenuScene.java        主菜单与倾斜按钮的触控区域
├─ PauseMenu.java        Classic 暂停及存档入口
├─ ClassicMotion.java    消除数量、关卡标题和进度条动画
├─ BoardRules.java       可测试的棋盘规则、提示与道具效果
├─ ClassicRules.java     Classic 开局、投掷提示、难度与计分
├─ ClassicSave.java      Classic 暂停存档和恢复
├─ PandoraScene.java     共享对局场景与动画
├─ ProfileScene.java     设置、排行与原版样式 Options
└─ Audio.java            MediaPlayer BGM + SoundPool 音效

gradle/birzzle-assets.gradle   下载官方 APK 并抽出 Images/ + Sounds/
docs/screenshots/              README 用图
```

### 棋盘模型

棋盘不是 `int[][]`，而是 `Bird[][]` 对象。每只鸟同时持有**逻辑格**（`gx, gy`）和**独立的视觉位置**
（`x, y`），每帧用弹簧把视觉位置拉向逻辑格（K=720、D=26、1/120s 子步、限速 880px/s）。
下落、升行、投掷和无效投掷回弹共用同一条动画路径。

消除是一个小状态机：`PH_CLEAR`（0.15s 放大 + 加法白闪）→ 列内压实 → `PH_FALL`（落稳后推进，等待 0.20–0.36s）
→ 判定下一层连锁。

## 设计决策

所有非显然的选择都写在 [`docs/adr/`](docs/adr/)：画布与帧循环、鸟的模型、消除流水线、升行节奏、HUD 尺寸、
素材获取、特效时序。改一个看起来莫名其妙的常量之前先读那里——它多半是量出来的。

开发时尽管写注释。源码已经清理过一轮（122 → 0），`./gradlew commentReport` 会显示之后又攒了多少，
需要时用 `delete-comment` 技能再扫一遍。这是节奏，不是规则（ADR 0001）。待办的重构在
[`docs/tech-debt.md`](docs/tech-debt.md)。

## Roadmap

1. **Classic** 小鸟的上下左右只要有一个相邻空格就能抓取。首次上榜前，沿虚线把发光的小鸟拖到星星处。拖到另一列时，金色角框显示预计落点。遇到红叉时可改抓带角标的小鸟。三只同色相连后，趁抖动追加同色鸟可以生成道具。新局直接开始，读档时点 **CONTINUE** 继续上局。暂停菜单提供玩法帮助和保存退出。
2. **Pandora** 已接通六格收集，每集满一轮升一级。每枚字母 1 金币，每轮再奖 5 金币，结果保存后可重开或回菜单。
3. **模式及特殊棋子** Frost Waves 用 90 秒清完三波冰层。Canopy 用 90 秒消除至少 45 枚棋子且覆盖至少 5 种颜色。4、5、6、7 枚以上的连通组分别生成火鸟、横扫、棱镜和涡流。Canopy 荆棘可由相邻消除或范围效果移除。
4. **外围与表现** 已接入本地金币、分模式排行、音效与震动开关（持久化）和原版素材风格的 OPTIONS（SETTINGS / ABOUT）。登录、SNS、内购与主题商店已移除。Pandora 有独立结算页，消除加入白色放射粒子。
5. **发布待办** 在 64 位手机和目标 8.8 英寸 3:2 平板上验收，使用发布密钥验证签名，并确认外部分发使用的素材许可。

## 和原版的已知差异

- Classic 使用 **7 列 × 9 行**，开局 3 行、4 种颜色。前 3 关按参与消除的鸟数推进，第 4 关起沿用组数。录像依据见 [ADR 0012](docs/adr/0012-classic-recordings.md)。低密度时从底部补行，二级起显示预告行。棋盘稳定后，亮起的小鸟会在倒计时结束时落下，暗色小鸟本轮跳过。满列上方的预告鸟保留。暂停菜单中点击重新开始即可重开，从存档入口选择新游戏仍需确认。
- 单列到顶仍能继续操作。整盘剩余 5 格或更少时进入 4 秒救场，红色提示显示还需腾出的格数和剩余秒数。空位达到 6 格即可解除。数值是本项目的试调方案，见 [ADR 0011](docs/adr/0011-classic-play.md)。
- Pandora 仍是本项目的 6×6 计时玩法，尚未改成原版的 6×8 + 金币结算页。
- 新增挑战、字母进度、道具效果和排行榜使用本项目的独立设计；登录和内购不再实现。

## 参与

欢迎 issue 和 PR。欢迎补充设备验收和玩法回归用例。
请保持**纯 Java + GLES2**，不要引入原生库——这样 64 位兼容性才不会丢。

需要参考素材时，请从你自己的原版游戏里截取，不要提交仓库里本来没有的素材。

## 许可

代码：[MIT](LICENSE)。原版美术/音频：© 2013 ENFEEL INC.，不在 MIT 范围内，见 [NOTICE.md](NOTICE.md)。
本项目为非商业性质的存档 / 移植项目。
