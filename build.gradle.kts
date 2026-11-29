// AGP 9.0+ 原生内置 Kotlin 支持（KGP 2.2.10），无需重复声明 org.jetbrains.kotlin.android 插件。
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    base
}
