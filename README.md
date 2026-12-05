# 新影视 (NewYingShi)

面向 Android TV / 电视盒子的**开源空壳聚合播放器**。

## 定位

- **只做壳**：App 不内置、不存储、不分发任何影视或直播内容。
- **用户自带接口**：所有站点配置由用户自行提供，须自行确认接口具备合法授权。
- **双内核**：FSPlayer 为主，Media3 ExoPlayer 为备。
- **纯本地数据**：配置与观看历史仅存本机 `SharedPreferences`，无账号、无遥测、无云端上传。
- **协议范围**：仅支持 MacCMS 直接 JSON 接口；已兼容 TVBox 配置中的 `sites` / `lives` 字段，但 spider/JS 站点不在当前版本支持范围。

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

Kotlin + 传统 XML 布局（无 Compose，与 6.2.10 一致）+ FSPlayer 1.1.1 + Media3 1.4.1。

选择依据：本次对影视仓 6.2.10 的逆向分析显示其技术栈为 Kotlin + XML + Media3 + FSPlayer。
其中 FSPlayer 为 LGPL-2.1-or-later 开源项目（github.com/debugly/fsplayer），非闭源，
可用于开源工程；因此内核选型与 6.2.10 保持一致，而非替换为纯 Media3。

## 演示模式

未配置接口地址时自动进入演示模式，内置两条开放授权样片元数据（Sintel / Big Buck Bunny，来源 media.w3.org），可直接验证分类、详情、选集、播放、历史与双内核切换。配置自己的 MacCMS 地址后自动切换到用户配置。

## 构建与覆盖安装

```bash
# 本地构建（需 Android Studio / JDK 17 / Android SDK 35）
./gradlew assembleDebug
```

CI 产物：`app/build/outputs/apk/release/app-release.apk`（artifact 名称 `newyingshi-release`）。

### 覆盖安装保证

- 包名固定：`com.andyyang.newyingshi`。
- 签名固定：CI 从仓库内 `signing/ci-key.pem` + `signing/ci-cert.pem` 生成 PKCS12 密钥，
  `app/build.gradle.kts` 对 debug / release 均使用该签名。
- 版本号递增：`versionCode` 取自 GitHub Actions 的 `github.run_number`；本地构建默认 `2`。
  因此同仓库后续 APK 可直接覆盖安装，无需先卸载。

**一次性例外**：旧版 CI 产物使用临时 debug 签名，与本次固定签名不同。从旧包升级到新版需要卸载一次；
此后所有新版之间均可覆盖安装。

`signing/` 中的密钥公开，仅用于 CI 自动构建验证，不可用于正式发布。正式发布应替换为私有 keystore，
并移除公开密钥文件。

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

v0.1.1：CI 已可稳定产出 release APK；功能仍在迭代。首次构建需核对 Gradle 依赖版本和 FSPlayer API 签名，详见 docs/。
