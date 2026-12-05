# 构建注意事项（首次构建前必读）

本工程在当前环境编写时**未安装 JDK / Android SDK / Gradle**，因此尚未执行过真实编译。
首次在 Android Studio 构建时，按以下顺序核对：

## 0. Gradle Wrapper
当前仓库**未包含 `gradlew` / `gradlew.bat` / `gradle-wrapper.jar`**（本机无 Gradle 无法生成）。
两种处理方式：
- Android Studio 打开工程时会自动补全 wrapper；
- 或用系统 Gradle：`gradle wrapper --gradle-version 8.7` 生成后再提交。

CI 工作流已改为使用 `gradle/actions/setup-gradle` 提供的 Gradle 8.7，不依赖 wrapper。

## 1. 依赖版本核对
`app/build.gradle.kts` 中的版本号为编写时的合理取值，未经过 Maven 解析验证：
- AGP 8.5.2 / Kotlin 1.9.24 / Gradle 8.7
- compileSdk 35 / minSdk 24 / targetSdk 35
- FSPlayer 1.1.1（`io.github.debugly:fsplayer:1.1.1`）
- Media3 1.4.1

若解析失败，以 Maven Central / Google Maven 上实际可用版本为准。

## 2. FSPlayer API 签名核对
`FsPlayerEngine.kt` 基于 FSPlayer 官方 README 的公开 API 编写：
`FSPlayer()`, `setOption`, `setDisplay`, `setSurface`, `setDataSource(Context, Uri)`,
`prepareAsync`, `start`, `pause`, `seekTo`, `setOnPreparedListener`,
`setOnCompletionListener`, `setOnErrorListener`, `setOnInfoListener`。

可选信息接口（getFps / getBitrate / getVideoDecoder / getColorSpace / getDroppedFrames）
通过**反射**调用，签名不匹配时返回 `--`，不会导致编译失败。若 FSPlayer 1.1.1 的实际
方法名不同，仅需调整 `collectInfo()` 中的字符串，不影响主流程。

Media3 的 `setSurfaceHolder(SurfaceHolder)` 在 1.4.1 中可用；若编译报错，
改用 `setSurface(holder.surface)`。

## 3. 功能验证清单
- [ ] 配置地址保存与 JSON 解析
- [ ] 分类列表加载
- [ ] 选集解析（MacCMS 格式）
- [ ] FSPlayer 播放（HLS / MP4）
- [ ] Media3 播放切换
- [ ] 播放信息浮层
- [ ] 遥控器焦点导航
- [ ] 历史记录读写

## 4. 已知限制
- 未实现直播 / EPG 模块（MVP 范围外）
- 未实现搜索页（协议层已预留 `loadVodList(keyword)`）
- 未实现飞鼠 / 手机遥控（协议层已预留）

## 5. 覆盖安装与签名（2026-12-05 更新）
- CI 构建改为 `assembleRelease`，产物 `app/build/outputs/apk/release/app-release.apk`。
- `signing/ci-key.pem` 与 `signing/ci-cert.pem` 为固定签名材料；工作流先用 openssl 生成
  `app/ci-signing.p12`（已加入 `.gitignore`），再由 Gradle 以 PKCS12 方式签名。
- `versionCode` 由 `-PciVersionCode=${{ github.run_number }}` 注入，保证单调递增；本地默认 `2`。
- 因此后续 APK 可覆盖安装。旧临时 debug 签名包升级到新包需卸载一次。
