# ImageLoader

基于 **Kotlin** 构建的现代化、可插拔 Android 图片加载架构组件。采用 **门面模式（Facade）+ 策略模式（Strategy / Provider）+ 不可变构建器（Builder & Kotlin DSL）** 解耦业务层与第三方图片库，默认搭载现代 Kotlin 生态主流引擎 **Coil 3**，同时内置 **Glide 5** 实现并支持运行时无缝热切换。

---

## 一、主流图片加载框架选型：从 Glide 到 Coil 3

在存量传统 Java 工程中，Glide 仍具保有量；但在 **现代 Kotlin-first Android 开发生态** 中，**[Coil 3 (Coroutine Image Loader)](https://coil-kt.github.io/coil/)** 已成为社区与 Google 现代 Android 架构实践的主流首选：

| 维度 | Coil 3（本项目默认引擎 `CoilImageLoaderProvider`） | Glide 5（本项目内置备选引擎 `GlideImageLoaderProvider`） |
| :--- | :--- | :--- |
| **核心语言与范式** | **100% 纯 Kotlin**，API 原生契合 DSL 与扩展函数 | Java 核心演进，兼顾 Kotlin 互操作 |
| **并发调度模型** | **Kotlin Coroutines 结构化并发**，取消响应极快、开销极低 | 自定义线程池执行器与 Future/Target 状态机 |
| **生命周期绑定** | 直接绑定 AndroidX `Lifecycle` 与 `View` 挂载状态自动释放协程 | 注入生命周期监听组件管理 `RequestManager` |
| **网络与 I/O 底座** | 复用现代 **OkHttp + Okio**（原生支持 HTTP/2、TLS 1.3 连接池） | 默认 `HttpURLConnection`（需额外集成模块切换 OkHttp） |
| **跨平台与演进能力** | 原生 **Kotlin Multiplatform (KMP)** 架构，平滑演进 Compose | 仅面向 Android 平台 |

本项目充分发挥 **`BaseImageLoaderProvider` 抽象隔离层** 的架构优势：业务代码零改动即可默认享受 **Coil 3** 的轻量高效，同时保留一行代码切回 **Glide 5** 或接入自研加载器的能力。

---

## 二、Android 市场占有率与原生设备兼容架构（API 24 – API 36）

结合最新全球活跃 Android 设备系统版本分布与 Google Play 目标 API 合规规范：

- **`compileSdk = 36` / `targetSdk = 36`（Android 16）**：对齐最新主力系统（全球份额约 37%~40%+，叠加 Android 13–15 合计占比超 80%），满足最新平台行为变更要求。
- **`minSdk = 24`（Android 7.0 Nougat）**：覆盖全球 **>99.5%** 的主流活跃 Android 原生设备，同时确保原生系统根证书库支持现代 HTTPS/TLS（ISRG Root X1）握手与标准网络能力检测。

### 关键原生系统兼容性保障

1. **Android 15 / 16 (API 35–36) 强制全面屏 Edge-to-Edge 适配**  
   示例宿主启用 `enableEdgeToEdge()` 并通过 `ViewCompat.setOnApplyWindowInsetsListener` 动态消费 `WindowInsetsCompat.Type.systemBars()`，避免在 Pixel 等原生 ROM 上与状态栏、手势导航栏重叠。
2. **Android 12+ (API 31+) 组件导出安全规范与 Manifest 无冲突合并**  
   显式声明包含 `<intent-filter>` 组件的 `android:exported="true"`；精简 `:imageloader` 库模块的 `AndroidManifest.xml`，仅声明 `INTERNET` 与 `ACCESS_NETWORK_STATE` 权限，避免库级 `<application>` 属性污染宿主合并。
3. **Android 10+ (API 29+) 现代网络栈检测（移除废弃 `NetworkInfo`）**  
   `Utils` 全面采用 `ConnectivityManager.activeNetwork` + `NetworkCapabilities` 检测 `NET_CAPABILITY_INTERNET` 与 `TRANSPORT_WIFI`，精准兼容双卡数据切换及 Wi-Fi + VPN 隧道场景。
4. **Android 8.0+ (API 26+) `Bitmap.Config.HARDWARE` 硬件位图安全保护**  
   当开启圆角 `Canvas` 渲染或业务层注册 `Callback` 提取 `Bitmap` 时，Coil 3（`allowHardware(false)`）与 Glide 5（`disallowHardwareConfig()`）自动降级为软件可读写 `ARGB_8888` 位图，彻底杜绝原生设备上 `Software rendering doesn't support hardware bitmaps` 崩溃。
5. **全版本 Activity 生命周期与主线程安全守卫**  
   递归解包 `ContextWrapper` 同时校验 `!activity.isFinishing && !activity.isDestroyed`；非 UI 线程调用自动通过主线程 `Looper` 安全派发。

---

## 三、系统实现架构

### 1. 模块与类职责架构图

```mermaid
flowchart TB
    subgraph AppModule["App 示例模块 (:app)"]
        Layout["activity_main.xml<br/>响应式 ScrollView + Edge-to-Edge"]
        Main["MainActivity.kt<br/>AppCompatActivity 演示宿主"]
        TargetView["ImageView<br/>直角 / 圆角渲染目标"]
        Layout -->|hosts| Main
        Main -->|renders into| TargetView
    end

    subgraph CoreLib["图片加载核心库 (:imageloader)"]
        Facade["ImageLoaderUtils.kt<br/>统一门面单例 & ImageView.loadImage 扩展"]
        Config["ImageLoader.kt<br/>不可变配置模型 (Builder + Kotlin DSL)"]
        Contract["BaseImageLoaderProvider.kt<br/>抽象引擎策略契约 + SAM Callback"]
        NetUtil["Utils.kt<br/>主线程判定 & NetworkCapabilities 检测"]

        subgraph Providers["可插拔引擎实现层 (com.jack.imageloader.instance)"]
            CoilImpl["CoilImageLoaderProvider.kt<br/>默认主流引擎实现"]
            CoilRound["CoilRoundedCornersTransformation.kt<br/>等比抗锯齿圆角变换"]
            GlideImpl["GlideImageLoaderProvider.kt<br/>备选兼容引擎实现"]
            GlideRound["GlideRoundedCornersTransformation.kt<br/>BitmapPool 圆角变换"]
        end
    end

    subgraph ExternalEngines["底层第三方引擎"]
        CoilEngine["Coil 3 + Coroutines + OkHttp"]
        GlideEngine["Glide 5"]
    end

    Main -->|构建配置| Config
    Main -->|发起加载 / 动态切换引擎| Facade
    Facade -->|持有并委托| Contract
    Facade -.->|读取配置| Config
    Contract -->|默认实现| CoilImpl
    Contract -->|备选实现| GlideImpl
    CoilImpl -->|网络/线程校验| NetUtil
    GlideImpl -->|网络/线程校验| NetUtil
    CoilImpl -->|圆角变换| CoilRound
    GlideImpl -->|圆角变换| GlideRound
    CoilImpl -->|调用| CoilEngine
    GlideImpl -->|调用| GlideEngine
    CoilEngine -->|渲染结果| TargetView
    GlideEngine -->|渲染结果| TargetView
```

### 2. 图片加载策略与缓存流转时序图

```mermaid
sequenceDiagram
    participant UI as 业务层 (Activity/Fragment/View)
    participant Facade as ImageLoaderUtils
    participant Provider as CoilImageLoaderProvider (默认)
    participant Net as Utils (NetworkCapabilities)
    participant Engine as Coil 3 SingletonImageLoader

    UI->>Facade: loadImage(context, config, imageView, url, radius, headers, callback)
    Facade->>Provider: 转发标准化加载请求
    Provider->>Provider: 校验主线程调度 & Activity(!isFinishing && !isDestroyed)
    alt disableCache == true
        Provider->>Provider: 禁用 MemoryCache & DiskCache，强制走网络
    else 离线状态 或 (ONLY_WIFI 且当前非 Wi-Fi)
        Provider->>Net: isNetworkConnected / isWifiConnected
        Net-->>Provider: false
        Provider->>Provider: 禁用 NetworkCachePolicy（严格仅读本地缓存，零流量消耗）
    else 正常联网状态
        Provider->>Provider: 启用 Memory + Disk + Network 三级缓存
    end
    Provider->>Provider: 装配占位图 / 错误图 / Headers / 圆角变换 / 硬件位图保护
    Provider->>Engine: enqueue(ImageRequest)
    Engine-->>UI: 渲染至 ImageView（若存在 Callback 则回调 ARGB_8888 Bitmap）
```

### 3. 原项目初始架构参考图与运行效果

<img src="architecture.png" alt="项目初始架构参考图" width="680" />

运行效果图：  
![运行效果图](image/image.jpg)

---

## 四、工程目录结构

```text
ImageLoader/
├── gradle/
│   ├── libs.versions.toml                  # Gradle Version Catalog 统一依赖版本管理
│   └── wrapper/                            # Gradle 9.1.0 Wrapper
├── build.gradle.kts                        # 根工程构建脚本 (AGP 9.0.1 + 内置 Kotlin 2.2)
├── settings.gradle.kts                     # 模块拓扑声明 (:app, :imageloader)
├── imageloader/                            # 图片加载核心库模块
│   ├── build.gradle.kts
│   ├── consumer-rules.pro                  # 随 AAR 透传给宿主的混淆保护规则
│   └── src/
│       ├── main/kotlin/com/jack/imageloader/
│       │   ├── ImageLoader.kt              # 不可变配置类（支持 Builder 与 imageLoader {} DSL）
│       │   ├── BaseImageLoaderProvider.kt  # 图片加载抽象契约与函数式 Callback 接口
│       │   ├── instance/
│       │   │   ├── CoilImageLoaderProvider.kt             # 默认实现：Coil 3 引擎适配器
│       │   │   ├── CoilRoundedCornersTransformation.kt    # Coil 3 等比圆角变换
│       │   │   ├── GlideImageLoaderProvider.kt            # 备选实现：Glide 5 引擎适配器
│       │   │   └── GlideRoundedCornersTransformation.kt   # Glide 5 等比圆角变换
│       │   └── util/
│       │       ├── ImageLoaderUtils.kt     # 线程安全门面单例 & ImageView.loadImage 扩展函数
│       │       └── Utils.kt                # 主线程与现代 NetworkCapabilities 工具类
│       └── test/kotlin/com/jack/imageloader/
│           └── ImageLoaderTest.kt          # 配置构建、引擎切换、门面委托与缓存 Key 隔离单测
└── app/                                    # 示例演示应用模块
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml             # 适配 Android 12+ exported 与 AppCompat 主题
        ├── kotlin/com/jack/imageloaderproject/
        │   └── MainActivity.kt             # Edge-to-Edge 适配与 Coil 3 / Glide 5 在线切换演示
        └── res/layout/activity_main.xml
```

---

## 五、快速接入与使用指南

### 1. 引入模块依赖

在业务模块的 `build.gradle.kts` 中添加：

```kotlin
dependencies {
    implementation(project(":imageloader"))
}
```

### 2. 构建加载配置（支持 Kotlin DSL 与链式 Builder）

```kotlin
// 推荐方式：Kotlin DSL
val config = imageLoader {
    placeHolder = R.mipmap.ic_launcher
    errorImg = R.mipmap.ic_launcher_round
    strategy = ImageLoaderUtils.LOAD_STRATEGY_NORMAL // 或 LOAD_STRATEGY_ONLY_WIFI
    disableCache = false
}

// 兼容方式：经典 Builder 链式调用
val builderConfig = ImageLoader.Builder()
    .placeHolder(R.mipmap.ic_launcher)
    .errorImg(R.mipmap.ic_launcher_round)
    .disableCache(true)
    .build()
```

### 3. 加载直角 / 圆角 / 带请求头与回调的图片

```kotlin
// 方式一：Kotlin ImageView 扩展函数（最简洁）
imageView.loadImage(url = imageUrl, config = config)
roundImageView.loadImage(url = imageUrl, radiusDp = 200, config = config)

// 方式二：门面单例全参数调用（含自定义 HTTP Headers 与 Bitmap 成功回调）
ImageLoaderUtils.getInstance().loadImage(
    context = this,
    imageLoader = config,
    imageView = imageView,
    imgUrl = imageUrl,
    radius = 16,
    headers = mapOf("Authorization" to "Bearer <token>"),
) { url, view, bitmap ->
    // 拿到安全软件位图 Bitmap（例如读取真实宽高比）
    val width = bitmap.width
    val height = bitmap.height
}
```

### 4. 动态切换图片引擎或扩展自定义引擎

```kotlin
// 默认已启用 CoilImageLoaderProvider (Coil 3)
// 如需在运行时切换为 Glide 5 实现：
ImageLoaderUtils.getInstance().setProvider(GlideImageLoaderProvider())

// 如需切回 Coil 3 实现：
ImageLoaderUtils.getInstance().setProvider(CoilImageLoaderProvider())

// 清理缓存
ImageLoaderUtils.getInstance().clearMemoryCache(context)
ImageLoaderUtils.getInstance().clearDiskCache(context)
```

---

## 六、构建与验证命令

本工程使用 **Gradle 9.1.0 + AGP 9.0.1 + JDK 17/21** 构建：

```bash
# 编译 Debug 与 Release 安装包及 AAR
./gradlew assembleDebug assembleRelease

# 运行全部单元测试
./gradlew test

# 运行 Android Lint 静态代码质量与兼容性检查
./gradlew lintDebug
```
