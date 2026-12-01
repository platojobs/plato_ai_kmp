# 拾光生活（shiguang-life）

简体中文 | [English](README.en.md)

一个单模块 Android 本地生活示例应用：浏览商家、搜索、按距离排序、选服务下单、订单状态流转、优惠券抵扣、消息、收藏与设置。Gradle 根项目名为 `plato-ai-kmp`，但仓库目前只有 `:app` 一个 Android 模块，不包含 Kotlin Multiplatform 目标；应用包名为 `com.platojobs.life`，应用名为「拾光生活」。

## 功能与页面

| 页面 | 实际功能 |
| --- | --- |
| 首页 `HomeFragment` | Banner 自动轮播（可配置跳转搜索关键词或指定商家）、8 个品类入口、限时好价、商家推荐、下拉刷新、离线提示 |
| 附近 `NearbyFragment` | 申请定位权限，按位置计算距离并排序；支持综合/距离/评分/销量排序，未授权时降级 |
| 订单 `OrdersFragment` | 全部/待付款/待使用/已完成/已取消筛选，顶部搜索框可按商家、商品、订单号与备注过滤，列表操作与下拉刷新；待使用订单可申请退款；支付时选择微信/支付宝/余额 |
| 订单详情 `OrderDetailActivity` | 状态卡片、到店核销码（二维码 + 6 位数字码）、商品明细、金额与优惠、联系方式、预约到店时间、订单备注、支付方式、订单进度时间轴；支付/取消/完成/申请退款/再来一单/评价，再来一单会回填原订单商品 |
| 消息 `MessagesFragment` | 系统/活动消息列表，未读数量显示在底部导航角标 |
| 我的 `ProfileFragment` | 修改昵称、收藏、优惠券、地址、隐私/设置入口、统计信息 |
| 商家详情 `MerchantDetailActivity` | 环形评分、标签流、用户评价、服务加减购、优惠券领取、结算时选择联系地址与到店时间、底部结算栏 |
| 搜索 `SearchActivity` | 热词、搜索历史、实时匹配商家 |
| 收藏/优惠券/地址 | 收藏列表、用户券列表（可使用/已使用/已过期）、地址增删改与默认地址 |
| 设置/政策 `SettingsActivity` / `PolicyActivity` | 通知与定位权限状态、深色模式切换、图片缓存清理、隐私政策与用户协议（本地 HTML） |

首次启动会弹出隐私授权；同意后会以 `forceRefresh = true` 重新同步种子数据。

## 环境要求

| 项目 | 值 |
| --- | --- |
| JDK | 17（`compileOptions` 与 Kotlin `jvmTarget` 均为 17） |
| Gradle | 8.14.3（使用仓库内 `gradlew`） |
| Android Gradle Plugin | 8.13.1 |
| Kotlin | 2.2.21 |
| KSP | 2.2.21-2.0.5 |
| compileSdk / targetSdk | 36 / 36 |
| minSdk | 26（Android 8.0） |
| Android SDK | 需安装 Platform 36；命令行构建需在 `local.properties` 配置 `sdk.dir` |
| applicationId | `com.platojobs.life`（debug 追加 `.debug`） |
| versionCode / versionName | 1 / 1.0.0（debug 追加 `-debug`） |

> 若本机默认 `JAVA_HOME` 指向 JDK 25 等更高版本，Kotlin 2.2.21 会因无法解析版本号（如 `25.0.4.1`）而构建失败，请显式使用 JDK 17/21 运行 Gradle，例如 `JAVA_HOME=/path/to/jdk-21 ./gradlew :app:assembleDebug`。

## 构建与运行

```bash
# Debug 构建
./gradlew :app:assembleDebug

# 安装到已连接设备或模拟器
./gradlew :app:installDebug

# Release 构建（当前未配置签名，产物为未签名包）
./gradlew :app:assembleRelease
```

Debug APK 输出在 `app/build/outputs/apk/debug/`。也可以直接用 Android Studio 打开根目录，等待 Gradle Sync 后运行 `app` 配置。

当前仓库没有 `src/test` 或 `src/androidTest` 测试用例；`junit:junit:4.13.2` 已声明为 `testImplementation`。

## 技术栈

