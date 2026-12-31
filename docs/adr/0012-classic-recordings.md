# 0012 — Classic 录像核对与回归棋盘

**状态**　2026-12-31。根据两次实玩校准，部分替代 [0011](0011-classic-play.md)。

## 核对方法

用已有 FFmpeg 解码并按视频展示时间戳定位。自制版 Birzzle Pandora(1).mp4 约 186.90 秒、30 fps，目标版 Classic-target.webm 约 120.34 秒、24 fps。以下时间从各自文件开头计，列号从左到右为 1–7。帧间隔约 33 或 42 毫秒，部分时间戳不均匀。音视频还可能有录制偏移。

自制版从已有第 3 关继续，取约 47–108 秒作为第 3 关操作窗口。目标版约 100 秒升到第 3 关，118.6 秒暂停。两者没有相同的随机种子或手势记录。优先比较单次动作的源列、落列、连通形状、消失与幸存格和稳定后的分数增量。回归用例手录可见棋盘并注入等效输入，无法从录屏还原触摸事件时间。

## 可核对的事件

| 时间（秒） | 录像现象 | 代码处理 |
| --- | --- | --- |
| 自制 54.13–55.20，目标 113.42–115.41 | 第 3 关，粉、蓝分别竖排三消，均加 200。目标从第 1 列橙鸟下抽蓝鸟到第 6 列。 | 保留普通三消及侧面可拾取规则。 |
| 目标 103.52–104.48 | 绿鸟悬在空中，第 1 列上方的鸟已开始填补空位。 | 拖离半格后对上方鸟预演下落，松手提交。取消保留原棋盘。半格是实现参数。 |
| 自制 49.57–51.13，目标 9.48–11.02、29.44–31.11 | 自制上排落下形成橙色四连，加 300。目标两次普通四连分别 800 → 1200、2700 → 3100，留在第 2、5 列。 | 首次四连加 400。两类触发方式不同，自动四连沿用相同基础分。 |
| 目标 115.62–117.25 | 第 3 关蓝色三消后，绿鸟从第 4 列移至第 6 列，L 形四连在第 7 列合成，43100 → 43700。 | 四连选择最高一行的最右格，再压实。该规则能解释上述三次合成，其他形状仍需验证。 |
| 目标 105.40–107.65 | 第 6 列橙色星爆。五只消失，四个 200，42100 → 42900，随后底部补行。 | 旧场景同棋盘移除五只，得到 42500。保留 3×3 范围，修正飘分与入账。 |
| 目标 24.67–26.50、37.91–40.00 | 第 1 关两次星爆，分别移除四只、六只，增加 2×400、5×300。 | 回归注入前序连锁数，分别检查 1900 → 2700、3300 → 4800。 |
| 目标 3.82–5.00、117.16–118.00 | 三行开局，两组三消同时抖动后各给 300。后段上排落下也有等待才消除。 | 自动三消补上 0.85 秒等待，保留投掷队列和连锁优先级。 |
| 目标 67.60–71.02、100.32–103.65，自制 107.90–110.50 | 目标升级条重置，木牌翻到 START 后离场，牌下仍能消除。自制旧牌更短，也更靠上。 | 复用已有 Classic 图集，标题约 3.45 秒，压实后即可升级。预告排下落后下一排推迟约 0.9 秒显示。 |

## 采用的近似与边界

