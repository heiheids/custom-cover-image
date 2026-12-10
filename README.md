# 自定义存档封面 / Custom Cover Image — Minecraft 1.21.11

本分支是 **Minecraft 1.21.11** 的源码，Fabric 与 NeoForge 各一份。模组版本 $modVersion。
This branch holds the **Minecraft 1.21.11** sources: one Fabric build and one NeoForge build. Mod version $modVersion.

完整介绍、指令与构建说明见 [main 分支的 README](https://github.com/heiheids/custom-cover-image/blob/main/README.md)。
Full description, commands and build notes: [README on main](https://github.com/heiheids/custom-cover-image/blob/main/README.md).

## 目录 / Layout

`
Fabric/1.21.11/      Fabric Loom 工程（标准 gradlew build）
NeoForge/1.21.11/    NeoForge 源码（javac 对运行时 jar 编译，再打 jar）
`

## 坐标 / Coordinates

| 项 | 值 |
|---|---|
| Minecraft | 1.21.11 |
| 模组版本 / mod version | $modVersion |
| Fabric Loader | $loader |
| Fabric API | $fapi |
| Fabric Loom | $loom |

## 构建 / Build

`ash
cd Fabric/1.21.11 && ./gradlew build   # Windows: gradlew.bat build
`

NeoForge 侧没有 Gradle 工程，用 javac 直接对着运行时 jar 编译（保证每个符号都真实存在），
再把 `src/main/resources` 一起打进 jar。各版本 classpath 需要的 jar 与命令见
[26.4 适配说明](https://github.com/heiheids/custom-cover-image/blob/mc-26.4/NOTES.md)（其它版本同理，只是版本号不同）。

产物命名：custom-cover-image-<加载器>-1.21.11-1.1.jar。

## 作者 / Author

黑山大叔 · <https://space.bilibili.com/19428259> · <https://github.com/heiheids>
