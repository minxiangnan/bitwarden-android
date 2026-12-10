# 交接说明

给下一位接手 `minxiangnan/bitwarden-android` 的人。事实以 2026-12-10 的 `main`（`0c79cd1da`）为准。版本号、工作流、接口和标签都对照过仓库和 GitHub，没有把口令、令牌或 webhook 写进来。

## 1. 这是什么

这是官方 Bitwarden Android 的并存分支，应用名「Bitwarden 验证器版」。

- 仓库：<https://github.com/minxiangnan/bitwarden-android>
- 发布包名：`com.minxiangnan.bitwarden.zh`（`app/build.gradle.kts` 的 `defaultConfig.applicationId`）
- 调试包名：`com.minxiangnan.bitwarden.zh.dev`（`debug` 的 `applicationIdSuffix`）
- Beta 包名：`com.minxiangnan.bitwarden.zh.beta`
- 可以和官方客户端装在同一台手机上。深链是 `bwzh://`，不抢官方的 `bitwarden://`。
- 登录条目和验证器条目放在同一台自建 Vaultwarden 上，和浏览器扩展用同一套用户密钥。手机和扩展看到的是同一份验证码。
- 当前已发布版本是 **1.1.18**，`versionCode` **31**。发布页：<https://github.com/minxiangnan/bitwarden-android/releases/tag/v-zh-authenticator-android-1.1.18>
- 产品说明和每版校验和在 `docs/zh-android.md`。色板在 `docs/zh-design-system.md`。体验记录在 `docs/dogfood/`。

`settings.gradle.kts` 里的模块：

| 模块 | 角色 |
| --- | --- |
| `:app` | 要改、要打包的应用。风味 `standard`（默认，带 Google）和 `fdroid` |
| `:authenticator` | 独立验证器模块。这个 fork 的发布包不编它 |
| `:authenticatorbridge` | 和验证器应用之间的桥 |
| `:ui` | Compose 组件和主题。奶油 / 赤陶色板在这里 |
| `:data` | 仓库、磁盘、同步 |
| `:network` | Retrofit。验证器接口在 `network/.../api/AuthenticatorApi.kt` |
| `:core` | 调度、公共类型 |
| `:cxf` | Credential Exchange |
| `:annotation` | 注解 |
| `:detekt-rules` | 自定义 detekt 规则 |
| `:testharness` | 测试工具，不是发给用户的包 |

这个 fork 动过、接手时要先看的目录：

- `app/src/main/kotlin/com/x8bit/bitwarden/data/authenticator/`：验证器同步、分组、和登录的关联、二次认证标记
- `app/src/main/kotlin/com/x8bit/bitwarden/ui/vault/`：密码库列表、类型芯片、添加菜单、通用密码、条目查看和编辑
- `app/src/main/kotlin/com/x8bit/bitwarden/ui/platform/`：设置、自动填充、账户安全、主题入口
- `network/src/main/kotlin/com/bitwarden/network/api/AuthenticatorApi.kt`
- `ui/` 里的 `BitwardenTheme`
- `gradle/libs.versions.toml`、`app/build.gradle.kts`
- `.github/workflows/zh-authenticator-release.yml`
- `docs/zh-android.md`、`docs/zh-design-system.md`、`docs/dogfood/`

## 2. 环境与本地构建

仓库要求：

| 项 | 值 | 出处 |
| --- | --- | --- |
| JDK | 21（Temurin） | `gradle/libs.versions.toml` 的 `jvmTarget = "21"`；发布工作流 `java-version: "21"`；`.github/actions/setup-android-build` 默认也是 21 |
| Gradle | 9.8.2 | `gradle/wrapper/gradle-wrapper.properties` |
| Kotlin | 2.4.21 | `libs.versions.toml` |
| Android Gradle Plugin | 9.5.1 | `libs.versions.toml` |
| `compileSdk` / `targetSdk` | 37 | `libs.versions.toml` |
| `minSdk` | 29 | `libs.versions.toml` |
| 发布工作流安装的 SDK 包 | `platforms;android-37`、`build-tools;36.0.0` | `.github/workflows/zh-authenticator-release.yml` |
| NDK | 不写死版本。AGP 默认值由 `./gradlew printNdkVersion` 打出（`build.gradle.kts` 里的 `printNdkVersion`） | 上游 `setup-android-build` 会按这个安装 |

