# 小廖自用 · TVBoxOS-Mobile 手机定制版

这是一个**只在 Android 手机上使用**的个人定制分支，基于 XiaoRanLiu3119 的 MBox 手机版（TVBoxOS-Mobile）。
保留原来的竖屏界面、底部导航、订阅/站点体系、点播与直播、投屏和本地播放；不把它改造成电视盒子版。新版内置了 3 个订阅地址，但**不内置、不托管任何视频文件**，播放内容全部来自第三方站点。

> 仅供个人学习、测试与自用。请只加载自己信任、且来源合法的配置、Jar、JS 与播放地址。

## 内置订阅

首次安装默认选中「小廖主源」，右上角/订阅管理里可以切换内置源或继续添加自己的订阅。内置清单只在升级时追加缺失项，**不会覆盖老用户已有订阅和当前选择**。

| 列表名称 | 订阅地址 | 说明 |
| --- | --- | --- |
| 小廖主源 | `https://tv.alenliao.fun/` | 小廖提供的订阅配置。2026-12-27 检查：配置可正常拉取（39 个站点，全部为 Jar 源）。其 `spider` 指向的 `http://tv.laohu.cool/lh250711.jar` 已无法解析；App 内做了兼容，改用同 MD5 的公开镜像 `Grovin720/X/lh250711.jar` 下载，并按配置给出的 MD5 `9ab53f593c034c2b80cdc9f4c785a6f3` 校验后才加载。建议后端尽快把 spider 换到自己的稳定地址。 |
| 绿色直连源 | `https://chhjb.github.io/cms-monitor/data/tvbox-sites-clean.json` | 来自公开项目 `chhjb/cms-monitor` 的「净版」订阅，排除了标注为黄色的源。全部是 type 1 直连 API，不依赖 JAR；当天更新，抽查 48/48 个接口返回正常 JSON 列表。 |
| 周更测活源 | `https://cdn.jsdelivr.net/gh/meirichao/tvbox-pipeline@main/tvbox.json` | 来自公开项目 `meirichao/tvbox-pipeline`，每周自动测活直连采集站。12 个站点均为 type 1，不依赖 JAR；抽查 11/12 个接口正常，1 个超时。为方便国内网络，配置走 jsDelivr CDN（实测返回 6298 字节的最新 JSON）；若 CDN 不可用可切换其他源。 |

说明：以上「正常/可用」仅指 2026-12-27 本机经代理做的 HTTP 与 JSON 格式抽查，不等于每个影片都能播，也不代表内容已获授权。第三方订阅由各自维护者控制，随时可能变更、失效或加入推广/违规内容；本项目与它们没有关联。配置里的 `ads` 广告域名会由 App 的广告过滤逻辑读取；不要把含不明 JAR 的订阅当作可信代码。

以后若继续新增内置地址：把地址和显示名分别追加到 `res/values/strings.xml` 的 `api`、`api_names` 数组，并递增 `App.BUILTIN_SUBSCRIPTION_REV`，已安装的旧版本才会在升级时自动补入新项。

## 和原版、上游的关系