- 前三关按命中鸟数推进，包括组成特殊鸟的格子。第 1 关累计约 48 只时接近满条，再消三只升级。第 2 关前三次三消共推进约 15%。根据条长和升级点取 50、60、60。第 3 关只有部分条长可测。第 4 关起保留原有组数表。前三关低于 21 只从底部补行，依据包括 20 只时补行和 21 只时保持。具体阈值、满条溢出和上排触发条件仍需独立验证。
- 三消按 100 × (本次累计组数 + 1) 计，四连取两倍。同波先累计组数。星爆的额外受击格各记一份。三消中星爆中心与主飘分格不同时，中心另记一份。该模型拟合三组独立星爆，密集重叠未逐格验证。五连以上或含其他类型道具的波次继续用旧分数曲线和倍率。
- 目标约 36.07 → 37.62 秒仍续连，4.76 → 6.59 秒已重置。以上一笔入账到下一次成组取 1.7 秒作为拟合值。滚动显示和飘分只影响画面，实际分数一次入账。
- 音频转为单声道 22050 Hz，按本地短音效波形做归一化互相关。目标 114.815 秒 Bird_remove(2) 约 0.96，115.833 秒 Bird_add 约 0.83，116.696 秒 Bird_removeitem 约 0.70。item_starbomb 在 25.38、38.51、106.69 秒重复出现，约 0.41–0.58。自制 55.22 秒 Bird_remove 约 0.97，59.00 秒 item_lighting 约 0.76。改用对应的现有样本。相关峰只辅助识别音效，无法确定混音、设备延迟和音量。未改背景音乐。
- 自制 50.0、63.8 秒可见受阻提示，170.1 秒可见满列退回。目标缺少可辨识的对应失败手势。保留墙壁、满列、落列容差和松手判定。没有足够样本确定甩投速度阈值、预告排周期、第 3 关新增颜色概率或高阶爆发范围。

## 验证与存档

ClassicSceneRegression 中 recordedClassic、recordedBursts、heldGap、levelDuringCascade 覆盖上述棋盘、撤销、跨级连锁及暂停恢复。部分检查使用合成棋盘。存档版本 4 复用倒计时字段区分自动与手动等待。读取版本 1–3 时按原关卡目标比例换算前三关进度，保留已有分数，剩余连锁时间上限为 1.7 秒。旧版本应用无法读取版本 4。

使用已缓存 Gradle、SDK 和已生成的本地资源执行下列任务。JVM 测试不渲染 GLES，也不播放 SoundPool。

```text
gradlew.bat --offline :app:checkBoardRules :app:testDebugUnitTest :app:assembleDebug :app:lintDebug -x :app:fetchAssets
```

## Follow-up on restart, falling rows and powers

The second pass uses target_gameplay.mp4 (192.1 s, 30 fps) and birzzle-original-playtest.webm (94.9 s, about 24 fps). Times below use each file's presentation timestamps. The MP4 decodes to silence. Frame times bound visible changes, with no independent record of touch events. Columns start at 1 on the left.

| MP4 time in seconds | Observation | Decision |
| --- | --- | --- |
| 5.93–8.17 | One press dismisses Pause. The tree moves down, the meadow is exposed around 6.8, and the new tree rises from about 7.3 to 8.1. | Allow 0.82 s for exit and 1.32 s for the gap and return. Hold simulation during that move. Keep the saved-game New Game confirmation and the failed-write recovery. |
| 31.83–34.27 | Orange star in column 3 triggers fire in 2 around 32.07. It reaches the floor around 32.4. Dark birds persist until about 33.5. Score goes from 3700 to 4600, holds, then reaches 5500. | Stagger star hits, move the flame about 0.16 s per cell, hold the burned sprites about 1.06 s after impact, then release smoke. For a star triple relaying to a single fire, count a second link and omit a separate relay award. The two rolls reflect one committed wave. |
| 49.60–49.77 and 51.73–52.37 | Lower green disappears first. Later a vertical blue triple including a star removes two pink neighbors. Score goes from 5900 to 7100. | Offset vertical triple releases by about one frame per row. Adjacent and diagonal hits start about 0.15 and 0.21 s after the star. Particle and label delays follow the hit. Retain the existing logical blast masks. |
| 65.87–69.2 and 154.07–157.2 | Gauge wraps and the wooden level sign enters while the board remains active. | Preserve live play under the title. Slide new previews into place. |
| 91.00, 101.03, 111.23, 121.50, 131.73, 141.97, 152.20 | Level two takes about 25 s to release its first preview. Later intervals are about 10.2 s. The earlier WebM shows the same pattern around 37, 62.47 and 72.97. | Count level-two time through matches and defer insertion to a safe boundary. A negative level-two timer stores the initial hold. Older nonnegative timers remain readable. Full columns retain their preview bird. Later levels retain their prior idle intervals. |
| 121.43–124.63 | Three adjacent pink previews separate without clearing. Right green and left pink fours show counts on successive frames around 121.83–121.90. Two triples follow. Score goes from 18400 to 20600. | Arm each connected destination group on contact, without waiting for unrelated columns. Retain group offsets through the clear. Transient overlap in free flight has no demonstrated trigger. |