SDK 从 GitHub Packages `https://maven.pkg.github.com/bitwarden/sdk` 拉，坐标版本是 `libs.versions.toml` 里的 `bitwardenSdk`（当前 `4.0.0-10369-56c7617b`）。`user.properties` 不进仓库。两种接法：

- `gitHubToken`：能读 `bitwarden/sdk` 包的个人访问令牌（`read:packages`）。不要把令牌写进提交。
- `localSdk=true`：`:app` 把 `com.bitwarden:sdk-android` 换成本机 Maven 的 `LOCAL`。验证器模块没有这段替换，不要为了发版去编 `:authenticator`。

调试包不需要发布密钥。发布包只有在读到 `ZH_KEYSTORE_PATH` 时才会挂上 `zhRelease` 签名；没有这四项环境变量时，release 构建不会使用这把发布密钥。

```bash
# 调试包。standard 是默认风味，debug 构建类型在 app/build.gradle.kts
./gradlew :app:assembleStandardDebug
```

产物目录是 `app/build/outputs/apk/standard/debug/`。文件名用变体的 applicationId，所以带 `.dev`，再按 ABI 拆开，并有一个 universal 包。

```bash
# 发布包。这行和工作流里的命令一致
export ZH_KEYSTORE_PATH=/安全的位置/zh-authenticator-release.keystore
export ZH_KEYSTORE_PASSWORD='库口令'
export ZH_KEY_ALIAS='别名'
export ZH_KEY_PASSWORD='密钥口令'
./gradlew :app:assembleStandardRelease
```

产物目录是 `app/build/outputs/apk/standard/release/`。文件名：

- `com.minxiangnan.bitwarden.zh-arm64-v8a.apk`（手机用这个）
- `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk`
- `com.minxiangnan.bitwarden.zh-x86_64.apk`
- `com.minxiangnan.bitwarden.zh-x86.apk`
- `com.minxiangnan.bitwarden.zh.apk`（universal，不要拿去当手机安装包）

命名逻辑在 `app/build.gradle.kts` 的 `androidComponents`：`applicationId` 加上 ABI 后缀。ABI 拆分和 universal 在同一个文件的 `splits.abi`。

单元测试必须带风味。仓库技能 `.claude/skills/build-test-verify/SKILL.md` 写明不要用 `testDebugUnitTest`：

```bash
./gradlew :app:testStandardDebugUnitTest
```

只对暂存文件跑 detekt。先把要提交的路径 `git add` 进去，不要 `git add -u`，否则会把本地改过的 `gradle.properties` 一并暂存：

```bash
./gradlew -Pprecommit=true detekt
```

这次写文档的机器上没有 `ANDROID_HOME`，也没有 `user.properties`，所以上面的 Gradle 命令没有在这台机器上跑通。命令本身来自工作流、`app/build.gradle.kts` 和技能文件。

## 3. 版本号

只改 `gradle/libs.versions.toml` 开头这两行：

```toml
appVersionCode = "31"
appVersionName = "1.1.18"
```

`:app` 的 `versionCode` / `versionName` 从这里读。`:authenticator` 和 `:testharness` 也读这两行，但发给用户的是 `:app` 的 standard release。

- `versionName` 用点号，例如 `1.1.18`。不要写成 `v1.1.18`，也不要改回上游的 `年.月.补丁`。
- `versionCode` 是整数，只增不减。1.1.17 是 30，1.1.18 是 31。下一版就是 32，对应 `1.1.19`。
- Git 标签是 `v-zh-authenticator-android-` 加上 `versionName`。当前标签 `v-zh-authenticator-android-1.1.18` 是附注标签，指向合并提交 `aa119880a`，并且是 `main` 的祖先。应用内「检查更新」按这个前缀向 GitHub Releases 要最新稳定版。

