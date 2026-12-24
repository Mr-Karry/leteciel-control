# LETECIEL Control — Material 3 Expressive 重制版

面向 LETECIEL 魔笛（MAGIC FLUTE）/ 使魔（MAGIVANT）USB 解码耳放的本地控制台。
原始 APK（`com.fantasy.usbcontroller` v1.0）是典型的 Android View 单体应用，
本工程用 **Jetpack Compose + Material 3 Expressive 设计语言**重写界面，同时**逐字节保留原厂 USB 协议**，
并修掉原版中若干会影响使用的缺陷。

| | 原版 | 本版 |
| --- | --- | --- |
| 包名 / 版本 | `com.fantasy.usbcontroller` 1.0 | `com.leteciel.control` 1.1.1 |
| 界面栈 | XML + ViewBinding + DataBinding | Compose + Material3 |
| 体积（APK） | 13.2 MB | 1.48 MB（release，R8） |
| 权限 | USB + 自定义 signature 权限 | 仅 `USB_PERMISSION` |
| 网络 / 统计 | 无 | 无（同样完全离线） |
| 可用控制项 | 音量、平衡、滤波、增益 | 同左 + DAC 模式、LED、DEPOP、HVC 全部可见可点 |
| 色彩 | 固定配色 + 阴影分层 | 品牌紫 / **壁纸动态取色（Monet，Android 12+）** 可切换，层级改用 `surfaceContainer*` 色阶 |
| 设备形象 | 原厂立绘图标（`sn.png` / `-x.png`） | debug 保留原厂立绘（魔笛 `sn.png`、使魔 `-x.png`）；**release 无立绘**，改用官网产品实物图 |
| 动效 | 基本无 | 折叠标题、按钮组、按压回弹统一 spring |

## 截图

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/41_flute_brand_light.png" width="240" alt="魔笛连接态"><br><sub>连接 · 魔笛（sn.png）</sub></td>
    <td align="center"><img src="docs/screenshots/42_magivant_light.png" width="240" alt="使魔连接态"><br><sub>连接 · 使魔（-x.png）</sub></td>
    <td align="center"><img src="docs/screenshots/20_light_empty.png" width="240" alt="未连接空态"><br><sub>未连接</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/43_flute_dynamic_dark.png" width="240" alt="深色动态取色"><br><sub>深色 · 动态取色</sub></td>
    <td align="center"><img src="docs/screenshots/22_light_filters.png" width="240" alt="数字滤波器"><br><sub>数字滤波器</sub></td>
    <td align="center"><img src="docs/screenshots/23_light_advanced.png" width="240" alt="高级设置"><br><sub>高级设置</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/25_dark_settings.png" width="240" alt="设置面板"><br><sub>设置面板</sub></td>
    <td align="center"><img src="docs/screenshots/37_dynamic_light.png" width="240" alt="动态取色浅色"><br><sub>动态取色 · 浅色</sub></td>
    <td></td>
  </tr>
</table>

> 截图取自 Android 15（API 35）模拟器上的 debug 构建（连接态 hero 为原厂立绘），系统语言中文；`values-en` 提供完整英文文案。
> 模拟器壁纸偏蓝，因此动态取色一栏呈蓝灰调；换壁纸后主色会随之改变。release 构建的 hero 改用官方实物产品图，见下。

## Material 3 Expressive 的落点

Material 3 Expressive 不是一套现成组件，而是一组表达方式。本工程在 **material3 1.4.0**（Compose BOM 2025.10.00）的基础上手工实现——官方 expressive 主题与动效 API（`MaterialExpressiveTheme` / `MotionScheme.expressive()` / emphasized 字阶）在 1.4.0 里仍是 internal，而完整 expressive 组件的 1.5.0 要求 compileSdk 37 + AGP 9.1，因此这里用“公开 token + 自绘组件”的方式落地：

