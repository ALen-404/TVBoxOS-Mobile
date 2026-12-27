# 自用 · TVBoxOS-Mobile 手机定制版

作者：小廖

这是一个**只在 Android 手机上使用**的个人定制分支，基于 XiaoRanLiu3119 的 MBox 手机版（TVBoxOS-Mobile）。
保留原来的竖屏界面、底部导航、订阅/站点体系、点播与直播、投屏和本地播放；不把它改造成电视盒子版。当前内置 3 个订阅地址（2 个直连源 + 1 个带 Jar 的线路），但**不内置、不托管任何视频文件**，播放内容全部来自第三方站点。

> 仅供个人学习、测试与自用。请只加载自己信任、且来源合法的配置、Jar、JS 与播放地址。

## 内置订阅

首次安装默认选中「绿色直连源」，在「我的 → 订阅管理」里可以切换内置源或继续添加自己的订阅。升级时只补充缺失的内置项，**不会覆盖老用户自己的订阅和当前选择**。

> 2026-12-27 更新：`https://tv.alenliao.fun/` 因配置拉取后无法正常更新/播放，已从内置清单移除，相关 Jar 镜像兼容代码一并删除。从 `1.1.1-xiaoliao.2` 升级时，如果它仍是当前选中源，App 会自动移除该自动写入的内置项并切换到「绿色直连源」；你自己添加的其他订阅不受影响。

| 列表名称 | 订阅地址 | 说明 |
| --- | --- | --- |
| 绿色直连源 | `https://chhjb.github.io/cms-monitor/data/tvbox-sites-clean.json` | 来自公开项目 `chhjb/cms-monitor` 的「净版」订阅，排除了标注为黄色的源。全部是 type 1 直连 API，不依赖 JAR；当天更新，抽查 48/48 个接口返回正常 JSON 列表。 |
| 周更测活源 | `https://cdn.jsdelivr.net/gh/meirichao/tvbox-pipeline@main/tvbox.json` | 来自公开项目 `meirichao/tvbox-pipeline`，每周自动测活直连采集站。12 个站点均为 type 1，不依赖 JAR；抽查 11/12 个接口正常，1 个超时。为方便国内网络，配置走 jsDelivr CDN（实测返回 6298 字节的最新 JSON）；若 CDN 不可用可切换其他源。 |
| FongMI线路 | `https://gh-proxy.com/raw.githubusercontent.com/gaotianliuyun/gao/master/0827.json` | 取自 `https://gitlab.com/noimank/tvbox/-/raw/main/tvboxmuti.json` 的第 6 条线路（仅规范了斜杠）。33 个站点：6 个 type 1 直连 + 27 个 type 3 Jar 源。实测配置与 `./jar/custom_spider.jar`（266777 字节）可下载，Jar 的 MD5 与配置值 `41c87635d7592069884a5dafa12acabe` 一致。App 已支持以订阅地址为基准解析 `./`、`../` 的 spider/Jar/JS 地址，并在下载 Jar 后校验 MD5。 |

说明：以上「正常/可用」仅指 2026-12-27 本机经代理做的 HTTP 与 JSON 格式抽查，不等于每个影片都能播，也不代表内容已获授权。第三方订阅由各自维护者控制，随时可能变更、失效或加入推广/违规内容；本项目与它们没有关联。配置里的 `ads` 广告域名会由 App 的广告过滤逻辑读取；不要把含不明 JAR 的订阅当作可信代码。

关于 GitLab 多线路索引：`tvboxmuti.json` 本身是 `{"urls":[...]}` 清单而不是单份 TVBox 配置，不能直接作为站源加载。清单里的 15 条线路逐条检查后，有返回 HTML/图片/404/502 的，有只是裸采集 API 的，也有依赖 Python 源、旧版无法识别的加密内容或已失效 Jar 的；因此没有把整份清单生硬塞进内置订阅，只收录了其中结构、文件与 MD5 都核验通过的「FongMI线路」。以后该清单若更新，需要重新检查后再补入。

以后若继续新增或删除内置地址：同步维护 `res/values/strings.xml` 的 `api`、`api_names` 数组，递增 `App.BUILTIN_SUBSCRIPTION_REV`，并在迁移逻辑里处理旧安装中被移除的自动内置项，已安装的旧版本才会正确升级。

## 和原版、上游的关系

- 手机版基线：[XiaoRanLiu3119/TVBoxOS-Mobile](https://github.com/XiaoRanLiu3119/TVBoxOS-Mobile)（MBox，原仓库已归档）。
- 共同源头：[q215613905/TVBoxOS](https://github.com/q215613905/TVBoxOS)，目前仍在更新，但已明显转向电视/盒子，并加入 Python 源、弹幕、局域网传输等另一套实现。
- 两条线在 2023-07-25 的 `fdc44e2c` 分叉。手机版有 288 个自己的提交，上游之后有 547 个提交，两边同时改过的文件有 172 个；直接 `merge upstream/main` 会冲击手机版界面和交互，因此本分支**不整包合并上游**，只逐项移植对手机版安全、兼容性收益明确的小改动。

已从上游移植的改动（保留提交出处）：

| 上游提交 | 内容 | 在本分支的落点 |
| --- | --- | --- |
| `01c0d055` | 配置加载兼容性：跳过缺少 `key` / `type` / `api` 的残缺站点，避免整份配置解析失败 | `ApiConfig.parseJson` |
| `a4fc6ee5` | 用 `UriUtil.resolve` 正确解析配置里的 `./`、`../` 相对路径 | `ApiConfig.fixContentPath` |

## 自用定制内容

- 软件名统一为「自用」：桌面显示名、启动页标题、通知渠道、远程页面与关于页标题均不再带个人名字；作者「小廖」只标注在关于页和本说明中。
- 独立技术包名沿用 `com.xiaoliao.tvbox`，可与原版 MBox / TVBox 并存安装并直接覆盖升级旧版；代码包名不变也便于同步修复，包名不属于界面品牌。
- 个人版本号 `1.1.1-ziyong.4`（`versionCode 35`）。`xiaoliao.2`、`xiaoliao.3` 是历史版本名；CI 里的 `XIAOLIAO_*` Secrets 是沿用下来的技术标识。
- 内置 3 个可直接切换的订阅并带有明确名称；升级时自动补齐，不重置已有个人配置，`rev 2` 迁移会清除旧版自动写入但不可用的 `tv.alenliao.fun` 并切到可用源。
- 支持订阅内 `./`、`../` 相对地址解析（`spider`、站点 `jar`、type 3 的 JS 地址），用于兼容现代订阅配置，不再把相对路径直接交给网络层。
- 下载带 MD5 的 spider JAR 后先校验摘要再加载，校验失败不会进入运行时。
- 新图标与启动画面：图标改为无文字的珊瑚橙渐变底 + 中央圆形播放键，不再包含「廖」字或姓名；启动页标题为「自用」+ TVBox 手机版副标题。生成脚本为 `scripts/generate_brand_assets.py`。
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