已经发出去的版本不要改写、不要移动标签、不要换校验和。`docs/zh-android.md` 里新版本的段落和校验和表要插在上一版段落的前面（1.1.18 现在就在 1.1.17 前面）。

## 4. 发布

实际发出去的 1.1.x 是本地签好包，再用 `gh release create` 挂上附件。作者是 cursor bot。工作流文件在，但没有成功编出这些包，见第 5 节。

1. 从最新 `main` 开功能分支，改代码，补单元测试。
2. 开 Pull Request，基分支 `main`。正文用 `.github/PULL_REQUEST_TEMPLATE.md` 的 Tracking / Objective / Screenshots。
3. 合并进 `main` 用 merge commit，不要 squash，不要 rebase 掉历史。近期记录都是 `Merge branch 'cursor/...'`，并且带：

```text
Co-authored-by: minxiangnan <minxiangnan@users.noreply.github.com>
```

4. 在这个 merge commit 上打附注标签，标签名 `v-zh-authenticator-android-<versionName>`。标签指向的提交必须是 `main` 的祖先。推送前检查：

```bash
git fetch origin main --tags
git merge-base --is-ancestor v-zh-authenticator-android-1.1.18 origin/main
git cat-file -t v-zh-authenticator-android-1.1.18
```

第二条没有输出且退出码为 0，才是祖先。第三条应打印 `tag`，不是 `commit`。

5. 本地签好五个 ABI 包和 universal 包。在产物目录生成校验和。`sha256sum` 的格式是「哈希、两个空格、文件名」，1.1.18 的 `SHA256SUMS` 就是这样。

```bash
cd app/build/outputs/apk/standard/release
sha256sum *.apk | tee SHA256SUMS
```

6. 用已有的标签创建 Release。说明用一两句中文，写用户能看见的变化。1.1.18 的说明是：「密码库里已开启二次认证的登录会显示赤陶色盾牌。列表、搜索结果和详情标题都会带上，读屏为「已开启二次认证」。」附件是五个 APK 加 `SHA256SUMS`。手机安装 `arm64-v8a`。

```bash
gh release create v-zh-authenticator-android-1.1.19 \
  --title '1.1.19' \
  --notes '这里写一两句中文说明。' \
  /绝对路径/com.minxiangnan.bitwarden.zh-arm64-v8a.apk \
  /绝对路径/com.minxiangnan.bitwarden.zh-armeabi-v7a.apk \
  /绝对路径/com.minxiangnan.bitwarden.zh-x86_64.apk \
  /绝对路径/com.minxiangnan.bitwarden.zh-x86.apk \
  /绝对路径/com.minxiangnan.bitwarden.zh.apk \
  /绝对路径/SHA256SUMS
```

把校验和表按同样顺序写进 `docs/zh-android.md`，放在上一版段落之前，并写 `docs/dogfood/<version>.md`。这两处改动也要进 `main` 的 merge commit，不要在打完标签之后再补提交，否则标签就不是那次发布的祖先。

7. 推送标签会触发 `.github/workflows/zh-authenticator-release.yml`。它在 `ubuntu-latest` 上装 Temurin 21、`platforms;android-37`、`build-tools;36.0.0`，用下面第 5 节的 Secrets 解码密钥，跑 `./gradlew :app:assembleStandardRelease`，再由 `softprops/action-gh-release` 把 APK 和 `SHA256SUMS` 挂到该标签。这个工作流到 2026-12-10 没有成功过：仅有的三次运行是 1.0.1、1.0.2、1.0.3，都在「Set up Android SDK」失败。1.1.x 没有新的运行记录。所以不要以为推了标签就会出现安装包；以 Release 页面上的附件为准。上游的 `build.yml`、`build-authenticator.yml` 用的是另一套 Play / 验证器商店密钥，不是这个包的发布路径。

