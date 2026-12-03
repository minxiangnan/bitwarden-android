# Bitwarden 验证器版（Android）

这是官方 Bitwarden Android 客户端的一个并存分支。应用名是「Bitwarden 验证器版」，包名是 `com.minxiangnan.bitwarden.zh`。它可以和官方客户端装在同一台手机上。登录条目和验证器条目都放在同一台自建服务器上，和浏览器扩展用同一套接口、同一套用户密钥加密，所以手机和扩展看到的是同一份验证码。

对应的扩展是 `v-zh-authenticator-1.1.7`，服务器是 Vaultwarden `v-zh-authenticator-1.2.3`。1.1.6 和 1.2.2 仍能同步验证码条目。1.2.3 会拒绝过期的写入，并在别名变化时发通知。

## 安装

1. 卸载旧的测试包（如果有）。本分支不会覆盖官方 Bitwarden。
2. 安装 `arm64-v8a` 的发布包。系统会提示未知来源，这是预期的。1.0.1 及以后是同一把发布密钥，可以直接覆盖安装。如果手机上还装着 1.0.0 的调试签名包，要先卸载。1.0.5 起可以在设置里点「检查更新」，或在每天第一次打开时收到新版本提示。点「立即更新」才会下载对应 ABI 的安装包，校验 `SHA256SUMS` 后交给系统安装界面。
3. 打开应用。还没保存过服务器时，会选中自建并填入 `https://bitwarden.pub.monite.cn`。已经改过的地址不会被盖掉。地址必须是 `https://`。只填域名时会自动补上 `https://`。明文 `http://` 会被拒绝，并提示需要 HTTPS，自己安装的 CA 也可以。
4. 还没记住邮箱时，邮箱填 `minxiangnan@qq.com`。已经记住的邮箱保持不变。应用接着打开主密码，光标在密码框里。要改服务器或邮箱，点「不是你」。没有公开注册、地区选择、单点登录和通行密钥入口。管理员邀请过的邮箱，用登录页下方的「收到邀请？创建账户」。
5. 首次解锁后，保险箱超时默认是「从不」，超时动作是「锁定」。不会自动上锁，除非你自己改。URI 匹配默认是「主机完全一致」。这些设置会写进本地，重启和更新后还在。
6. 系统设置里把「Bitwarden 验证器版」设为自动填充服务。名称和官方客户端不同。深链是 `bwzh://`，不会抢官方的 `bitwarden://`。

调试包的包名是 `com.minxiangnan.bitwarden.zh.dev`，Beta 包是 `com.minxiangnan.bitwarden.zh.beta`。

### 签名

1.0.0 用调试密钥签过。1.0.1 起用单独的发布密钥。Android 不允许用新密钥覆盖旧签名，所以从 1.0.0 升级必须先卸载再安装。卸载会清掉本机缓存；服务器上的条目还在。

密钥和口令不进仓库，也不进 GitHub Release。构建时从环境变量或 `user.properties` / `gradle.properties` 读取：

| 名字 | 含义 |
| --- | --- |
| `ZH_KEYSTORE_PATH` | keystore 文件的绝对路径 |
| `ZH_KEYSTORE_PASSWORD` | 库口令 |
| `ZH_KEY_ALIAS` | 密钥别名 |
| `ZH_KEY_PASSWORD` | 密钥口令 |

本地重编：

```bash
export ZH_KEYSTORE_PATH=/安全的位置/zh-authenticator-release.keystore
export ZH_KEYSTORE_PASSWORD='库口令'
export ZH_KEY_ALIAS=zhauthenticator
export ZH_KEY_PASSWORD='密钥口令'
./gradlew :app:assembleStandardRelease
```

把 keystore 和口令放在仓库外面，单独备份。丢了就不能给已安装的用户发更新。

GitHub Actions 在推送 `v-zh-authenticator-android-*` 标签时编发布包。仓库密钥要先加好，否则工作流会失败：

| Secret | 内容 |
| --- | --- |
| `ZH_KEYSTORE_BASE64` | `base64 -w0 zh-authenticator-release.keystore` 的整段文本 |
| `ZH_KEYSTORE_PASSWORD` | 库口令 |
| `ZH_KEY_ALIAS` | `zhauthenticator` |
| `ZH_KEY_PASSWORD` | 密钥口令 |
| `BW_PACKAGES_TOKEN` | 能读取 `bitwarden/sdk` GitHub Packages 的个人访问令牌（`read:packages`）。Fork 自带的 `GITHUB_TOKEN` 读不了那个仓库。 |

工作流文件是 `.github/workflows/zh-authenticator-release.yml`。产物是按 CPU 拆开的 APK，手机用 `arm64-v8a`。另有一个包含全部架构的 universal 包。Release 打开了 R8 和资源压缩，原生库在包里是压缩存放的。

### 收到邀请后创建账户

公开注册保持关闭。管理员在 `/admin` 邀请一个邮箱之后，登录页下方有「收到邀请？创建账户」。只填这个邮箱、名字和主密码。服务器拒绝其他邮箱时，应用显示「这个邮箱没有收到邀请，或已经注册过了」。

## 能做什么

- 底部有「验证器」页。可以扫二维码、从图片读二维码、粘贴 `otpauth://`，或手填密钥。支持 TOTP、HOTP 和 Steam。
- 点一下复制当前验证码，数字按「123 456」分组。这一行会短暂显示「已复制 ✓」，并有轻微震动，不再弹出大块提示。Android 13 及以上仍由系统显示自己的剪贴板提示。倒计时是一圈陶土色进度，剩下不到 5 秒时圈和数字变成暖红色。只在这时，验证码下面才显示「下一段」。下拉可以同步，回到应用前台也会同步。别的设备改了验证码时，服务器的通知会让列表自己更新。列表上方写着「同步于 M月d日 HH:mm」。可以搜索、按发行方分组、按名称或发行方排序、只看收藏。长按卡片可以复制、编辑、收藏或删除，删除仍会再确认一次。没有条目时会说明下一步，并给出「扫码」和「添加」。
- 登录页会记住上次的服务器地址和邮箱。服务器地址的键盘是「下一步」，邮箱和主密码的键盘是「完成」，可以直接提交。
- 密码库里每个登录下面有「复制用户名」「复制密码」，有验证器密钥时还有「复制验证码」。
- 编辑、移入回收站、从回收站恢复、彻底删除。删除和彻底删除都会先确认，标题带条目名称，确认按钮是危险色，取消是默认按钮。
- 导入 Google Authenticator 迁移码、未加密的 Aegis、2FAS 和 Bitwarden JSON/CSV，以及本分支自己的未加密导出。加密的 Aegis / 2FAS 文件会拒绝导入。导出文件含明文密钥，只适合迁移。
- 每条验证码可以打开「允许 MCP 读取」并填写别名。HOTP 不能交给 MCP。设置里有「MCP 访问」：创建令牌、只显示一次、复制、轮换、吊销。令牌明文不落盘，服务器上存的是用户密钥加密后的副本。轮换后会用新密钥重新包装已放行的条目。
- 自动填充填完密码后，如果登录条目自己有 TOTP，或验证器里有和该主机匹配的条目，会把验证码复制到剪贴板。Android 没有通用的验证码填充字段，所以这里是复制，不是写进输入框。
- 保存提示：同一主机下的新用户名会新建登录；同一用户名但密码变了，只更新密码，备注和验证码保留；完全相同则不提示。点「此网站永不」会再确认一次。
- 界面默认简体中文。1.1.0 起整套界面用同一套暖色：奶油底 `#FBF6EF`、卡片 `#FFFDF9`、陶土按钮 `#C2552D`、正文 `#3B2A22`。深色模式是深暖棕 `#241812`，不用纯黑。完整色板在 `docs/zh-design-system.md`。
- 生物识别解锁沿用原客户端的能力。设备支持指纹但还没打开时，锁屏上会提示去「设置 → 账户安全」打开，并说明默认不会自动上锁。要在账户安全里打开之后，才会出现「使用生物识别解锁」。默认不自动锁定。
- 默认禁止截图和在最近任务里露出验证码（`FLAG_SECURE`）。需要截图时到「设置 → 其他」打开允许截图。