- 手机版基线：[XiaoRanLiu3119/TVBoxOS-Mobile](https://github.com/XiaoRanLiu3119/TVBoxOS-Mobile)（MBox，原仓库已归档）。
- 共同源头：[q215613905/TVBoxOS](https://github.com/q215613905/TVBoxOS)，目前仍在更新，但已明显转向电视/盒子，并加入 Python 源、弹幕、局域网传输等另一套实现。
- 两条线在 2023-07-25 的 `fdc44e2c` 分叉。手机版有 288 个自己的提交，上游之后有 547 个提交，两边同时改过的文件有 172 个；直接 `merge upstream/main` 会冲击手机版界面和交互，因此本分支**不整包合并上游**，只逐项移植对手机版安全、兼容性收益明确的小改动。

已从上游移植的改动（保留提交出处）：

| 上游提交 | 内容 | 在本分支的落点 |
| --- | --- | --- |
| `01c0d055` | 配置加载兼容性：跳过缺少 `key` / `type` / `api` 的残缺站点，避免整份配置解析失败 | `ApiConfig.parseJson` |
| `a4fc6ee5` | 用 `UriUtil.resolve` 正确解析配置里的 `./`、`../` 相对路径 | `ApiConfig.fixContentPath` |

## 小廖自用定制内容

- 桌面显示名、启动页、通知渠道、远程页面与关于页品牌统一为「小廖自用」。
- 独立包名 `com.xiaoliao.tvbox`，可与原版 MBox / TVBox 并存安装；代码包名不变，便于后续同步修复。
- 个人版本号 `1.1.1-xiaoliao.2`（`versionCode 33`）。
- 内置 3 个可直接切换的订阅并带有明确名称；从上一版升级时自动补齐，不重置已有个人配置。
- 为「小廖主源」当前失效的 JAR 地址增加 MD5 校验的镜像回退；这是兼容措施，不改变订阅本身的内容。
- 新图标与启动画面：珊瑚橙渐变的「廖」字图标 + 播放徽标；生成脚本为 `scripts/generate_brand_assets.py`。
- 使用自己的发布签名；密钥与密码不入库。
- 构建与 CI 更新为可用配置，继续只产出 **arm64-v8a、Android 7.0+** 的手机 APK。
- 修复已失效的构建依赖：原 `DLNA-Cast:dlna-dmc:V1.0.0` 已从 JitPack 下架，迁移到同作者的 `DLNA-Cast:dmc:v2.0.0`，改写投屏调用（`connectDevice` → `SetAVTransportURI` → `Play`）、只搜索 MediaRenderer 并补充成功/失败提示；同时排除 Jetty 带入的重复旧 Servlet 类。
- 保留 AGPL-3.0 许可证及关于页中的原作者、上游项目署名。

## 本地构建

已验证环境：Windows 11、JDK 17、Android SDK Platform 33、Build-Tools 33.0.2、Gradle Wrapper 7.3.3。

1. 准备自己的签名。把 PKCS12/JKS 放到已被忽略的 `keystore/`，并在项目根目录创建同样被忽略的 `keystore.properties`：

   ```properties
   storeFile=keystore/xiaoliao-release.jks
   storePassword=你的密钥库口令
   keyAlias=你的别名
   keyPassword=你的密钥口令
   ```

2. 设置 `JAVA_HOME`、`ANDROID_HOME` 后运行：

   ```bat
   gradlew.bat :app:assembleRelease
   ```

   输出位于 `app/build/outputs/apk/release/`。没有 `keystore.properties` 时仍可产出未签名 release 包用于检查，但不要拿去覆盖安装。

## GitHub Actions

`.github/workflows/android-build.yml` 在推送到 `main` 或手动触发时构建并上传 APK 工件。需先在仓库 Actions secrets 配置：

- `XIAOLIAO_KEYSTORE_BASE64`：发布密钥库文件的 Base64
- `XIAOLIAO_STORE_PASSWORD`：密钥库口令
- `XIAOLIAO_KEY_ALIAS`：密钥别名
- `XIAOLIAO_KEY_PASSWORD`：密钥口令

构建产物只存在 Actions Artifacts 中，不入 Git。备份好自己的密钥；更换签名后将无法直接覆盖安装旧的自用版本。

## 使用边界

手机版会以应用权限在本机执行配置提供的 JAR/JS 源，并带有本地 HTTP 辅助服务。内置订阅同样属于第三方来源，尤其 Jar 源拥有应用权限；请自行判断是否信任，不要在存放敏感资料的手机或不信任的网络上使用。许可证见 [LICENSE](LICENSE)。

## 致谢

- [XiaoRanLiu3119/TVBoxOS-Mobile](https://github.com/XiaoRanLiu3119/TVBoxOS-Mobile)：手机版 MBox 的直接来源。
- [q215613905/TVBoxOS](https://github.com/q215613905/TVBoxOS)：持续维护的上游。
- [CatVodTVOfficial/TVBoxOSC](https://github.com/CatVodTVOfficial/TVBoxOSC)：TVBox 开源源头之一。