8. `test.yml` 仍会在推 `main` 和打开 PR 时跑上游的 Fastlane 分片（JDK 21，`setup-android-build`）。2026-11-24 有一次 PR 成功，同一天推 `main` 的运行失败。之后的 1.1.x 没有等这套检查变绿再发。失败时先看是不是 fork 的 `GITHUB_TOKEN` 读不了 `bitwarden/sdk`；发布工作流为此单独用了 `BW_PACKAGES_TOKEN`。

9. 用 GitHub API 核对，不要只看网页缓存：

```bash
gh api repos/minxiangnan/bitwarden-android/releases/tags/v-zh-authenticator-android-1.1.18 \
  --jq '{tag:.tag_name,name:.name,draft,prerelease,body,assets:[.assets[]|{name,size,digest}]}'
```

核对：`draft` 和 `prerelease` 都是 false，说明是那句中文，附件正好是五个 APK 加 `SHA256SUMS`，`digest` 和 `docs/zh-android.md` 里的哈希一致。再用 `apksigner verify --print-certs` 看证书指纹没有换，指纹见下一节。

## 5. 签名

从 1.0.1 起一直是同一把发布密钥。1.0.0 是调试签名，不能覆盖安装。换密钥 Android 会拒绝覆盖，已安装的用户只能卸载，本机缓存会丢。

证书 SHA-256（公开指纹，用来核对「没有换钥匙」）：

```text
82cc56b226a96a1c03e87b40e2296a70879657a056977c8ac7a40982efcf3eba
```

1.1.17 和 1.1.18 的体验记录里都是这个值。

密钥文件和口令不进 Git，也不进 Release。本地四个环境变量，由 `app/build.gradle.kts` 的 `zhSigningProperty` 读取，顺序是 `user.properties`、Gradle 属性、环境变量：

| 名字 | 含义 |
| --- | --- |
| `ZH_KEYSTORE_PATH` | keystore 文件的绝对路径 |
| `ZH_KEYSTORE_PASSWORD` | 库口令 |
| `ZH_KEY_ALIAS` | 密钥别名 |
| `ZH_KEY_PASSWORD` | 密钥口令 |

别名字符串写在 `docs/zh-android.md`，从 1.0.1 起没有换过。不要新建别名。

GitHub Actions 的 Secrets 只有名字，值在仓库设置里：

| Secret | 用途 |
| --- | --- |
| `ZH_KEYSTORE_BASE64` | keystore 的 base64。工作流解码到 runner 的临时目录 |
| `ZH_KEYSTORE_PASSWORD` | 库口令 |
| `ZH_KEY_ALIAS` | 别名 |
| `ZH_KEY_PASSWORD` | 密钥口令 |
| `BW_PACKAGES_TOKEN` | 读取 `bitwarden/sdk` 的 `read:packages` 令牌。fork 自带的 `GITHUB_TOKEN` 读不了那个仓库 |

不要做的事：

- 不要生成新的发布 keystore，不要改 `applicationId`。
- 不要把 keystore、口令、`user.properties`、APK、`ci.properties` 提交进仓库。
- 不要为了本机内存去改并提交 `gradle.properties`。
- 不要改调试 keystore（`keystores/debug.keystore`）来签发布包。
- 不要动上游 `build.yml` 里的 Play 商店密钥名来签这个包。

## 6. 体验记录

每一版发布前都要在真机或模拟器上把该版的签名包走一遍，写成 `docs/dogfood/<version>.md`。安装方式是覆盖上一版，用来确认签名没换、升级不会把库弄丢。记录里写环境、步骤、结果、没跑的项目。没有这份记录就不要打标签。

仓库里已经有的：

| 文件 | 实际覆盖了什么 |
| --- | --- |
| `docs/dogfood/1.1.17.md` | 覆盖安装在上一版之上。登录、类型芯片、九类条目的新建改名删除恢复、验证器分组和解关联、生成器、设置、自动填充的填入和保存、第二台客户端同步。扫码只打开了取景框 |
| `docs/dogfood/1.1.18.md` | 只核对二次认证盾牌、明文密码和复制。没有重跑 1.1.17 的整套，也没有打开自动填充选择列表 |
| `docs/dogfood/acceptance-2026-12-04.md` | 1.1.18 上的清单验收，没有新版本。结论是不用发版 |

