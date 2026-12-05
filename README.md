# 新影视 (NewYingShi)

面向 Android TV / 电视盒子的**开源空壳聚合播放器**。

## 定位

- **只做壳**：App 不内置、不存储、不分发任何影视或直播内容。
- **用户自带接口**：所有站点配置由用户自行提供，须自行确认接口具备合法授权。
- **双内核**：FSPlayer 为主（对标影视仓 6.2.10 的播放能力），Media3 ExoPlayer 为备。
- **纯本地数据**：配置与观看历史仅存本机 `SharedPreferences`，无账号、无遥测、无云端上传。

## 功能（v0.1.0）

| 模块 | 实现 |
|---|---|
| 配置 | 输入 JSON 配置地址，解析站点列表（兼容 TVBox 通用 JSON 结构） |
| 浏览 | 分类筛选、海报列表、遥控器焦点导航 |
| 详情 | MacCMS 选集解析（`vod_play_from` / `vod_play_url`） |
| 播放 | FSPlayer / Media3 双内核，设置中切换 |
| 播放信息 | 分辨率 / 帧率 / 码率 / 编码 / 色彩 / 丢帧 / 状态浮层 |
| 历史 | 本地观看历史（最多 200 条） |

遥控器键位：确认 播放/暂停 · 左右 快进快退 10s · 上 播放信息 · 下 切换内核 · 返回 退出。

## 技术栈

Kotlin + 传统 XML 布局（无 Compose，与 6.2.10 一致）+ FSPlayer 1.1.2 + Media3 1.4.1。

选择依据：本次对影视仓 6.2.10 的逆向分析显示其技术栈为 Kotlin + XML + Media3 + FSPlayer。
其中 FSPlayer 为 LGPL-2.1-or-later 开源项目（github.com/debugly/fsplayer），非闭源，
可用于开源工程；因此内核选型与 6.2.10 保持一致，而非替换为纯 Media3。

## 构建

```bash
# 需 Android Studio / JDK 17 / Android SDK 35
./gradlew assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

## 授权边界

- 本项目自身代码：**Apache-2.0**
- FSPlayer：**LGPL-2.1-or-later**（动态依赖，详见 [NOTICE](NOTICE)）
- Media3 / OkHttp / Gson / Coil：Apache-2.0
- **不含**任何来自影视仓 / TVBoxOSC 的原始代码。二者为闭源或受上游授权约束的分支，
  本项目仅参考其公开协议格式与功能设计，未复制其源码。

## 目录结构

```
app/src/main/java/com/andyyang/newyingshi/
  data/     配置、站点、MacCMS 协议解析、历史存储
  player/   PlayerEngine 抽象、FSPlayer/Media3 实现、信息浮层
  ui/       首页、详情、播放、设置
```

## 状态

v0.1.0 为初始骨架。**尚未真机编译验证**（开发环境缺少 JDK / Android SDK）。
首次构建需核对 Gradle 依赖版本和 FSPlayer API 签名，详见 docs/。