| 层次 | 实现与版本 |
| --- | --- |
| 语言 / UI | Kotlin 2.2.21，Android Views（XML + ViewBinding），Material Components 1.13.0 |
| 基础组件 | core-ktx 1.17.0、AppCompat 1.7.1、Fragment 1.8.9、Activity 1.11.0、ConstraintLayout 2.1.0 |
| 列表与容器 | RecyclerView 1.4.0、ViewPager2 1.0.0、SwipeRefreshLayout 1.1.0 |
| 生命周期与协程 | Lifecycle 2.9.4、kotlinx-coroutines-android 1.10.2 |
| 本地数据库 | Room 2.8.5（KSP），数据库 `life.db`，版本 4，schema 导出到 `app/schemas` |
| 键值存储 | DataStore Preferences 1.2.1，文件名 `life_prefs` |
| 网络 | Retrofit 2.11.0 + Moshi 1.15.2 + OkHttp 4.12.0 |
| 图片 | Coil 2.7.0 |
| 核销码 | ZXing core 3.5.3（本地生成二维码，不依赖网络） |
| 依赖注入 | 手写 `AppContainer`，未使用 Hilt/Koin |
| 导航 | 单 Activity + 多 Fragment；`MainActivity` 通过 `add/hide/show` 管理 5 个主 Tab，无 Navigation 组件 |

## 目录结构

```text
app/src/main/
├── java/com/platojobs/life/
│   ├── LifeApplication.kt          # AppContainer 初始化、Coil 配置、首次种子同步
│   ├── MainActivity.kt             # 底部导航与 5 个主 Fragment
│   ├── core/
│   │   ├── data/                   # Repository：商家、订单、消息、优惠券、地址、种子数据、用户偏好
│   │   ├── db/                     # RoomDatabase、DAO、Entity
│   │   ├── di/AppContainer.kt      # 手动依赖注入
│   │   ├── location/               # 系统 LocationManager 封装与 Haversine 距离
│   │   ├── network/                # Retrofit ApiClient、NetworkMonitor、DTO
│   │   ├── notification/           # 订单通知渠道与通知
│   │   ├── permission/             # 定位/通知权限判断
│   │   ├── ui/                     # BaseFragment<VB>、通用扩展、自定义 View、适配器
│   │   ├── model/                  # 领域模型
│   │   └── util/                   # 金额/时间格式化
│   └── feature/                    # home/nearby/orders/orderdetail/messages/profile/merchant/search/...
├── assets/
│   ├── seed/home.json              # 内置种子数据（与仓库根 data/home.json 内容一致）
│   └── policy/*.html               # 隐私政策、用户协议
└── res/                            # layout、drawable、values、values-night、menu、xml
```

## 数据来源与离线策略

- 远端种子接口：`GET https://raw.githubusercontent.com/platojobs/shiguang-life/main/data/home.json`，由 `BuildConfig.API_BASE_URL` 拼接 Retrofit 的 `data/home.json` 路径得到。
- `SeedRepository.ensureSeeded()` 的判断顺序：
  1. 已同意隐私协议且网络可用：请求远端，12 秒超时；成功后写入 Room。
  2. 远端失败且本地已有商家数据：保留本地缓存并返回失败原因，不回退覆盖。
  3. 已同意隐私协议但网络不可用，且本地已有数据并处于强制刷新：返回失败，不使用 asset 覆盖。
  4. 其余情况（未同意隐私协议、首次启动、远端失败且本地无数据）：读取 `assets/seed/home.json` 并写入 Room。
- UI 只观察 Room / DataStore 的 `Flow`，因此断网后仍可浏览缓存数据。
- 当前种子数据规模：3 个 Banner、8 个品类、4 个限时好价、6 个热词、4 条消息、12 家商家。
- Banner 支持两种点击落地目标：`merchantId` 直达商家详情，`keyword` 跳转搜索；两者都为空时回退为按标题搜索。
- 商家封面不是网络图片：`coverKey` 对应 `res/drawable-nodpi/` 下的本地资源，由 Coil 加载，缺失时回退占位图。
- 根目录 `data/home.json` 是远端托管副本，`app/src/main/assets/seed/home.json` 是离线副本；修改种子数据时需同步两份。
- 首次启动在隐私授权前会先用 asset 种子；用户同意隐私协议后会强制刷新一次远端数据。