## 做不到的事

- 不能在应用里注册账户，也不能选 Bitwarden 云地区、单点登录或通行密钥登录。
- Send 入口已隐藏。
- 引导页、红点和首次提示已去掉。
- 加密的 Aegis、2FAS 备份不能导入。
- 验证码自动填充只复制到剪贴板。有的网页不会弹出剪贴板提示。
- 服务器必须开着验证器接口。旧版 Vaultwarden 会显示不支持，已缓存的条目在解锁后仍可离线查看，但不能改。
- 这个包没有上架。Firebase 推送和崩溃上报沿用了原工程的配置，只改了包名以便能编过。验证码同步不走 Firebase，走服务器的 `/notifications/hub`。部署里要开着 `ENABLE_WEBSOCKET`（自带的 compose 已经是 `true`）。

## 和扩展对齐的存储

验证器条目走 `GET/POST /api/authenticator`、`PUT/DELETE /api/authenticator/{id}`。名称、发行方、密钥和备注是用户密钥下的 EncString，和扩展一样用文件夹加密接口产生。备注末尾有 `[[bwmeta:1]]` 和一段 JSON，里面是类型、主机、分组、HOTP 计数器和删除时间。本地只缓存密文。

MCP 会话接口是 `/api/mcp/status`、`/api/mcp/token`、`/api/mcp/token/enc`、`/api/mcp/token/rotate`、`/api/mcp/entries`。包装密钥是 HKDF-SHA256，info 为 `vaultwarden-mcp-totp-v1`，字段用 AES-256-GCM，附加数据是 `v1|{field}|{userId}|authenticator|{id}|{alias}`。

## 在模拟器上核对过的事

对照 Vaultwarden `v-zh-authenticator-1.2.2`（`SIGNUPS_ALLOWED=false`，`MCP_ENABLED=true`），HTTPS，证书由测试 CA 签发。Android 14 的应用信任库在 Conscrypt 的 apex 目录，只把 CA 放进 `/system/etc/security/cacerts` 不够。用户安装的 CA 仍然受应用的网络安全配置信任。核对用的是 R8 压缩后的 x86_64 发布包。

- 首次打开的无障碍说明是简体中文（「无障碍服务说明」「我知道了」「关闭应用」）。
- 未受邀请的邮箱走「收到邀请？创建账户」，服务器拒绝后显示「这个邮箱没有收到邀请，或已经注册过了」。受邀请的邮箱可以在应用里设主密码并登录。
- 从图片识别 `otpauth://` 二维码，导入 1 条，列表上的验证码和密钥一致。
- 新建登录（名称、用户名、密码、网站）后，密码库里能看到「登录已保存」。
- 导出打开系统分享，内容是带明文警告的 JSON。把同一文件再导入，提示「已导入 1 条」。
- 删除先确认「会先放进回收站，之后还能恢复」，回收站里可以恢复，恢复后回收站是空的，条目回到列表。
- 会话超时默认是「从不」。改成「立即」后，切到后台再打开会要求主密码。改回「从不」时会先警告，确认后不再自动锁定。
- 浅色是奶油底。深色背景取样是 `#2C211C`，画面里没有纯黑。
- 1.0.2 在同一台模拟器上又走了一遍。登录页重新打开时，服务器地址和邮箱都还在。验证器卡片是大号分组数字、倒计时圈，点一下出现「已复制 224 204」。长按有复制、编辑、收藏、删除。搜索没有结果时是「还没有验证码」，下面有「扫码」和「添加」。删除确认写着「会先放进回收站，之后还能恢复」。深色背景仍是暖棕，不是纯黑。密码库每一行登录下面有复制用户名、复制密码；给登录加上验证器密钥之后，还会多出「复制验证码」。
- 给 ExampleLogin 用「手动输入密钥」写进 `JBSWY3DPEHPK3PXP` 并保存后，在 Chrome 的登录页用自动填充磁贴选出这一条。用户名 `demo` 和密码写进了网页。回到 Chrome 时系统拉起了剪贴板条，并排入了清除剪贴板的任务。Android 14 不允许别的应用从 shell 读剪贴板，所以核对的是这两条系统记录，不是把验证码数字再读出来。
- 「此网站永不」：带用户名和密码框的测试小应用提交后，系统弹出「Save password to Bitwarden 验证器版?」。表单关掉时已经没有焦点，旧的解析会把这次保存当成无法填充，所以第一次点 Save 没有打开应用。1.0.2 在没有焦点时仍按用户名和密码生成保存项。修好之后，同一种系统保存条（这次来自应用自己的登录表单）点 Save 会进入「添加登录」，右上角是「此网站永不」。点开后确认「以后不再询问是否保存这个网站的登录」。这次点了取消，没有把主密码存进密码库，网站显示为 `androidapp://com.minxiangnan.bitwarden.zh`。Chrome 自己的密码库仍然不会把网页保存请求交给这个应用。
- MCP：创建、轮换都会显示一次 `vw_mcp_` 令牌。给条目打开「允许 MCP 读取」、别名 `example` 之后，`POST /mcp` 的 `get_totp_code` 返回的验证码和列表上的一致（当时都是 `993572`）。撤销后同一令牌返回 401，正文是「MCP 访问令牌无效或已吊销」。

发布包的 SHA-256 也写在对应的 GitHub Release 里。手机安装 `arm64-v8a`（约 44 MB）。universal 包包含全部架构，大约 82 MB，不要拿它当手机安装包。