1. **排版层级（Typographic scale）**
   - 品牌词标 `LETECIEL` 用 display 级字重 + 5sp 字距，充当视觉锚点；
   - 音量数字用 76sp Black 展示字（displayLarge），是全屏唯一的"巨大"元素；
   - 分区用 `labelLarge` 全大写 + 2sp 字距的 overline（SOUND / ADVANCED）与 32sp 标题形成节奏差。
2. **形状与容器（Shape & containment）**
   - 主卡片 28dp 大圆角、胶囊按钮、独立小圆角（10/14/20/28/36dp）构成 ExpressiveShapes；
   - 选中态不用"描边+色块"两套语言，而是 `primaryContainer` 填充 + 2dp `primary` 描边 + 勾选动画三件套。
3. **色彩（Color roles）**
   - 主色 `#5B3DF5`（紫）/ 深色 `#C8BFFF`；辅助色薄荷 `#00B3A4`、强调色珊瑚 `#FF6B57`（演示模式、错误）；
   - hero 卡使用 `#E9E1FF → #FDFBFF`（浅）/ `#2A1F63 → #1A1526`（深）的渐变，作为"设备存在感"的底。
4. **动态取色（Dynamic colour / Monet）**
   - Android 12+ 通过 `dynamicLightColorScheme()` / `dynamicDarkColorScheme()` 从壁纸提取 `primary / container / tertiary`，
     默认开启，设置面板里可一键关闭回品牌紫（`dynamic_color` 偏好持久化）；
   - hero 渐变不再写死紫色，而是 `lerp(primaryContainer, surface)` 推导，所以动态色与品牌色**共用同一套结构**：
     容器色 → 表面色的纵向过渡、同样的描边与选中态；
   - 状态色保留语义：演示模式恒为珊瑚、已连接恒为薄荷，不随壁纸漂移，避免"颜色变了就认不出状态"；
   - 低于 Android 12 的设备自动隐藏开关并显示说明文案（`dynamic_color_unavailable`）。
5. **动效（Motion）**
   - 所有可按元素统一 `pressScale`（spring，0.965，stiffness 中低）；
   - 滑块、分段控件、勾选、状态胶囊脉冲都基于 `animate*AsState`，时长 200–420ms，带 spring 回弹；
   - 滑块指针支持"按下即定位 + 拖动"，无惯性延迟。
