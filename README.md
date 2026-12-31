# 一念木鱼 · YinianMuyu

用 JavaFX 做的透明桌面木鱼。平时安静待在桌角，敲一下会弹动，长按会冒出爱心。试试在左右两边交替敲四下，看看会游出什么。

<p align="center">
  <img src="assets/idle.png" width="235" alt="透明悬浮木鱼">
  <img src="assets/flower.png" width="235" alt="点小芽种出一朵花">
  <img src="assets/koi.png" width="235" alt="双鱼游互动">
</p>

## 直接打开

[下载 Windows x64 版](https://github.com/Robincheein/YinianMuyu/releases/latest/download/YinianMuyu-Windows-x64.zip) · [查看发布记录](https://github.com/Robincheein/YinianMuyu/releases) · [彩蛋手册（含剧透）](彩蛋手册.md)

解压完整的 ZIP 后，双击 `YinianMuyu/YinianMuyu.exe`。程序自带 Java 运行环境，移动时请保留整个文件夹。

## 怎么玩

| 操作 | 反应 |
| --- | --- |
| 轻点木鱼 | 木槌落下、木鱼弹动、功德飘字 |
| 连续敲击 | 连击提示、蹦跳、抖动、星星和不同吐槽 |
| 长按约 0.7 秒后松开 | 摸摸鱼，冒出小爱心；不增加敲击次数 |
| 按住拖动 | 搬家；拖动不会误计成敲击 |
| 停在木鱼上约一秒 | 临时显示累计、今日、连击和称号 |
| 右键 | 换皮肤、大小、置顶、静音、自在敲、今日签、收藏、设置和退出 |
| Ctrl + 滚轮 | 缩放木鱼，范围 100%—255% |
| 木鱼窗口获得焦点后按空格 | 敲击；不会监听其他软件里的打字 |
| 放着不敲一会儿 | 木鱼打盹，敲醒时有回应 |
| 出现小礼物时点礼物 | 拆开刚解锁的皮肤，直接穿上 |

新版 100% 是原来的最小尺寸，首次使用或升级时默认采用这个大小。手动缩放后会记住选择。语录固定为 16 像素，飘字为 20 像素。

第一次启动会短暂显示操作提示。菜单中的“皮肤、语录与设置…”打开一个独立小窗口，关闭它后桌面仍只留木鱼。

## 藏起来的内容

右键点“互动彩蛋”可查看 12 个线索。试试点眼睛，或者一左一右交替敲四次。已发现的动作可回放，回放不增加功德。

- 10 款皮肤：3 款直接可用，7 款随累计敲击解锁，每款有不同颜色和纹饰。
- 24 枚成就：累计次数、手动连击、清晨、深夜、相伴日期、收藏、换皮肤、心愿、发呆等。
- 80 条原创语录：每 10 次收集一句，集齐前不重复。右键可心藏刚才那句，也可在抽屉里管理。
- 15 组数字彩蛋：有惊喜对白、跳跃、闪现、流星或爱心。轻动效模式可以减少动画。
- 每日一签：同一天固定。
- 心愿便笺：在设置中保存最多 60 字的心愿。
- 自在敲：108 次后解锁，0.5—5 秒一次。会积累计数，但不增加手动连击；重启后默认暂停。

完整解锁数字放在 [彩蛋手册.md](彩蛋手册.md)，想留着惊喜可以晚点看。

## 存档

默认位置：`%LOCALAPPDATA%\YinianMuyu\progress.properties`。敲击后约 0.7 秒保存，持续敲击时至少每 10 秒保存一次，正常退出时再次保存。设置、窗口位置和大小也会记住。今日次数按本机日期归零，累计次数保留。

设置中可导出存档。恢复时先退出木鱼，备份当前文件，再用备份替换 `progress.properties`。`instance.lock` 是运行锁，无需备份。

## 编译源码

使用 **JDK 25 + JavaFX SDK 25**。脚本会识别本机 `D:\ElseEnv\javafx-sdk-25`，也可以设置 `JAVAFX_HOME` 或传入 SDK 路径。

```powershell
.\build.ps1 -Task Run -JavaFxHome 'D:\SDK\javafx-sdk-25'
.\build.ps1 -Task Test
.\build.ps1 -Task Package -Destination '.\dist'
```

双击 `启动开发版.cmd` 也可运行。Maven 可执行 `mvn javafx:run`，首次需要下载依赖；交付版使用本机 SDK 构建。

测试覆盖计数、解锁边界、不重复语录、日期切换、存档、异常配置和保存失败。UI 检查使用独立空目录运行：

```powershell
# 先执行 .\build.ps1 -Task Build
java '--enable-native-access=javafx.graphics,ALL-UNNAMED' `
  --module-path "$env:JAVAFX_HOME\lib" --add-modules javafx.controls,javafx.swing `
  '-Dmuyu.dataDir=build/ui-test-data' '-Dmuyu.screenshots=build/ui-screenshots' `
  -jar build/package-input/yinian-muyu.jar --smoke-test
```

检查会触发鼠标和键盘事件，验证长按和拖动不加次数、敲击解锁、收藏、换肤、自动敲击及存档，并输出 11 张截图。只有额外指定 `--native-probe` 才会创建本应用的测试窗口，临时移动鼠标，检查透明区穿透和木鱼轮廓命中，最后恢复鼠标位置。无法访问系统鼠标的会话会明确报告 `NATIVE_UI_SKIPPED`，不会把它当作已通过。

Windows 下通过 Java 25 FFM 调用本程序自身窗口的样式接口，按木鱼轮廓、礼物和小道具区域切换鼠标穿透。不安装驱动，不捕获全局键盘。非 Windows 系统使用 JavaFX 透明窗口，原生穿透适配不启用。

运行 `java tools/MakeIcon.java` 可重新生成 `assets/muyu.ico` 和窗口图标。`Secrets.java` 负责识别手势，`Doodles.java` 绘制互动小物件。

入口是 `MuyuApp.java`，交互特效在 `PetEffects.java`，绘制在 `MuyuView.java`，规则与存档在 `MuyuState.java`，皮肤、语录和成就在 `Catalog.java`，音效由 `KnockSound.java` 本地合成。音频设备不可用时可以继续无声使用。

电子木鱼仅供放松娱乐，功德为游戏计数。