1.0.2：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,247,873 | `731a7c6418746186cd563fc1ba5e51b68c4fbe24ef07d392d7195aff842715df` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,126,811 | `ac53054f34f9e76ae3a0c0374167ff28fb96136989c6cd79c1cd264dce245a61` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,649,028 | `15514c5959c1d1d4cf4d22f714ae083210160943e3ec35c2fd36c3f91006a554` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,048,791 | `1620e53fa079e7142e69b472fbb5bc483b4ce91300d39289fa3dba68d6b88b2e` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 85,950,663 | `095cb4aaf0ea7b5bb3f43ea6d46f34f9ee446e5f9170563ef56b19e1777e2b5f` |

1.0.3 在同一台模拟器上对着 Vaultwarden 1.2.2 测了双向同步。电脑端写入后，服务器日志里安卓立刻来拉列表：一次是响应后 8 毫秒（23:41:25.914 到 23:41:25.922），一次是 15 毫秒（23:47:43.403 到 23:47:43.418）。列表不必下拉。搜「ZZTop」能看到刚写入的卡片，验证码是 `866 101`，下一个是 `838 098`，和用同一密钥独立算出来的一致。更早一次屏幕上的 `338 360` 也对得上。安卓用「从图片识别」导入 `otpauth://` 之后，另一端的通知通道在点选后 603 毫秒收到创建消息（类型 30）。服务器上这条是 `authenticatorEntry`，名称 `phone@example.com`，发行方 `ImageSync`，密钥 `JBSWY3DPEHPK3PXP`。扩展 1.1.6 收到类型 30/31/32 会做一次完整同步，同步体里的 `authenticatorEntries` 能解回同一条。探针当时通知和 HTTP 响应在同一毫秒（整次写入 6 毫秒）。

相机取景能打开。授权之后模拟器给出的是自带的虚拟场景，镜头停在默认房屋上，没有把二维码放进取景范围，所以这一次没有靠镜头解出码。保存走的是「从图片识别」，和解码成功后的写入是同一条接口。

别名存在 MCP 授权里，不在验证器备注里。1.2.2 不会为只改别名发通知。安卓在写完别名后再保存一次条目，这样别的设备会收到更新。扩展 1.1.6 仍是条目变化才推送；只在电脑上改别名时，安卓要回到前台或下拉才会看到。服务器和扩展都不用为条目同步再发一版。部署保持 `ENABLE_WEBSOCKET=true`。

1.0.3：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,271,673 | `74c26b324aa5d74fb95722bbdbd0ad7bf894e6fb4eddfa3f210741acb8e5e759` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,150,611 | `d629e7b74dd54e3e50e4080fb073f5ad63ee2e146f4b5ac765fc82c05c8d400b` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,672,828 | `9beced0d7953ff94b7e690390bf37bc2251a14d8e420cd9db65ac2bb1c64f58f` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,072,591 | `e617184e919c6df828970e0540ea2aa9afefceb0c70f38574e66910431c271d2` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 85,974,463 | `24f7703441ec4a23a032dbeff9618704f8b2d9b2e59c6ea19cc7909cf267071b` |

1.0.4 把同一条通道补完整。生产 compose 里 `ENABLE_WEBSOCKET=true`，Caddy 对 `/notifications/hub` 做 WebSocket 升级并且不缓冲。在本机用同样的转发测过：创建 10 毫秒、修改 17 毫秒、放进回收站 15 毫秒、彻底删除 11 毫秒、写入别名 15 毫秒，对端就收到通知。带着旧的 `revisionDate` 再保存会得到 409，服务器上的名称保持为后写入的那一版。用同一个客户端 id 再 POST 一次不会多出一条。安卓在套接字断开时每 3 秒拉一次，回到前台也会拉。离线时保存会被拒绝，提示「当前离线，没有保存。」电脑把一条改名之后，安卓列表在同一分钟里出现新名称，服务器日志里安卓在响应后 6 毫秒来拉列表。

1.0.4：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,269,245 | `cd7598923f658411f00e8aab6f47889d92c7d54d9ac742fcca32d5df1093bc81` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,148,183 | `02ba4e9047b2addf59c27fa7c3fc5f112a63a37237d639d0f636cb27ecdff320` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,670,400 | `7b8019ef5994ab987986aef36588c96cf8b28b280976acb48210d48b866240f9` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,070,163 | `12f5dd3eed775123e95bb58d1c331fe0c590dcd6438818d7b3ffd03a3ea75647` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 85,972,035 | `1c6b60af26869193a8c340e269280d386d1676365e3b3f2354e5a4b81f5151a4` |

1.0.5 在设置里增加「检查更新」，每天第一次打开也会向 GitHub Releases 查询 `v-zh-authenticator-android-` 的最新稳定版。点「立即更新」后按设备 ABI 下载安装包，对照 `SHA256SUMS` 校验，再交给系统安装界面。签名仍是 1.0.1 起的那把发布密钥。

1.0.5：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,320,245 | `3c7701b370eeb9b96159ed7a8c7a6ffdba1d92e7a4cb70d1fd191eea490f3181` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,199,183 | `ef46ce10d9d8c608a536bb739151caedeaa99dc532a8553f2e03b55b779262fc` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,721,400 | `76692bdf6b475e1f4b1c628d3170f4894f875704f5c38d785cba2cfd0023ab0c` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,121,163 | `baf97631306857d7fe844e90c39a72727df077cfe775784da03ef7b6746669ec` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,023,035 | `364e93b795e2981e03e44d319fde226f7e2c48eba6211e0768d24f629034afa3` |

1.0.6 修复验证器页扫码打不开摄像头。点「扫码」会先申请相机权限；拒绝时给出中文说明和「去设置」。允许之后打开取景，识别 `otpauth://` 或 `otpauth-migration://` 后直接保存并回到列表。手动输入密钥仍然可用。二维码解码是打进安装包的 ZXing，不依赖 Google Play 服务。签名仍是 1.0.1 起的那把发布密钥。

1.0.6：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,332,249 | `aa3b66f96efce440332973ec94620b8f0af89c80a9792d792cce592ecda60ab6` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,211,187 | `1518f93762bea9c98352e9aca40db72c1c1b46a618d9cd6833c2ba1a6ef3d89c` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,733,404 | `89e6b4942d91a30c4d38fc2b1f99f36c90546f4cd4d2413ae5b24f4aae02c763` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,133,167 | `c085317f8ced513f6c26c4b4c9e533a0f01e34b7e3b3f8508b2a8009bd335a18` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,035,039 | `b0a5668aa3af12f7a915773a26fb77d147363a9cc8e533705422c3d4ccd76072` |

1.0.7 把验证器列表收成一行。左侧是名称，有备注时在名称下面用一行小字显示，没有备注就不占高度。右侧是缩小后的验证码和小圆形倒计时。只在剩余不超过 5 秒时，才在验证码下面显示「下一段」。编辑和删除放到长按和右侧菜单，点整行仍然复制验证码。编辑页可以查看和修改备注，备注写进条目的 notes，和服务器、扩展一起同步。搜索不区分大小写，同时匹配名称和备注，匹配的字会高亮。签名仍是 1.0.1 起的那把发布密钥。