6. **设备形象：debug 原厂立绘，release 实物产品图**
   - 连接成功时 hero 的设备形象默认为原厂角色立绘：魔笛 = 原 APK 的 `res/sn.png`，使魔 = `res/-x.png`（各 280×280），
     以圆形裁切 + 1.5dp 主色描边 + 径向光晕呈现，使魔用 `tertiary` 珊瑚色描边以区分；
   - 未连接/未知设备仍显示自绘 USB 小尾巴插画，避免空态出现"不认识的人物"；
   - 原图放在 `origin_icons/`，`app/src/main/res/drawable-nodpi/` 下为 `portrait_magic_flute.png`、`portrait_magivant.png`，只在 **debug** 构建中使用；
   - **release 构建不包含立绘**：`app/src/release/res/drawable-nodpi/` 用同名资源覆盖为官网产品图库的实物照片
     （魔笛 [flute-1.jpg](https://leteciel.com/images/gallery/flute-1.jpg)、使魔 [shima-4.jpg](https://leteciel.com/images/gallery/shima-4.jpg)，
     来源页 [魔笛](https://leteciel.com/products/flute/)、[使魔](https://leteciel.com/products/shima/)）。照片已居中重排为 512×512 PNG，
     圆形裁切下仍能完整展示机身；打包时资源压缩保证发布 APK 里只保留实物图这一份；
   - 立绘与产品照片版权均归原厂所有，本工程仅做界面重制的本地使用，不随工程对外分发。
7. **控件：标准 M3 Slider**
   - 音量与声道平衡都改为 Material 3 标准 `Slider`（`SimpleSlider` 封装）：圆角轨道 + 竖向胶囊滑块，符合系统手感与可达性；
   - 平衡条用"居中填充"：轨道始终铺满，激活段从中心向当前方向延伸，`0` 位有中线刻度；
   - 步进在回调里取整（音量 0–60，平衡 −200…+200 且 ±8 内吸附到居中），因此拖动是连续手感、写入是离散值。
8. **设备插画与自绘图标**
   - `DeviceArt` 用 Canvas 画 USB 小尾巴（渐变机身 + 线缆 + 屏幕/按键 + 径向光晕），浅/深色自动换色；
   - 界面图标全部是 24×24 手绘 outline path（`Glyph` 枚举），不引入 material-icons-extended。
9. **应用图标（矢量 + 主题图标）**
   - 启动器图标由提供的 LETECIEL 字标 `tools/logo.png` 自动描摹成矢量：`tools/trace_logo.py` 抽出闭合轮廓，
     `tools/make_icons.py` 生成 `drawable/ic_launcher_foreground.xml`（108dp viewport，字标宽 58dp，`fillType="evenOdd"`）；
   - 非动态取色时是**白底黑字**（`ic_launcher_background = #FFFFFF`）；
   - Android 13+ 提供 `drawable/ic_launcher_monochrome.xml` 与 `mipmap-anydpi-v33` 的自适应图标，
     开启"主题图标"后由系统按壁纸取色重绘，即随动态取色变化；
   - API 24/25 没有自适应图标，回退到 `mipmap-*dpi/ic_launcher.png`（同样白底黑字，脚本按密度生成）。

10. **可读性与可达性**
   - 触控目标 ≥ 46dp；对比度按 M3 角色取值（正文 onSurface、辅助 onSurfaceVariant）；
   - 状态胶囊同时用颜色 + 圆点脉冲 + 文案表达，不单纯依赖颜色；
   - 数字、开关、分段控件都带 `contentDescription`。

## 1.1.1 更新：release 无立绘版

- 保留立绘：`app/src/main/res/drawable-nodpi/` 与原厂立绘原图不动，**debug 构建外观与 1.1.0 一致**；
- 对外发布的 **release 构建不含立绘**：`app/src/release/res/drawable-nodpi/` 用同名资源覆盖为官网产品图库的实物照片
  （魔笛 `flute-1.jpg`、使魔 `shima-4.jpg`，居中重排为 512×512 PNG），连接态 hero 改显示设备实物图；
- 资源合并同名覆盖 + R8 资源压缩，发布 APK 内只保留实物图一份；其余界面与 USB 协议无改动。

## 这次 M3 Expressive 重制做了什么（1.1.0）

- **色板（Color roles）**：补齐 `surfaceContainerLowest…Highest`、`surfaceBright/Dim`、`primaryFixed` 系列。
  层级不再靠阴影，而靠色阶：页面 `surface` → 卡片 `surfaceContainerHigh` → 次级块 `surfaceContainerHighest`；
  hero 用 `primaryContainer → surface` 的纵向渐变承载"设备存在感"。
- **形状（Shape）**：`ExpressiveCorners` = hero 36dp / card 28dp / tile 22dp / chip 14dp，并映射到 M3 `Shapes` 的 8/12/16/24/32。
- **排版（Type）**：displayLarge 78sp Black 仍是唯一的"巨大数字"；`SOUND` / `ADVANCED` overline + 30sp 标题形成节奏。
  顶部词标随滚动折叠（位移 + 0.88 缩放 + 字距 5→3.4sp 收拢），列表滚过 190px 后完成。
- **按钮组（Button group）**：主题选择、增益、LED 三处改为"分离式 pill 按钮组"——
  选中项 `primary` 填充 + 勾选图标 + spring 颜色过渡，未选中项 `surface` 填充 + 1dp `outlineVariant` 描边。
- **动效（Motion）**：状态胶囊圆点脉冲（850ms）、所有可按元素 `pressScale`（spring 0.965）、
  颜色与选中态统一 `spring(dampingRatio = 0.7f, stiffness = MediumLow)`，勾选图标用 `expandHorizontally` 展开。
- **自适应（Adaptive）**：内容 `widthIn(max = 560.dp)` 居中，平板/折叠屏不再把卡片拉成一条。

## 功能与协议映射

USB 帧固定 7 字节：`[0xC1, 0xA7, CMD, P1, P2, P3, SUM]`，`SUM = 前 6 字节无符号和 & 0xFF`。
OUT 走 `bmRequestType=0x43 / bRequest=0xA0 / wIndex=0x09A0`，7 字节、超时 3s；
间隔 8ms 后 IN 读 `0xC3 / 0xA1 / 0x09A0` 7 字节应答。与原版完全一致。

| 能力 | 命令 | 负载 | 回读 |
| --- | --- | --- | --- |
| 增益（低/高） | `0x02` | `P1 = 0/1` | `0xA3` 的 b[4] |
| 数字滤波器 | `0x01` | `P1 = 0..4` | `0xA3` 的 b[3] |
| 音量 | `0x04` | `P1 = 音量码表[0..60]` | `0xA2` 的 b[3] |
| 声道平衡 | `0x05` | 左：`P1=0,P2=|v|`；右：`P1=v,P2=0` | `0xA2` 的 b[4]/b[5] |
| LED | `0x06` | `P1 = 0 常亮 / 1 关不记住 / 2 关并记住` | `0xA3` 的 b[5] |
| DEPOP | `0x07` | `P1 = 0/1` | `0xA3` 的 b[6] |
| DAC 模式 | `0x08` | `P1 = 0 Class AB / 1 Class H` | `0xA4` 的 b[3] |
| HVC | `0x09` | `P1 = 0/1` | `0xA4` 的 b[4] |

读命令：`0xA0` 版本（b[3..5] 十进制拼 `x.y.z`）、`0xA2` 音量/平衡、`0xA3` 滤波/增益/LED/DEPOP、`0xA4` DAC/HVC。
音量码表 61 项（0 = `0xFF` … 60 = `0x00`），来自原版 `appVolumeIntList`，0 与 1 之间码值间隔不等，故滑块值→码值必须查表而非线性换算。

设备识别：`VID 0x2FC6`，`PID 0xF13A`（魔笛）/`0xF13B`（使魔）；产品名含 `FLUTE` / `MAGIVANT` 决定展示名与插画。

## 相对原版修复的问题

| # | 原版问题 | 本版做法 |
| --- | --- | --- |
| 1 | USB I/O 跑在 `Dispatchers.Main` 上，500ms 轮询 + 3s 超时 → 卡顿/ANR | 全部 I/O 在 `Dispatchers.IO.limitedParallelism(1)` + `Mutex` 串行；界面只在主线程收 `StateFlow` |
| 2 | `initData()` 先 `getDevice()`（失败即 `finish()`）再注册广播，`onDestroy` 里 `unregisterReceiver` 抛 `IllegalArgumentException` | 接收器在 `onStart/onStop` 成对注册/注销，并用 `ContextCompat.registerReceiver + RECEIVER_NOT_EXPORTED` |
| 3 | `openDevice()` 返回 null 时不判空 → NPE | `UsbController.transact()` 全链路 null/异常兜底，失败返回 null 并由上层自愈 |
| 4 | 未检测到设备直接 `finish()` 退出 | 保留界面，给出空态、重新扫描与"界面预览"（演示模式） |
| 5 | 版本号用 `%02x` 拼十六进制（`01.03.0a` 之类） | 按字节十进制拼 `1.0.3` |
| 6 | DAC/LED/DEPOP/独立音量控制 4 组 UI 在布局里 `GONE` 且全工程无 `setVisibility`，功能等于被藏起来 | 全部做成可见卡片（高级分区），并附解释文案 |
| 7 | `getSamplingRate()` 发出命令但应答被丢弃（`0xA1` 分支直接 return），采样率永远不显示 | 删除死命令，避免无意义 USB 往返 |
| 8 | 每条命令 `openDevice`/`close` 一次，且 500ms 轮询 2 次往返 | 轮询降到 1.2s；音量拖动走 `CONFLATED` 通道 + 45ms 去抖，一条命令一次往返，失败 3 次才判定掉线 |
| 9 | 设置项变更后立即把整屏状态置错误 | 单次写失败只提示一次，状态由轮询结果决定（避免误报） |
| 10 | 蓝牙/提示条被导航栏遮挡、空态大面积留白 | 统一 `WindowInsets` 处理，空态补三条特性说明卡 |

## 工程结构

```
app/src/main/java/com/leteciel/control/
├── MainActivity.kt            // 权限广播、边到边、Compose 入口
├── ControlViewModel.kt        // 状态机、串行 I/O、轮询、去抖、演示模式、主题偏好
├── usb/
│   ├── UsbProtocol.kt         // 帧/命令/码表/应答解析（纯函数，可单测）
│   └── UsbController.kt       // UsbManager 封装：枚举、权限、一次事务
└── ui/
    ├── theme/Theme.kt         // 调色板、形状、字体、ExpressiveTheme
    ├── Icons.kt               // 24×24 手绘 outline 图标
    ├── Components.kt          // 卡片/胶囊/分段/选择卡/开关行/波形推子/设备插画
    └── HomeScreen.kt          // 单页滚动布局 + 设置底部抽屉
```

- 状态：`ControlUiState`（连接态、产品、固件、音量、平衡、滤波、增益、DAC、LED、DEPOP、HVC、演示、主题）。
- 线程模型：UI 线程只消费 `StateFlow`；`io` 单并发调度器保证帧不乱序；`volumeChannel(CONFLATED)` 只保留最后一次拖动。
- 无第三方网络/统计依赖；`allowBackup=false`。

## 构建与运行

环境：JDK 17、Android SDK 35（build-tools 35.0.0）、Gradle 8.9（wrapper）。

```bash
# debug
./gradlew :app:assembleDebug
# release（R8 + 资源压缩，使用 debug 签名便于直接安装）
./gradlew :app:assembleRelease
```

产物：
- `app/build/outputs/apk/debug/app-debug.apk`（11.7 MB，保留原厂立绘）
- `app/build/outputs/apk/release/app-release.apk`（1.48 MB，实物产品图，无立绘）

离线构建要点（本机网络受限时）：`gradle.properties` 中 `kotlin.incremental=false`、
`kotlin.compiler.execution.strategy=in-process`，依赖全部来自本地 Gradle 缓存；构建需对 `~/.gradle` 有写权限。

## 已验证

- Android 15（API 35）模拟器：浅色/深色、中文/英文、演示模式、设置面板、滤波/高级滚动区均正常渲染；
- release（R8）版本安装启动正常，控件与状态流无差异；
- 校验：帧校验和、音量查表、平衡左右编码、版本号解析均与原版 smali 逐行对齐（见 `usb/UsbProtocol.kt`）。
- 1.1.1 资源校验：release APK 的 `drawable/portrait_magic_flute`、`drawable/portrait_magivant` 指向 512×512 官网实物图（与 `app/src/release/res` 的 PNG 字节一致），APK 内无 280×280 立绘；debug APK 内两枚资源仍与 `origin_icons/` 原厂立绘字节一致。

## 已知限制

- 需要真实硬件才能验证写命令的最终效果；模拟器只能验证界面、状态机与演示模式。
- 演示模式仅用于界面预览，不产生任何 USB 流量；设置在设置面板内可关闭。
- 原版固件不回传采样率，本版不展示该项。