1.1.17 的跑法，写在那份记录里：模拟器 `zhauth`（Pixel 6、API 34、x86_64），当时 GPU 是 swiftshader。服务器是本机编译的 `minxiangnan/vaultwarden`，带 `/api/authenticator`，HTTPS `https://10.0.2.2:8443`。Chrome 在模拟器里会崩溃，自动填充改用原生探针页 `com.minxiangnan.zh.autofillprobe`。1.1.18 和 12 月 4 日的验收改用 guest GPU。账号名写在那两份体验记录里，口令不在仓库里。

体验时对着带验证器接口的 Vaultwarden。官方上游 Vaultwarden 没有 `/api/authenticator` 时，客户端应提示服务器还没有验证器同步，而不是崩溃。通知走 `/notifications/hub`，部署要开着 websocket。

## 7. 产品规则

这些是已经做进包里的行为，不要在「整理代码」时改掉。

- 一套主题，色值在 `docs/zh-design-system.md`。浅色底 `#FBF6EF`，卡片 `#FFFDF9`，按钮 `#C2552D`，正文 `#3B2A22`。深色是 `#241812`，不是纯黑。不跟系统动态取色，因为系统方案可以是纯黑。系统蓝只允许出现在键盘和系统对话框上，不要用在应用自己的按钮、链接、盾牌上。
- 首次设置把会话超时写成「从不」，超时动作在有主密码时是「锁定」。见 `SettingsRepositoryImpl.setDefaultsIfNecessary`。不要改回会自动锁定。
- 删除、彻底删除、删除验证器分组，都要再确认。分组删除是两步，并说明条目会回到未分组、不会被删掉。
- 验证器列表和密码库保持实时同步：websocket 通知，回到前台也会拉。不要改成只靠手动下拉。
- 验证器：扫码、从图片识别、粘贴 `otpauth://`、手填密钥。分组 id 在备注尾部 `[[bwmeta:1]]` 的 `zh.totp.group`（`AuthenticatorGroups.kt`）。分组目录是隐藏行，键 `zh.totp.catalog`。组内长按拖动排序，顺序在 `zh.totp.order`，步长和扩展一致。分组管理用上移下移。搜索时不能拖动。
- 和登录的关联键是 `zh.totp.login`（`AuthenticatorLink.kt`）。解除关联时，即使服务器没有验证器接口，也要清掉登录上的 TOTP，并给出说明。
- 二次认证盾牌：登录自己有 TOTP，或者验证器快照里有连到这条登录的行。在 `linkedSecondFactorCipherIds` 里对快照算一次 `Set<String>`，再交给列表、搜索、自动填充选择和详情。不要按用户名模糊匹配，不要在组合函数里逐条扫验证器。图标用盾牌并着成赤陶，读屏文案是「已开启二次认证」。其他类型不显示。
- 查看和编辑时密码默认明文。开了主密码二次验证的条目先弹出确认，通过后才显示。
- 每条登录可以单独设 URI 匹配。没改过的全局默认是主机。主机规则在 `CipherMatchingManagerImpl`：两边地址都写了端口时比较「主机:端口」，只有一边有端口时只比主机。
- 添加菜单里的通用密码、文件夹、SSH 密钥在列表后部，对话框可以滚动。SSH 私钥和公钥是只读的。
- 保存失败时把服务器原文显示出来，不要只写「发生错误」。
- 默认禁止截图（`FLAG_SECURE`）。要截图时到「设置 → 其他」打开。截到纯黑图时先看这项，不要当成界面坏了。

## 8. 已经踩过的坑