1.0.7 同时给每条登录项加了 URI 匹配规则。密码库列表、登录分组和搜索结果的更多菜单里有「匹配规则」，可选默认、基础域名、主机、精确、开始于、正则表达式、从不。选择会写到该登录项的每一条 URI 并同步。编辑页原有的 URI 匹配选项保留。没手动改过全局默认的用户仍是「主机」。自动填充服务和无障碍填充先用单项规则，单项是默认时再用全局规则。

1.0.7：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,346,557 | `53f244d2a61c8683a0ff9fadb600d5543529ed659d137893e4295ea31742d7d9` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,225,495 | `6baeee997ad0f2d06a13d60987d3f8b0e108a83e908d5db2fb9f719eb096862d` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,747,712 | `7b0018b16fb4ce0495a7581aeec5b24c094b5a9dd8de913d021a91dffacebda9` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,147,475 | `e75e928d4c962bc69b3d8820a3abbee9d074f2d28ac38fc601b28fc8fc3246f6` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,049,347 | `0841937bd367f77fbaaa82a9c1812394f1899d704d687d3f70ce86cbed4c4368` |

1.0.8 去掉验证器列表里排队叠放的大块「验证码已复制」。连续点复制只在这一行显示一条「已复制 ✓」，大约 1.2 秒后自己消失，没有关闭按钮，并有轻微震动。Android 13 及以上不再额外加应用提示，只留系统自己的剪贴板提示。密码库、搜索、条目详情、验证码页、生成器和自动填充的复制，在 Android 13 以下改成替换上一条短提示，不再排队；Android 13 及以上同样只留系统提示。

1.0.8 同时给登录页加了默认值。还没保存过环境时，自动选中自建并填入 `https://bitwarden.pub.monite.cn`；已经改过的地址不会被盖掉。还没记住邮箱时填 `minxiangnan@qq.com`。这两项都齐了就进入主密码，光标在密码框里。签名仍是 1.0.1 起的那把发布密钥。

1.0.8：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,357,593 | `d943916ae6d5502a92fc561d367e8822ba0b74dde992efa685b40c91a4808fdd` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,236,531 | `da56c7e77793d4a604e1ac4fa1453ced9f88e66174fb16d8cc03e35fb51a5a29` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,758,748 | `b9918b5dbf0bc37a18b7d5fc80a57e3a984f1283fcb1a75067d23df0584ba8c9` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,158,511 | `9df3be58eac21a19b37d9a09eb700a73fb3c38519dce21538a112bb5b89b53d7` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,060,383 | `df99e5694a20983287cfe31c1c351e7b6bb496c7d5a8318713e5da0e2a56b34f` |

1.0.9 给验证器列表加了显示顺序，并和浏览器扩展用同一个字段同步。每条验证器把十进制顺序写进加密备注里的 `zh.totp.order`；密钥相同的登录条目同时写成隐藏自定义字段，编辑页和详情页不显示这个系统字段。没有该字段的条目排在后面，按名称排序。拖动只改被拖动的一条，取前后邻居的中值；间隔太小才把当前列表重新编号。列表顶部可以在「自定义」（默认）和「名称 A-Z」之间切换。自定义模式下用右侧手柄拖动，长按一行仍然打开菜单。菜单里有「上移」「下移」「置顶」。搜索时不能拖动。拖动结束有轻微震动。星标仍然只是「只看收藏」筛选，不把收藏固定在列表顶部，这和扩展现在的做法一致。签名仍是 1.0.1 起的那把发布密钥。

1.0.9：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,369,989 | `cbb6af62a4f18228c9c6673433b2d46766b6fe102df3b5cb77ed2f9a76961b1c` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,248,927 | `5b71e3be08136dbe813374bcebba58d6b09b4a779081c1b7c044931416a01809` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,771,144 | `653e067ca86e88f326d4ff7a6b6c68a8ee6c73df3a3b35de68aa7b17bf65e69c` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,170,907 | `7f9e3743a2955faf5004422db8975f11e6acc8e118cddc0d0f156dd88bd552ee` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,072,779 | `f3ee289186f457cb1f59c7667a5604f518cf13401fcdae5b4a984997c59b74d2` |

1.0.10 把自定义排序的控件放到每一行最前面。拖动手柄在行首，旁边是一键「置顶」。点置顶只改这一条的 `zh.totp.order`，和扩展用同一个隐藏字段以及验证器备注里的 `[[bwmeta:1]]` 同步。已经在最上面的那一条，置顶按钮是淡色且点了不会动。长按菜单仍有「上移」「下移」「置顶」。搜索时，以及切到「名称 A-Z」时，这两个控件都不显示。点名称和验证码仍然复制。拖动一开始和松手都有轻微震动。签名仍是 1.0.1 起的那把发布密钥。

1.0.10：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,371,101 | `78ea80bc499ea426f74f5dc7fc5ccf1e64b7b7358c1bcc29dd846098a9b5b4e4` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,250,039 | `e4e9e631a3bcaa0e22404beb5be2386f1efedf6289d4dc60a7819d935a86b54d` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,772,256 | `9749ccd80078545ce67ef816a283bc820fdadf6d49ddc6461f9221935bc3f3d0` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,172,019 | `dcdceb84cb870398d04a0781fa80d476bd8aaedd90d08b589783c23a6515ac41` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,073,891 | `187636e0275af0a3c45f717a6f941a02ae0325cbefa5b668d6f92972538cb151` |

1.0.11 把验证器列表恢复成干净的一行。平时只有名称、名称下的备注、验证码和倒计时，点一行仍然复制。自定义顺序下，顶部有「排序」；搜索时这个按钮不出现。点「排序」进入排序：行首出现细拖动手柄和小置顶箭头，点一行不再复制，按钮变成「完成」。长按菜单仍有「上移」「下移」「置顶」。拖动或置顶时，其它行用大约 220 毫秒滑开让位；被拖动的一行略微浮起、放大到 1.02，并带陶土色，不用纯黑。系统若关闭动画，这些位移会跟着缩短。顺序仍写在 `zh.totp.order` 和验证器备注的 `[[bwmeta:1]]` 里，和扩展同步。签名仍是 1.0.1 起的那把发布密钥。

1.0.11：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,373,857 | `f867bd27afe8883a810a2f221ab49fdf4fd1a8c2a5f39038483504e1766f45ff` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,252,795 | `2a0c80919eb2b66b6b8a5d21cd6bb9d3b478d13e3725cf210447c6da60a3c909` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,775,012 | `aa0049a336032e63bdef62881aacadf8b69a4aeea593feef6e3b3a335e32ae84` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,174,775 | `516a2f3f6d2e24d5246de0b8902f10e68e7a39f09cfce612b1e5f1dda9318c97` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,076,647 | `4adf160dd6caf2cabbc70380fd13961a5c0cba8d81f7ed17239cd171c601cf4e` |