网络参数（`ApiClient`）：连接超时 10 秒，读/写超时 15 秒，开启连接失败重试；Debug 构建附加 OkHttp BASIC 日志。请求头固定 `Accept: application/json`、`User-Agent: LifeAndroid/1.0`。

## 本地数据

Room 数据库 `life.db`（版本 6，含 `MIGRATION_1_2` 至 `MIGRATION_5_6`）包含 7 张表：

- `merchants`：商家、评分、距离、标签、服务与优惠券 JSON
- `orders`：订单商品、金额、状态、优惠券抵扣字段、预约到店时间（`appointmentAt`，0 表示尽快到店）、支付方式（`payMethod`）
- `messages`：消息与已读状态
- `user_coupons`：用户券、使用时间、关联订单
- `addresses`：收货/联系地址
- `reviews`：订单评价（1~5 星与文字内容），以 `orderId` 为主键，一笔订单最多一条
- `content_cache`：Banner、品类、限时好价、热词的 JSON 缓存

DataStore `life_prefs` 保存昵称、隐私授权状态（`privacy_accepted`）、外观模式（`theme_mode`）和最多 8 条搜索历史。

深色模式支持「跟随系统 / 浅色 / 深色」三档：设置页对应行展示当前档位，点击弹出单选对话框后立即切换并写入 DataStore；应用启动时会在首个 Activity 创建前同步读取并调用 `AppCompatDelegate.setDefaultNightMode`，避免冷启动主题闪烁。

下单时会在同一事务内写入订单并标记优惠券已使用；取消未支付订单会退回优惠券。结算弹窗默认使用默认地址，可切换已保存地址或当场新增，联系人、手机号与联系地址会写入订单并在订单详情展示。结算时还可填写最多 50 字的备注（选填），会随订单保存并展示在订单详情的「备注」行；未填写时默认使用「到店出示订单编号即可使用」。支付、取消、完成均为本地状态更新并模拟通知，没有接入真实支付或后端订单服务。订单页顶部搜索框会与状态筛选叠加生效，匹配商家名、商品名、订单号与备注，关键词为空时恢复当前筛选下的全部订单。

结算时可选择到店时间：默认「尽快到店」，也可按商家营业时间预约未来 7 天内的 30 分钟时段（支持 `17:00 - 03:00` 这类跨天营业，今天只展示至少 30 分钟后的时段）。预约时间写入订单，并展示在订单列表、订单详情的「到店时间」、待使用状态提示与支付成功消息中。

「去支付」会弹出支付方式选择（微信支付 / 支付宝 / 余额支付），订单列表与订单详情共用同一弹窗。支付方式为本地模拟、不产生真实扣款；支付成功后方式写入订单，并在订单详情与支付成功消息中展示。

待使用订单的详情页顶部会展示「到店核销码」：二维码内容与 6 位数字核销码都由订单号确定性生成（`SHIGUANG|ORDER|订单号|核销码`），无需额外存储；用 ZXing 在本地渲染二维码，不依赖网络。

已支付但未使用的订单可申请退款：订单状态变为「已退款」（在订单列表的「已取消」筛选内展示），占用的优惠券自动退回，并在消息中心生成一条退款通知。退款为本地模拟，不接真实退款服务。

已完成订单可在订单列表或订单详情提交评价：五星评分与最多 200 字的选填内容会写入 `reviews` 表，同一订单只能评价一次。评价会出现在订单详情的「我的评价」卡片和商家详情的「用户评价」区域；已评价订单不再显示「去评价」入口。

「再来一单」会读取原订单，把仍在售的服务按当前价格与数量回填到商家详情购物车（单项最多 9 件），并提示加入的件数；已下架的服务会被跳过，全部不可用时提示重新选择。用户可在购物车中继续调整后再结算。

## XML + ViewBinding 与纯代码构建 View

项目刻意保留两种页面构建方式，边界如下。

### XML + ViewBinding（当前默认方式）

使用范围：`MainActivity`、5 个主 Fragment、`MerchantDetailActivity`、`SearchActivity`、`CouponsActivity`、`FavoritesActivity`、`AddressActivity`、`SettingsActivity`、`PolicyActivity`，以及 `dialog_address.xml` 和全部 `item_*.xml` 列表项。

