# Meteor Client 26.2 Modified

基于 [Meteor Client](https://github.com/MeteorDevelopment/meteor-client) 26.2 的修改版。

## 修改内容

### UI 界面
- 自定义可拖拽玻璃面板（WPanel），点空白处即可拖动
- 品牌标题改为 "Meteor"，去掉原版紫色标题栏
- 标签页：Modules / Settings / Gui / HUD / Friends / Macros
- 左侧分类栏仅在 Modules 标签时显示
- 模块 5 列布局，间距增大
- 玩家名显示在面板底部左侧
- 搜索功能（Ctrl+F）
- 宏创建功能（EditMacroScreen）

### 主题
- GUI 缩放默认 2.5x
- 窗口标题栏改用深色背景（去除紫色条）

### 功能修复
- Scaffold：当 Keep Y 开启时自动禁用 Fast Tower，防止飞天

### 其他
- 作者列表添加 SrSlender

## 安装

1. 下载 `meteor-client-26.2-v3.jar`
2. 放入 Minecraft 的 `mods` 文件夹
3. 需要 Fabric Loader 0.19.3+ 和 Minecraft 26.2

## 源码

修改的源码在 `src/` 目录下：
- `NeverloseMainScreen.java` — 主界面
- `GuiTheme.java` — 主题入口
- `WMeteorWindow.java` — 窗口样式
- `MeteorGuiTheme.java` — 缩放设置

## 许可证

GPL-3.0 — 继承自 Meteor Client