1.1.0 把整套界面收成同一套暖色设计。页面是奶油色 `#FBF6EF`，卡片是 `#FFFDF9`，填充按钮是陶土色 `#C2552D`，链接、图标和验证码用 `#BA4E29`，正文是 `#3B2A22`，次要文字是 `#7A675B`。深色模式用深暖棕 `#241812` 和卡片 `#32241C`，不用纯黑。最后 5 秒的倒计时和危险确认用 `#C2412D`。验证器列表是一组圆角表面：字母头像、名称、一行备注、等宽分组验证码，末尾是细倒计时环。顶部有搜索、自定义 / 名称 A-Z，以及安静的「排序」。添加放到右下角按钮里，可以选择扫码或手动添加。排序时的位移动画还在。色板写在 `docs/zh-design-system.md`。版本号是 1.1.0（versionCode 13）。签名仍是 1.0.1 起的那把发布密钥。

1.1.0：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,361,625 | `33309d28b095f225df80876ac84036a0288d22ac93aa79f01c0c17192966e7dd` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,240,563 | `072410efdab9585360e0221c03343c96a190a9711d68c61bacd6debece57d09e` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,762,780 | `1d5fb3fd77f56d14ff58d9135eeea588ed7042ce6e6cd6965ffd8731e5d9c58e` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,162,543 | `3b6cb5f3322a868122c85695c6f600226238b4681dbe5819bab94a5db2593a44` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,064,415 | `d7e1394062b28176089ec5af7e91ea554c20354c74fa930b722cd4385480f8c4` |

1.1.1 按 1.1.0 的使用反馈改了验证器列表。每一行不再显示左侧圆头像。名称和备注都完整换行，不再省略。列表始终按用户自己的顺序排列：登录条目用隐藏字段 `zh.totp.order`，独立验证器仍把顺序放在加密备注末尾的 `[[bwmeta:1]]` 里，中值和必要时的重新编号都没变。「自定义 / 名称 A-Z」和「排序 / 完成」都去掉了。长按一行再拖动即可改顺序：拾起时震动，被拖的一行浮起，其它行用大约 220 毫秒滑开让位，靠近列表边缘会自动滚动。系统若关闭动画，这些位移会跟着缩短。点名称或验证码仍然复制，屏幕顶部滑出一枚陶土色胶囊「已复制验证码」，大约 1.5 秒后消失，并有轻微震动。系统关闭动画时它直接出现。读屏会读出这句话。行内不再写「已复制」，底部也不再用提示条确认复制。松手后才写入顺序。原来长按打开的菜单改到行尾的溢出菜单，里面仍有复制、编辑、上移、置顶、下移、收藏和删除。搜索或筛选时不能拖动，避免只对看得见的几条重算顺序。色板仍是 `docs/zh-design-system.md`。版本号是 1.1.1（versionCode 14）。签名仍是 1.0.1 起的那把发布密钥。

1.1.1：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,360,553 | `3d86a030330e0fb74b39f22aa0b6be9f8bd1afb1cd58eed7e26976947f651212` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,239,491 | `d9e38e532377eddde01f326417974541c88e709920f7b2bf18ae18dca4dc9de6` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,761,708 | `528dcb2387000502f3c6e7973901b1a22059a1b8f4acb7b5dd8f21f9f773e85b` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,161,471 | `5f92fe9a3304faf14730447240a44236bb163eb5b5d6968c499524ea3ef082cb` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,063,343 | `e17996d6b994287ee0c7a05c3bf308957278f0b0c62e7be3b06a1fd527e58611` |

1.1.2 从验证器页面拿掉了收藏。行首不再画星标，顶部菜单不再有「只看收藏」，行尾菜单不再有收藏或取消收藏。条目上原来的收藏标记还留在数据里，只是这个页面不显示、也不按它筛选。倒计时不再是验证码旁边的小圆环。验证码下面是一条细圆角进度：底是分割线的颜色，填充是陶土色，大约一秒匀速缩短；最后 5 秒变成暖红 `#C2412D`，旁边只留一个浅色秒数。系统关闭动画时进度直接跳到新位置。名称和备注仍完整换行，长按拖动排序，点一下复制并在顶部显示「已复制验证码」。色板仍是 `docs/zh-design-system.md`。版本号是 1.1.2（versionCode 15）。签名仍是 1.0.1 起的那把发布密钥。

1.1.2：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,363,349 | `19d075d780a8f2cc47d00d5c01ed28e4a408e90eb51df76392a92825c9445fda` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,242,287 | `75cf182539ecb3f1fb28808dc5dd735b8c35cc48cfb87395eb2e9de5e675c251` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,764,504 | `966cbc78da48d289e97b86d8920158a16c8549e1a53cae4e7ca54618cf78599c` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,164,267 | `b3767a50c6bb2f328f4f240254b87eb9ee428770ecfb5923c7900407a79c7f56` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,066,139 | `414541e8ccd10e7e26530cc5a1b09e55354fa385f45793a5d2c9d57886efec8b` |

1.1.3 把验证码、倒计时条和秒数收成同一列。这一列的宽度按六位分组数字「000 000」固定，等宽数字，所以每一行的验证码和进度条左右对齐。进度条和验证码一样宽，两边贴齐。秒数贴在进度条右端，各行基线一致。最后 5 秒出现的「下一段」也和这一列的右缘对齐。名称是原来的三分之二（9.33sp，行高 13），备注不小于 11sp（11sp，行高 15），仍然换行。色板不变。版本号是 1.1.3（versionCode 16）。签名仍是 1.0.1 起的那把发布密钥。

1.1.3：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,365,169 | `d4fdd5dce3aa5a5ec85f4d8c720148b406be933fec58c39324351ee7481ac0e9` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,244,107 | `429f32b7a0774c73767f7286707ef567d67f26138caa074ce9c3c3c593f564b9` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,766,324 | `4bab879ad9857b80bcf076ded9f93e52fbb3bd228dddcdd191d9c349fcd7787b` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,166,087 | `833fc093f2a3d4d022bbd13448c5fe410b94fa05aca1468a92973a41692f8e23` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,067,959 | `8eac0d900d0fc175154c7eaa3b1bd05cbf71a4ee432d1396fcab8ea79124f6a3` |

1.1.4 把验证器行的名称改成 12sp、中等字重、行高 16。备注是 11sp、常规字重、浅色、行高 15。名称不小于备注，颜色也更深。「下一段」和秒数放在同一行，秒数仍贴着验证码列的右缘，这一行不再被多出来的一行撑高。验证码、进度条和秒数仍是同一固定列。色板不变。版本号是 1.1.4（versionCode 17）。签名仍是 1.0.1 起的那把发布密钥。

1.1.4：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,365,533 | `5702902804db1d3d7f3623b019c2107d55c897826d4ba673913c69bcaa42fecd` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,244,471 | `7b8f90260dd5c77d7051d469305965f5fd7368fd233aedc18adb5487adcb2dd8` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,766,688 | `c9851e2c195954c04bfa44b1024d378fffd40fa468ecde12d646618b94910075` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,166,451 | `ae04c20265c0224c5bcc4812cd1efd8c4ce603342ff36cd6965be0a5593aafdf` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,068,323 | `fb78185f0ba4a31ddf0fa7b692e17027c8639b5f98fb85ef17f0cc9e4956f8c8` |