### Verification and limits

The scene checks replay equivalent boards at 30, 60 and 120 updates per second. They also exercise a checkpoint during the fire hold, full-column retention, the first level-two countdown across resume, and single-press restart including a failed deletion. Checkpoints project the compacted board once. Cosmetic offsets do not survive process death.

The debug APK ran on a new API 30 x86 emulator with separate storage. Android input drove menu selection, a triple, pause, restart, throws, save and quit, and process relaunch. For difficult events the test emulator received reconstructed checkpoints. Fire reached 5500, the blue star reached 7100, and the double-four cascade reached 20600. The blue-star checkpoint set progress to 45 of 50 to exercise the next title in the same clip. The target run levels up later. Two further throws after the fire took the game to 6900 and a relaunch restored that board.

A recording-free SurfaceFlinger sample around fire had 127 presentation timestamps, about 52.2 fps and a 33.3 ms 95th-percentile interval. Emulator capture itself drops frames. This does not establish device performance. The earlier WebM supports the black hole and fire sound order, but the silent MP4 and muted test emulator cannot validate perceived mix or latency. The timing constants, score model outside these boards, and unsupported midair matches remain open to more evidence.

## 续连和分列下落复核

本节更新前文五至七连计分、合成位置、长特效期间的连击计时及重力表现。

- target_gameplay.mp4 8.17–11.73 秒，三行自上而下为 `2022102 / 1010002 / 0002322`。一组五连、两组四连同波出现，三个飘分为 1600、800、800，下一组橙色三连再加 500，累计 3700。旧实现给首波 1100，仅累计一组。新实现按连通组数累计，五连记当次三连单位的 4 倍。火鸟合成在第 2 列。
- birzzle-original-playtest.webm 4.45–6.30 秒，六连、七连合成后分别留在第 2、7 列。可见 2100 和 3600，合计 5700。以同波两组、每单位 300 推算六连和七连为 7 和 12 倍。四至七连采用最上排最右格。其他形状、八连以上、复杂道具叠加无法由这两个样本完全确定。
- target_gameplay.mp4 9.37–9.53 秒，左侧已在下落，右侧仍有合成亮光。31.83–33.90 秒，左下被烧黑的鸟仍可见时，上方两只没有穿过它们。这些片段支持区分已消失的支撑和仍在场的支撑。没有画面能证明所有特效都有相同的释放阈值。
- 实现采用逐格判断。下方已消失、已投出或正在被拖离的鸟可以让出位置，未消失的支撑和新合成的特殊鸟仍占位。黑洞使用每只鸟的吸入进度。逻辑压实、下一波匹配和队列提交仍有固定顺序，存档继续记录压实后的棋盘。延迟效果超出普通 0.15 秒清除时长的部分补回连击窗口。这是手感调整，无法从录屏测出目标程序内部的倒计时。

### 回归与实机模拟

在 31.83 秒的棋盘上增加独立悬空列、投掷源和待凑对的鸟，构造压力测试。旧代码中，火焰期间松手的三消在队列出队后只加 200，合计 2600。修复后按第三段加 400，合计 2800。30、60、120 Hz 场景回归均验证了这笔得分、存档续玩、提前下落后的再次拾取、焦黑支撑和投掷源上方的补位。另测了黑洞尾声的拾取。第 59 号随机开局在 8 秒时两条路径仍在补行，存档对比沿用开局压力测试的 12 秒观察期。

独立 API 30 模拟器上的调试包通过 Android 触控重放。Classic-combo-gravity.mp4 约 2.10 秒，第 4 列紫鸟已下降，第 1 列的焦黑鸟仍在。2.91–3.10 秒将第 5 列白鸟拖至第 7 列，5.10 秒总分 2800。Classic-mixed-combo.mp4 约 3.86 秒到达 3700，后续随机补行与原片不同。两段均用专门准备的测试存档，用户原存档未参与。
