# 自定义存档封面 / Custom Cover Image

一个 Minecraft 客户端模组：在单人存档里输入两次 `/cci`，就把当时的游戏画面做成这个存档的封面。

A Minecraft client-side mod: run `/cci` twice in a single-player world and the current view becomes the save's cover image.

---

## 中文

### 这是什么

Minecraft 存档列表里的图标（`icon.png`）默认很单调。这个模组让你**直接在游戏里**给存档拍封面：

1. 进入单人存档，输入 `/cci` —— 屏幕中央出现 **480×480 取景框**，可以自由调整视角；
2. 摆好画面，**再输入一次 `/cci`** —— 自动截图、面积平均缩放到 **64×64**，写入当前存档的 `icon.png`；
3. 截图完成后取景框才关闭；中途反悔用 `/cci cancel`。

### 特点

- **两次 `/cci` 的开关式流程**，取景框默认不显示；
- 取景框按**物理像素**定位，和裁切区域严格一致，框线画在裁切区之外，**不会拍进封面**；
- 用**面积平均**（box filter）缩放，不是隔点采样，缩到 64×64 也不会有锯齿；
- 截图瞬间临时隐藏 HUD（准星/快捷栏/聊天不进入画面），拍完自动还原玩家原来的 F1 状态；
- **按 F1 隐藏 HUD 时取景框依然显示**，直到截图完成才退出（Mixin 注入 `Hud.extractRenderState`）；
- **中英双语**：跟随游戏语言自动切换，也可在「选项 → 语言」手动切；
- 仅客户端，服务器不用装。

### 适用版本

每个 Minecraft 版本一个分支，分支里同时含 **Fabric** 与 **NeoForge** 两份源码：

| 分支 | Minecraft | 模组版本 |
|---|---|---|
| `mc-1.21.1` | 1.21.1 | 1.1 |
| `mc-1.21.11` | 1.21.11 | 1.1 |
| `mc-26.1` | 26.1 | 1.1 |
| `mc-26.2` | 26.2 | 1.1 |
| `mc-26.3` | 26.3 | 1.1 |
| `mc-26.4` | 26.4 | 1.1.2 |
| `mc-26.4.1` | 26.4.1 | 1.1.2 |

产物命名：`custom-cover-image-<加载器>-<游戏版本>-<模组版本>.jar`。

### 指令

| 指令 | 作用 |
|---|---|
| `/cci` | 第一次：打开取景框；第二次：截图并存为封面 |
| `/cci cancel` | 取消取景，不截图 |

### 注意

- **只能在单人存档使用**，多人服务器上拿不到存档目录；
- 会**直接覆盖**存档目录下的 `icon.png`，重要存档请先备份；
- 游戏重启后取景模式重置为关闭。

---

## English

### What it is

The world icon in Minecraft's single-player list is boring by default. This mod lets you **shoot a cover in-game**:

1. Enter a single-player world, run `/cci` — a **480×480 viewfinder** appears in the centre;
2. Frame your shot, run `/cci` again — the view is captured, scaled to **64×64** with area averaging, and written to the save's `icon.png`;
3. The viewfinder closes only after the capture finishes. Changed your mind? `/cci cancel`.

### Highlights

- Two-step **toggle** flow; the viewfinder is hidden by default;
- The viewfinder is laid out in **physical pixels** so it matches the crop exactly; its lines are drawn outside the crop and **never end up in the picture**;
- Downscaling uses **area averaging** (box filter), not point sampling — no jaggies at 64×64;
- HUD is hidden for the instant of the capture (crosshair/hotbar/chat stay out of the shot) and restored afterwards, including your own F1 state;
- **The viewfinder stays visible while the HUD is hidden with F1**, until the capture completes (mixin into `Hud.extractRenderState`);
- **Bilingual** (Chinese/English) via language files, follows the game language;
- Client-side only — nothing to install on servers.

### Versions

One branch per Minecraft version; each branch holds **both** Fabric and NeoForge sources (see the table above).

### Commands

| Command | Effect |
|---|---|
| `/cci` | 1st: open the viewfinder; 2nd: capture and save the cover |
| `/cci cancel` | Leave aiming mode without capturing |

### Notes

- **Single-player only** — the save directory is unavailable on servers;
- It **overwrites** `icon.png` in the save folder; back up important worlds first;
- Aiming mode resets to off after restarting the game.

---

## 构建 / Building

**Fabric**（Loom 工程，需要对应 JDK）：

```bash
cd Fabric/<mc-version>
./gradlew build      # Windows: gradlew.bat build
```

**NeoForge**（源码直接用 javac 对运行时 jar 编译，再打包）：

```bash
javac --release <21|25> -encoding UTF-8 -cp <游戏客户端 jar;neoforge universal;loader;bus;mergetool;brigadier;slf4j> -d build/classes $(find src/main/java -name '*.java')
cp -r src/main/resources/* build/classes/
jar cf custom-cover-image-neoforge-<mc-version>-<mod-version>.jar -C build/classes .
```

各分支的 README 里有该版本的准确坐标与命令。

## 作者 / Author

- 作者：**黑山大叔**
- 主页：<https://space.bilibili.com/19428259>
- GitHub：<https://github.com/heiheids>

## 许可 / License

CC0-1.0，见 [LICENSE](LICENSE)。