1.1.5 给验证器加上可编辑分组，存储和浏览器扩展 1.3.7 相同。条目的分组 id 写在备注尾部 `[[bwmeta:1]]` 的 `zh.totp.group`。分组目录是一条随条目同步的隐藏验证器记录，键是 `zh.totp.catalog`，不会显示成验证码，也不会被导出。未知的 bwmeta 键和 `zh.totp.order` 都会保留。列表按分组折叠，折叠状态只存在这台设备上。「未分组」排在最后；没有命名分组时列表保持平铺。分组管理可以新建、重命名、用上移下移排序，删除要确认两次，条目回到未分组，不会被删掉。行菜单和编辑页可以指定分组。长按在组内拖动排序，拖过分组标题就进入那一组。搜索跨所有分组。顺序计算和扩展一样，步长 1000。色板不变。版本号是 1.1.5（versionCode 18）。签名仍是 1.0.1 起的那把发布密钥。

1.1.5：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,415,753 | `ea15e9844f836a80dd1f20e3b3a5516f882fc654af8321c66b19b9d9b6dd6f7b` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,294,691 | `b55cd96d8b4612ad82b9ce39aa2d298f5b2bc1a5f51ac35d3f118eaf053f28a6` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,816,908 | `0611dba0654a4817aa3d1378a3d1ab9d448751b5e8b8c1c681c041f4c3802285` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,216,671 | `268ed21a79597977676e96554b298380a21d824480b2bf2679a8a55a161dc672` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,118,543 | `bcc9301c84cb3ad2bc84b4756953d06c0ebc0297d860fb6a2fdfce3d2a5821a9` |

1.1.18 在密码库列表和搜索结果里，给已经开启二次认证的登录加上赤陶色盾牌。登录上存了 TOTP 密钥，或者验证器里有关联到这条登录的条目，就会出现；不按用户名猜测。详情页标题、收藏星前面也有同一枚盾牌，读屏是「已开启二次认证」。标记在整理列表时算好。其他类型没有这个标记。不会自动锁定，同步仍是实时的。版本号是 1.1.18（versionCode 31）。签名仍是 1.0.1 起的那把发布密钥。模拟器上核对了列表、搜索和详情。记录在 `docs/dogfood/1.1.18.md`。

1.1.18：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 44,160,473 | `58a822c114d409282f1b8f1a8c9f0ed4d2849fc19f0990c72e7c1aa43aaf3931` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 41,639,743 | `771917b4b714e01ba7aeba5df39e138bfef037c6427cffee8ca88678df6ac641` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 44,333,284 | `b85a39f0162bbb72b7915daccfee5468a6ed476260a9d2e454c2884bff86db05` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 44,752,591 | `0ef2dfefb89b41eccc044d3e295f89284488f882231471853a9f37cacafde2aa` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 78,896,027 | `496b5a4338876520c321da2e1ee7302622a336baf1c7bdc31067cc5eafd293ed` |

1.1.17 能在省略 `MasterPasswordUnlock` 的 Vaultwarden 上解锁，同步时不再因为密码 `data` 是对象而把整库丢掉。验证器接口返回 404 时不再崩溃，并说明这台服务器还没有验证器同步；登录上解除关联时，即使单独建验证器记录失败，也会拿掉登录上的验证码并给出说明。添加菜单里有 SSH 密钥，银行账户、驾驶证、护照在服务器没下发新类型开关时也会出现。不会自动锁定，同步仍是实时的。版本号是 1.1.17（versionCode 30）。签名仍是 1.0.1 起的那把发布密钥。模拟器上对带 `/api/authenticator` 的自建 Vaultwarden 跑完了登录、芯片、九类条目的新建改名删除恢复、验证器同步分组和解关联、生成器、设置、自动填充的填入和保存、第二台客户端同步。记录在 `docs/dogfood/1.1.17.md`。

1.1.17：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,527,721 | `84cb85800df3e1535e4ad1e69581faf5339c0ae469c8f6cbe658baa3801adce0` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,406,659 | `a1cc8aa5db0dcddba01256dc37585b3f9e2deb9a5095b074c0e1015bf60b9c8f` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,928,876 | `6f9a7d4faa54a15ace355cfb7aa136cc72856fa03c56e39a4a12d9185c51d074` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,328,639 | `6460c087065d8bf714d0852aa4cb5de5716eb2bb1531cf79ac2745f347da697f` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,230,511 | `11b82e39d6f862b85079c95f9e35563218c8edb50a1f71d7e82b568ca00399ac` |

1.1.16 查看和编辑条目时，登录密码、通用密码内容、卡号和安全码、隐藏自定义字段、SSH 私钥默认直接显示明文，眼睛仍可点一下藏起来。开了主密码二次验证的条目仍要先输入主密码，通过后才显示明文。密码库选项里新增「查看和编辑时默认显示密码」，默认打开，只存在这台设备上。明文用等宽字体，0 加下划线，O 和 I 用另一种颜色，l 加下划线，避免 0/O、1/l/I 看混。不会自动锁定，同步仍是实时的。版本号是 1.1.16（versionCode 29）。签名仍是 1.0.1 起的那把发布密钥。1.1.15 已经发布，所以这次没有改写 1.1.15。对 Vaultwarden 的整库增删改查模拟器矩阵这次仍没有跑。

1.1.16：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,522,517 | `f4cb6096254821ccc79891194b5e9129d9bcfc39c289592b8bcf168fc820c33c` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,401,455 | `2f9121cb3bcf4047ca71482aa54c0c00a21972d48b83e02bc96888597b18690b` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,923,672 | `774b9140318068ae7931cdb37d891c387367115298d109d238ccff21afec35dd` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,323,435 | `1d54bd90fd1afa966f5fb6ee43fcc2e139c6ec15f7f65fc53d9ff7632d862116` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,225,307 | `6d8824381bf893b1e89dc32296a63d0a04688d7ca30329b87d10e3f17147097f` |

1.1.15 让保存失败时弹出服务器原话。以前密码库和文件夹保存如果返回的不是客户端认识的 `message` 字段，对话框只写「发生错误」。现在会读出 `Message`、`ValidationErrors`、`error_description` 和 `ErrorModel` 里的第一句。登录写回验证码、验证器保存也把这句带出来，不再只说「没有写回登录」。不会自动锁定，同步仍是实时的。版本号是 1.1.15（versionCode 28）。签名仍是 1.0.1 起的那把发布密钥。

1.1.15：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,516,429 | `7ad9bba1bc08609225d1a272f4f676cd87e3a4f35d5ca75f53a43551d37421e9` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,395,367 | `1cd68c3b276d7578b4c169d0d3c0da057e9572ae811ab8893604074d291a2188` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,917,584 | `01af2a0de0231e3b54034f745cf126fcfb48c709889772fb1dc16fc09593c76e` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,317,347 | `9c6409388c26e4fd3bf80a376c3f6cc4bee234617cffbbf58fde7350ccd059b1` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,219,219 | `f58b3b294ab93ffaf73be4a9a6248db7b07079a98f52aa4ead24cd198a6127c7` |