落地方式：

- `app/build.gradle.kts` 开启 `buildFeatures.viewBinding = true`。
- Activity 通过 `ActivityXxxBinding.inflate(layoutInflater)` 获取绑定并 `setContentView(binding.root)`。
- Fragment 继承 `BaseFragment<VB>`，在 `inflateBinding()` 中创建绑定，`onDestroyView()` 统一置空，避免 Fragment 持有 View。
- RecyclerView 的 ViewHolder 直接持有 `ItemXxxBinding`，如 `BannerAdapter.VH`。

适合场景：

- 页面结构相对稳定、控件多、层级深，需要 ConstraintLayout 精确约束。
- 列表 Item 需要复用，布局与绑定代码分离后更易维护。
- 需要 Android Studio 布局预览、`values-night` 等资源限定符、多语言字符串。
- 多人协作或长期维护，布局改动的 diff 比大段 Kotlin 构建代码更直观。
- 大部分表单、列表、详情、设置类页面。

### 纯 Kotlin 代码构建 View

使用范围：`OrderDetailActivity` 整个页面；首页 Banner 指示点（`HomeFragment.rebuildDots()`）；自定义 View 内部的 Canvas 绘制。

落地方式：

- 直接 `new LinearLayout / TextView / MaterialCardView / MaterialButton`，设置 `LayoutParams`、颜色、字号、点击事件后 `addView`。
- `OrderDetailActivity` 先搭 `LinearLayout + ScrollView + bottomBar` 骨架，再根据 `OrderStatus` 重建状态卡片、商品卡片、信息卡片与时间轴。
- 页面内的 `OrderTimelineView` 也是代码创建，并通过 `setSteps(steps, currentIndex)` 驱动绘制。

适合场景：

- 页面区块随运行期状态大量增删或顺序变化，例如订单详情按状态切换按钮组与内容。
- 一次性、强定制的展示页，结构不适合固化在 XML 中。
- 需要把构建逻辑和状态渲染放在同一处，减少布局文件与 ID 映射。
- 自定义绘制、测量逻辑（`onMeasure` / `onDraw`）本身只能写在 Kotlin 中。

不适合：复杂静态表单、需要频繁预览的常规页面、可复用的列表 Item。这类场景用纯代码会显著增加布局参数与可读性成本。

两种方式并不互斥：`FlowLayout` 和 `RadialScoreView` 是自定义 View，但通过 XML 声明并在 ViewBinding 中直接调用；`OrderTimelineView` 则在纯代码页面中实例化。选择标准是「结构是否稳定」与「是否需要复用」，而不是技术限制。

## 权限

| 权限 | 用途 |
| --- | --- |
| `INTERNET`、`ACCESS_NETWORK_STATE` | 拉取远端种子数据、监听网络状态并提示离线 |
| `ACCESS_COARSE_LOCATION`、`ACCESS_FINE_LOCATION` | 附近页计算距离与排序；未授权时降级 |
| `POST_NOTIFICATIONS` | Android 13+ 发送订单支付通知 |

定位基于系统 `LocationManager`，不依赖 Google Play Services。`requestCurrentLocation()` 超时 8 秒，优先取 30 分钟内的最近位置，失败返回 `null` 由页面降级。

## 构建配置说明

- `debug`：`applicationIdSuffix = ".debug"`，`versionNameSuffix = "-debug"`，附带 OkHttp BASIC 日志。
- `release`：`isMinifyEnabled = false`、`isShrinkResources = false`，保留 `proguard-rules.pro` 但未启用混淆；未配置 `signingConfig`。
- 主题为 Material3 DayNight，深色配色由 `values-night/colors.xml` 提供；设置页「深色模式」可在跟随系统/浅色/深色之间即时切换，选择会持久化到 DataStore 并在下次启动时应用。
- Room schema 位置由 KSP 参数 `room.schemaLocation=app/schemas` 指定，`room.incremental=true`。

## 已知边界

- 种子数据与商家内容均为演示数据，不代表真实商户。
- 支付、取消、完成、退款是本地状态变更，不会发起真实交易。
- 远端数据源是 GitHub raw 地址，网络不可达时依赖本地 asset 缓存。
- Release 未签名；仓库暂无自动化测试。
