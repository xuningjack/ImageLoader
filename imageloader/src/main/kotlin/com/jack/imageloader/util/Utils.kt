package com.jack.imageloader.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper

/**
 * 系统线程与现代网络状态工具类
 *
 * 基于 Android 7.0+ (API 24+) [NetworkCapabilities] 实现，彻底移除已废弃的 NetworkInfo API，
 * 完整兼容 Android 7.0 ~ Android 16+ 原生系统网络栈（含双卡切换与 Wi-Fi + VPN 场景）。
 */
object Utils {

    /**
     * 判断当前是否处于 UI 主线程
     */
    @JvmStatic
    fun isOnMainThread(): Boolean = Looper.myLooper() == Looper.getMainLooper()

    /**
     * 判断当前设备是否具备可用的互联网连接能力
     */
    @JvmStatic
    fun isNetworkConnected(context: Context?): Boolean {
        val appContext = context?.applicationContext ?: return false
        return runCatching {
            val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val activeNetwork = manager.activeNetwork ?: return false
            val capabilities = manager.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    /**
     * 判断当前活跃网络是否为 Wi-Fi 传输通道
     */
    @JvmStatic
    fun isWifiConnected(context: Context?): Boolean {
        val appContext = context?.applicationContext ?: return false
        return runCatching {
            val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val activeNetwork = manager.activeNetwork ?: return false
            val capabilities = manager.getNetworkCapabilities(activeNetwork) ?: return false
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }.getOrDefault(false)
    }
}