1.1.14 收掉了密码库列表卡片外面漂着的橙色「复制全文」。收藏夹、未归类、类型筛选、条目列表和搜索里，复制都改到卡片里面：主密文（通用密码是全文，登录是密码）在条目右侧的复制按钮，用户名、验证码和备注仍在溢出菜单。通用密码的复制仍走原来的备注复制，开了主密码二次验证时会先弹出确认。条目详情页里的复制按钮没动。不会自动锁定，同步仍是实时的。版本号是 1.1.14（versionCode 27）。签名仍是 1.0.1 起的那把发布密钥。

1.1.14：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,512,049 | `cf412f9ae1c45fdf2af2119dde2b0cea9e1fb01d3f133aa5cb37d2be758534d6` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,390,987 | `c4e9854fd21ddf9cd97ebf3f2e0aac3e7e19a7ac04125bee9df7f82188454104` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,913,204 | `305acf57d7677605fa3421d71afbf60e29315c038ff383460b9bdcb687e48b67` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,312,967 | `abd87fc6e2e6f94ef97d52e29c9d0505abd8f9ed386ad9b5b3f25312950aa1e9` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,214,839 | `96835f5f84a694fefaf41a21159ea8732c7d658bea38d5eedfd043b9656bc927` |

1.1.13 拿掉了密码库里那块又高又占地方的「类型」。搜索按钮下面改成一排可以横滑的筛选标签，样式和验证器分组一样：全部、登录、通用密码、支付卡、身份、安全笔记、SSH 密钥，每种后面带数量。没有条目的类型不显示；如果库里只有一种类型，整排也不显示。选中是赤陶底，没选中是描边，大约 32dp 高。点一下就在当前列表里筛选，选择记在这台设备上，不上传。银行账户、驾照和护照有条目时仍会出现在这排末尾。通用密码的主密码二次验证还在。不会自动锁定，同步仍是实时的。版本号是 1.1.13（versionCode 26）。签名仍是 1.0.1 起的那把发布密钥。

1.1.13：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,511,709 | `c2e61971bbf7be6ed19545c16616862d444e37f00941c61b7db37dcf011b50c9` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,390,647 | `d6d00e000d3faf2d10bb175c9ecab83532f225b52b1ae87f87c388cdd3c4b07a` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,912,864 | `fb8d6c45a3a0b8c95b46f879bbf6238e8f3fb8dbaebf4f5336d534586adcace2` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,312,627 | `4ada989ddbf1ddfd35bd22f6fbef3aabbc8fc312e87836735c3ac33f8ef9ab53` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,214,499 | `8fe0b29363a89898054fab1355c4161de80b28903c4e42abf1887d19c870b28e` |

1.1.12 在密码库列表最上面加了可折叠的「类型」。里面按数量列出登录、通用密码、支付卡、身份、安全笔记和 SSH 密钥，没有条目的类型不显示。通用密码是笔记尾部 `zh.kind=generic` 的安全笔记，不再算进安全笔记。分组目录（`zh.totp.catalog`）不进入这些数量和列表。点一行打开对应的筛选列表。通用密码的编辑页有「主密码二次验证」。打开之后，查看、显示、复制和编辑都会先要求主密码，列表里也不再露出内容摘要。不会自动锁定，同步仍是实时的。版本号是 1.1.12（versionCode 25）。签名仍是 1.0.1 起的那把发布密钥。

1.1.12：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,506,733 | `db3214ad3fa26440c66e00e41d4afcd6be79be0302fc7538aa7e0ff9b1e86849` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,385,671 | `89ba8ba16344c9ebd7cfe77607c8932eeb82822e45e69dd33bde89ea6e5deb55` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,907,888 | `3a03d0eb05ccb94b5a40e23daeab58441c63b1ba3835e652345d40d2e13c261f` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,307,651 | `e87f85c7d1965c424a7a2da3f6d9ab9f8d708064be26b288f1f1b277120e0845` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,209,523 | `c881cc42571acd6b7a2a5c65806dba49a8bad08beeb2c4c0e64773a7fb016de1` |

1.1.11 把验证码倒计时从整页刷新改成数字自己走。验证器列表不再每秒重算每一行，密码库条目和验证码列表的圆环也只刷新倒计时。生成验证码改在后台进行，只在窗口切换时更新。验证码列表补了稳定的列表键。溢出菜单和分组标签的点按区域至少 48dp，标签外观仍约 24dp。登录关联卡片的按钮会换行，解除关联用错误色，并且仍然要确认。关联对话框用奶油底。品红色标记改成赤陶。不会自动锁定，同步仍是实时的。版本号是 1.1.11（versionCode 24）。签名仍是 1.0.1 起的那把发布密钥。

1.1.11：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,497,149 | `2b686a2c8e5df847c75062ce7448eb09801c575542776d978460707ec5a784d9` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,376,087 | `adfcf5f5a149f4d42741e52185beecac33a6c4c8a2e00c1e21574bc108ac17a3` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,898,304 | `92426be6adbbed3ed83158ba39d86c81d90d3b99e37bfcdd8b5b06bd016c5b20` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,298,067 | `ba23b8cff38a0e6f44d79704069ab40f5a3e12ce801ff5ba052f7b36c482fffa` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,199,939 | `717b56a316716f9c87ff2199fe04884ca8e80cebfcf6f0d0107be9564a539382` |

1.1.10 把登录里的验证器密钥改成和验证器双向关联，规则与浏览器扩展 1.3.13 的 `docs/zh-authenticator-link.md` 相同。带可用密钥的登录会出现在验证器列表里，标「已关联登录」，点一下回到那条登录。密钥相同，或笔记尾部写了 `zh.totp.login` 的独立验证器条目会藏起来，不删除。在验证器里改名称或密钥会写回 `login.totp`。登录编辑页改成关联卡片：可以「从验证器选择」，或扫码、粘贴「新建」，名称默认用账号。已关联时只读显示验证码和倒计时，可以复制、在验证器中打开、更换或解除关联。解除关联要再确认一次，验证器条目还在。一条验证器只绑一条登录。版本号是 1.1.10（versionCode 23）。签名仍是 1.0.1 起的那把发布密钥。

1.1.10：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,491,741 | `b1c326dc4ca8bbd0849ac69bd69bfcccc889da3f92f9d7e224ab95ec5fdc312e` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,370,679 | `81b2b0d6cbd87864eea9dbbcc4ca55239585a6cb0831e20286b0291d02bf9d48` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,892,896 | `6c2465ce0d5f323e1dc93dfb087cc51761ed8c077c38c705e9e99a74687d8ab6` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,292,659 | `5bd489e57a0b4c14b3e7ceee0078f7a24c8d62093d931b8520a423653a7f655a` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,194,531 | `19a3962817d736bebfccf72888c40e92d75339bb00e20804eac5923b48a5a91e` |