- 推送 `v-zh-authenticator-android-*` 并不会自动产出可用的 APK。工作流三次都死在安装 Android SDK。1.1.x 的包是本地签好再上传的。
- `docs/zh-android.md` 开头仍写扩展 `v-zh-authenticator-1.1.7`。2026-12-10 查到的扩展最新发布是 `v-zh-authenticator-1.3.47`，Vaultwarden 最新发布仍是 `v-zh-authenticator-1.2.3`。以各仓库的 Release 为准，不要按那句旧开头发版。
- Vaultwarden 的登录令牌可能有 `HasMasterPassword` 但没有 `MasterPasswordUnlock`。1.1.17 会用旧令牌里的 `Key`、KDF 和邮箱盐补出解锁材料。官方服务器如果已经带了这块，不要再造一份。
- 密码条目的 `data` 有时不是字符串。当对象时要当成空，不能让整库同步失败。
- 验证器 `import` 不能在 404 上抛异常。文案是「这台服务器还没有验证器同步。」
- 模拟器没有 KVM 时要用 guest GPU。swiftshader 会把 Compose 画面拍成黑的。`input swipe` 经常滑不动 Compose，`input touchscreen swipe` 可以。拼音输入法会吃掉 `adb input text`。安全窗口的截图是一张很小的黑图。
- 模拟器里的相机只能打开取景，解不出真二维码。Chrome 会崩溃，自动填充要用自己的探针页。Firebase / FCM 的配置错误日志不是这个应用的崩溃。
- 冷启动时出现过一次 ANR（主线程超过 5 秒没处理焦点），写在 `docs/dogfood/1.1.18.md`。重新打开后没有再出现。
- 列表上的盾牌如果在组合阶段现算，会拖滚动。算好的 id 集合不要放进可持久化的界面状态。
- 详情页 `VaultItemScreen.kt` 需要 `import androidx.compose.runtime.getValue`，不要当无用导入删掉。
- MockK 的密码条目没有把每个属性都 stub 时，读 `type` 会抛。测试不要在映射之前碰这些属性。
- detekt 的 `maxIssues` 是 0。预提交只看暂存文件。

## 9. 还要用户在真机上确认

`docs/dogfood/acceptance-2026-12-04.md` 里记下的，模拟器没有做成：

- 用后置相机解一张真实验证器二维码并保存。
- 两条以上验证码时用手指拖动排序。
- 在别的应用的登录框里由本应用填入用户名和密码。
- 列表快速滑动时的跟手程度。
- 另一台已登录的客户端改一条记录后，这台手机是否马上出现。

1.1.17 在模拟器上做过自动填充的填入和保存，以及第二台客户端同步。1.1.18 没有把这两项再跑一遍。

## 10. 相关仓库

三个仓库共用同一把用户密钥。Android 不实现网页或扩展，只消费同一套密文和接口。

- 浏览器扩展：<https://github.com/minxiangnan/bitwarden-clients>，fork 自 `bitwarden/clients`。标签形如 `v-zh-authenticator-1.3.47`（2026-12-10 的最新发布）。分组、排序、登录关联的字段名必须和它一致：`zh.totp.group`、`zh.totp.order`、`zh.totp.login`、`zh.totp.catalog`。备注尾部是 `[[bwmeta:1]]` 加 JSON。不要在 Android 上改这些键的拼写。
- 服务器：<https://github.com/minxiangnan/vaultwarden>，fork 自 `dani-garcia/vaultwarden`。最新发布是 `v-zh-authenticator-1.2.3`（2026-11-25）。Android 的调用在 `AuthenticatorApi.kt`，相对 `/api/`：

```text
GET/POST  authenticator
PUT/DELETE authenticator/{id}
GET/POST  mcp/status、mcp/token，以及同文件里的其余 mcp 路径
```

名称、发行方、密钥和备注是用户密钥下的 EncString。本地只缓存密文。1.2.3 会拒绝过期写入（修订时间旧了返回 409），并在别名变化时发通知。没有这些接口的上游 Vaultwarden 会 404，客户端要降级提示，不能崩。

扩展改字段或服务器改路由时，三边一起对，不要只改 Android。
