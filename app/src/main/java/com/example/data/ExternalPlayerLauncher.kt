package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast

enum class ExternalPlayerTarget(
    val displayName: String,
    val primaryPackage: String?,
    val fallbackPackage: String? = null,
) {
    VLC("VLC", "org.videolan.vlc"),
    MX_PLAYER("MX Player", "com.mxtech.videoplayer.pro", "com.mxtech.videoplayer.ad"),
    SYSTEM_CHOOSER("مشغل آخر", null),
}

object ExternalPlayerLauncher {

    const val VLC_USER_AGENT = "VLC/3.0.20 LibVLC/3.0.20"

    fun isInstalled(context: Context, target: ExternalPlayerTarget): Boolean {
        val pm = context.packageManager
        val primary = target.primaryPackage ?: return true
        val fallback = target.fallbackPackage
        return isPackagePresent(pm, primary) || (fallback != null && isPackagePresent(pm, fallback))
    }

    private fun isPackagePresent(pm: PackageManager, packageName: String): Boolean {
        return try {
            pm.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun launch(context: Context, stream: StreamSource, target: ExternalPlayerTarget): Boolean {
        val uri = Uri.parse(stream.url)
        val mimeType = stream.format.mimeType ?: "video/*"

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra("title", stream.title)
        }

        when (target) {
            ExternalPlayerTarget.VLC -> {
                intent.setPackage("org.videolan.vlc")
                if (!stream.userAgent.isNullOrBlank()) {
                    intent.putExtra("user-agent", stream.userAgent)
                }
                if (!stream.referrer.isNullOrBlank()) {
                    intent.putExtra("referer", stream.referrer)
                }
            }

            ExternalPlayerTarget.MX_PLAYER -> {
                val pm = context.packageManager
                val pkg = when {
                    isPackagePresent(pm, "com.mxtech.videoplayer.pro") -> "com.mxtech.videoplayer.pro"
                    isPackagePresent(pm, "com.mxtech.videoplayer.ad") -> "com.mxtech.videoplayer.ad"
                    else -> "com.mxtech.videoplayer.ad"
                }
                intent.setPackage(pkg)
                intent.putExtra("decode_mode", 2) // Prefer HW+ / SW hybrid decoding
                val headers = ArrayList<String>()
                if (!stream.userAgent.isNullOrBlank()) {
                    headers.add("User-Agent")
                    headers.add(stream.userAgent)
                }
                if (!stream.referrer.isNullOrBlank()) {
                    headers.add("Referer")
                    headers.add(stream.referrer)
                }
                if (headers.isNotEmpty()) {
                    intent.putExtra("headers", headers.toTypedArray())
                }
            }

            ExternalPlayerTarget.SYSTEM_CHOOSER -> {
                val chooser = Intent.createChooser(intent, "فتح البث بواسطة…").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                return try {
                    context.startActivity(chooser)
                    true
                } catch (_: Exception) {
                    Toast.makeText(context, "لا يوجد مشغل فيديو خارجي متاح على الجهاز", Toast.LENGTH_SHORT).show()
                    false
                }
            }
        }

        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            val pkg = target.fallbackPackage ?: target.primaryPackage
            if (pkg != null) {
                Toast.makeText(
                    context,
                    "تطبيق ${target.displayName} غير مثبت — جاري فتح المتجر…",
                    Toast.LENGTH_SHORT,
                ).show()
                openPlayStore(context, pkg)
            }
            false
        }
    }

    private fun openPlayStore(context: Context, packageName: String) {
        try {
            val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(market)
        } catch (_: Exception) {
            try {
                val web = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(web)
            } catch (_: Exception) {
                // Ignore if no browser/store installed
            }
        }
    }
}