1.1.9 把验证器的横向分组标签缩小约一半。标签本身大约 24dp 高，字号 12sp，左右内边距 8dp，标签间距 6dp。点按区域仍至少 40dp。选中仍是赤陶填充，空分组仍更淡。版本号是 1.1.9（versionCode 22）。签名仍是 1.0.1 起的那把发布密钥。

1.1.9：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,448,977 | `5ea896baebaec67cd58bd727a4fa6e194b90fb90ff836855591dce8024a51472` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,327,915 | `c474cdb476db3f5c1d83a73825d7511a875f632c3f85e0cd5b3384263eaf1762` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,850,132 | `c400bd27df732da21e4960e7e9a16e31e4707b722b28fc4a4160b0250e10af13` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,249,895 | `8a3c9d06ceff72db9ec7a825c9279dbd3804871414e0a9e5ff6212011ed024b1` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,151,767 | `f056e0c89d357dc4964b44b26933ae1a95bc45be0797d46d2094873e83487659` |

1.1.8 把应用内更新做成一张卡片。顶部是「发现新版本」和「当前版本 → 新版本」。说明默认四行，可以展开，展开后在卡片里滚动。底部固定一枚圆角赤陶「立即更新」和一枚描边「稍后」，下载时同一位置显示进度和百分比，失败后主按钮变成「重试」。小屏、横屏和大字体时按钮也留在卡片里。说明里的换行会保留，`#` 标题和 `**粗体**` 会加粗。确认对话框改成同样的实心主按钮和描边次按钮。描边按钮用暖色边，提示条用深棕底配奶油字，底部弹窗用卡片色。以后写发布说明保持几行。版本号是 1.1.8（versionCode 21）。签名仍是 1.0.1 起的那把发布密钥。

1.1.8：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,448,737 | `80fbaa94565633af6f6721f2424dc9d27048013be2dc072f5177a160bac93010` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,327,675 | `863ec3b609188259dd2cc1fc3b7e3769381b158794eeb4118d6f53c6a138b7e6` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,849,892 | `34733fcf7c197ee9511887f2d95eb704de094d68947b9c2e1e866611eb14ddc2` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,249,655 | `2447acec2ea29d5a8c282df336d99ddae7ec6302492bf3e2da921f2648e2869f` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,151,527 | `8eb5e6703a6fdcd5c22b60eb58096b2972f346bc96224a770e7ed77181a0060e` |

1.1.7 的底部导航是密码库、验证器、生成器、设置。验证器在第二位，图标和选中态不变，返回、深链接和上次打开的页面仍按各自的页面栈工作。条目的 ⋮ 菜单只留「移动到分组」，点开后底部列出其他分组，不含当前分组；已经在分组里时还有「移出分组」，分组多时可以滚动。新建菜单增加「通用密码」：名称、可显示或隐藏的多行内容、可选文件夹。它仍是安全笔记（type 2）。`minxiangnan/bitwarden-clients` 的 `docs/zh-generic-password.md` 当时还不在主分支或打开的 PR 里，所以内容写在 notes，尾部是 `[[bwmeta:1]]{"zh.kind":"generic"}`，未知键保留。普通安全笔记没有这个标记，显示和复制都不变。列表用钥匙图标，名称下面是内容摘要，点「复制全文」会复制去掉尾部后的全文，并在顶部弹出「已复制」。登录和编辑页的输入框有暖色描边，只有焦点或悬停才是赤陶；密码圆点和图标是深棕。泄露检查出次数大于 0 时，对话框改成琥珀色「存在风险的密码 / 立即更改」。文件夹在没选中时显示「无文件夹」，箭头用主题色。插图里残留的青色改成暖灰。验证器的纵向折叠分组改成搜索框下面一排可以横滑的标签。「全部 N」、各个分组的名称和数量、「未分组 N」排在一行。选中是赤陶填充，没选中是描边，没有黑色。空分组仍然显示，只是淡一些。默认是「全部」，下面的验证码直接平铺。点一个分组只显示那一组，这个选择记在本机，重启和切换页面后还在。行尾的「编辑」打开分组管理，新建、重命名、排序和删除都还在，删除仍要确认两次，条目回到未分组。长按可以在「全部」里调整总顺序，也可以在单个分组里按该组的相邻条目调整顺序。存储格式没变：`zh.totp.group`、`zh.totp.order` 和分组目录记录，和扩展互通。没有命名分组时不显示这排标签，列表保持平铺。色板不变。版本号是 1.1.7（versionCode 20）。签名仍是 1.0.1 起的那把发布密钥。

1.1.7：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,441,209 | `77cbfb156264568a258a8497795a13af166860fa194c23d66a85d4c7567a6708` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,320,147 | `a60c75ece7ca3bb74378ea3e5eec8b71e9be928a8320cd8c31b6768ad1257a2e` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,842,364 | `dfd591aea504d3d05ba222c1794ae190950ca1b4d26764adbf2ede33c80bb780` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,242,127 | `332a5a5f3deb8e90b6c29d957823cdabb4484a4da5c88d6610d8fa1da9ca6d03` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,143,999 | `7570cf02c479ca0931e87a96fa6af9ba5b97e0d8e06c76c8c627e994c19fa6c9` |

1.1.6 让生成器记住上一次生成的密码和用户名。打开生成器、切换标签、回到前台或旋转屏幕都不会重新生成；只有第一次没有旧值，或者点刷新，才会生成新的。长度和字符集的改动在下一次手动刷新时生效，用户自己改选项时也可以立刻重算。复制后顶部出现和验证器一样的气泡，「密码已复制」或「用户名已复制」，带轻触反馈，不再额外弹底部提示。色板不变。版本号是 1.1.6（versionCode 19）。签名仍是 1.0.1 起的那把发布密钥。

1.1.6：

| APK | 大小 | SHA-256 |
| --- | --- | --- |
| `com.minxiangnan.bitwarden.zh-arm64-v8a.apk` | 46,427,281 | `86cce543c559fe677e08bdd19c713f3befb294edbc014697769e4b3a4c3b4a0d` |
| `com.minxiangnan.bitwarden.zh-armeabi-v7a.apk` | 43,306,219 | `69cd41edaebee084d298c60b5e4629f3c3ab177dd0028a2b3f7362365a4c4187` |
| `com.minxiangnan.bitwarden.zh-x86_64.apk` | 45,828,436 | `d2e646e6d7bb3de6fd62d099f3e9ae450daf9c9b0811c5588e4b17886a33f935` |
| `com.minxiangnan.bitwarden.zh-x86.apk` | 46,228,199 | `00bb0ee4ae42b51a61f0a247f480294f521790a0cb3a346b56e3ec1a02e1c7ed` |
| `com.minxiangnan.bitwarden.zh.apk`（universal） | 86,130,071 | `93d34458b724bc010e13d8d360b046bb58baae6f1b23057fd58b4fd137959ec2` |
