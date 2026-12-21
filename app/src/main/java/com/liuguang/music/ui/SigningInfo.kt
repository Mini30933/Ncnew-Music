package com.liuguang.music.ui

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/** 读取当前安装包的签名证书 SHA-256 指纹（用于“关于”页展示，方便核对每次安装包签名是否一致） */
fun signingSha256(context: Context): String {
    val pm = context.packageManager
    val bytes: ByteArray? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures?.firstOrNull()?.toByteArray()
        }
    }.getOrNull()
    if (bytes == null) return "未知"
    return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(":") { b -> "%02X".format(b) }
}