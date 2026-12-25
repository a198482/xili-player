# 喜力播放器（XiliPlayer）

基于 Kotlin + Jetpack Compose + Media3(ExoPlayer) 的 **Android TV 电视播放器**，
兼容 TVBox 配置协议（ac 格式 JSON），零内置源，纯空壳播放器。

设计参考 Koreplay（AGPL-3.0）的技术栈与产品形态，本工程为全新实现。

## 功能

- **点播**：TVBox 配置 → 站源 → 分类 → 片单 → 详情（多线路/选集）→ 播放；
  全站源聚合搜索（屏幕软键盘输入）；播放历史断点续播。
- **直播**：M3U / TXT(#genre#) 直播源；上下键换台、三位数字跳台、
  确定/菜单键呼出频道列表；同频道多源自动切换重试。
- **播放器**：左右键 ±10 秒快进退、确定暂停/继续、菜单键显隐控制条、自动隐藏。
- **TV 适配**：D-pad 焦点辉光动效、10-foot 布局、Leanback 启动横幅、
  遥控器软键盘、海报卡片、深绿影院主题。

## 云端构建 APK

本仓库配置了 GitHub Actions 自动编译（`.github/workflows/build.yml`）。
每次 push 到 main 分支自动出包：
- **Actions → 对应运行 → Artifacts → XiliPlayer-APK** 下载；
- 同时在 **Releases → v1.0.0** 发布 `app-debug.apk` 可直接下载。

## 本地构建

1. Android Studio → Open 本目录，等待 Gradle Sync；
2. 电视/盒子开启 ADB 调试并连接 → 运行 ▶，或 Build > Build APK。

## 使用

打开应用 → 左侧「设置」→ 用右侧键盘输入：
- 点播配置地址：任意 TVBox 单仓/多仓 JSON 地址；
- 直播源地址（可选）：M3U 或 TXT 直播源地址。
保存后回首页：「点播」选站源看片，「直播」选分组看直播，「搜索」聚合搜片。

## 遥控器按键

| 场景 | 按键 |
|---|---|
| 全局 | 方向键移动焦点（绿色辉光=焦点），确定选择 |
| 点播列表 | 左右切分类，确定进详情 |
| 播放中 | 左右快进退，确定暂停/继续，菜单键显隐控制条，返回先隐控制条再退出 |
| 直播 | 上下换台，数字键三位跳台（如 005），确定/菜单键频道列表 |

## 协议说明

点播兼容 TVBox `ac` 协议：`api?ac=list`、`api?ac=videolist&ids=`、`api?ac=list&wd=`，
解析 `vod_play_from$$$` / `vod_play_url` 线路选集格式，支持站点 `playUrl` 解析接口
与 `url|UA=xx&Referer=yy` 头信息约定。
